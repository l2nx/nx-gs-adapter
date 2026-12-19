/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.gs.adapter.api.domain.item.EnchantFailureOutcome;
import app.l2nx.gs.adapter.api.domain.item.ReceivedItem;
import app.l2nx.gs.adapter.api.kafka.commands.item.enchant.EnchantItemCommand;
import app.l2nx.gs.adapter.api.kafka.commands.item.enchant.model.EnchantItemRefusalReason;
import app.l2nx.protocol.codec.PacketDecodeException;
import app.l2nx.protocol.game.p557.clientpackets.CExTryToPutEnchantSupportItem;
import app.l2nx.protocol.game.p557.clientpackets.CExTryToPutEnchantTargetItem;
import app.l2nx.protocol.game.p557.clientpackets.CRequestEnchantItem;
import app.l2nx.protocol.game.p557.clientpackets.CUseItem;
import app.l2nx.protocol.game.p557.serverpackets.GameServerExOpcode;
import app.l2nx.protocol.game.p557.serverpackets.GameServerOpcode;
import app.l2nx.protocol.game.p557.serverpackets.SChooseInventoryItem;
import app.l2nx.protocol.game.p557.serverpackets.SEnchantResult;
import app.l2nx.protocol.game.p557.serverpackets.SExPutEnchantSupportItemResult;
import app.l2nx.protocol.game.p557.serverpackets.SExPutEnchantTargetItemResult;
import app.l2nx.protocol.game.p557.serverpackets.SSystemMsg;
import app.l2nx.protocol.game.scenario.EnchantItemOutcome;
import app.l2nx.protocol.game.scenario.Scenario;
import app.l2nx.protocol.game.scenario.Step;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Uses the scroll, puts the item and the support item into its window, then enchants; the window stays open, closing
 * it is the runner's. The runner has verified the items and the scroll: the server uses whatever it is given.
 * {@link SEnchantResult#CANCELLED} ends as {@link Step.Unanswered}: servers send it after the scroll is gone too.
 */
public final class EnchantItemScenario implements Scenario<EnchantItemOutcome, EnchantItemRefusalReason> {
    private static final int MSG_NOT_ENOUGH_ITEMS = 351;
    private static final int MSG_ENCHANT_CONDITIONS_NOT_MET = 355;
    private static final int MSG_SCROLL_DOES_NOT_FIT = 424;
    private static final int MSG_ITEM_USE_WHILE_STORE_OPEN = 1065;
    private static final int MSG_ENCHANT_LEVEL_RESET = 1517;
    private static final int MSG_ENCHANT_WHILE_STORE_OPEN = 1688;
    private static final int MSG_ENCHANT_IN_PROGRESS = 2188;

    private final int itemId;
    private final int expectedLevel;
    private final int scrollItemId;
    private final int scrollItemTemplateId;
    private final @Nullable Integer supportItemId;

    private enum Phase {
        USING_SCROLL,
        PUTTING_ITEM,
        PUTTING_SUPPORT_ITEM,
        ENCHANTING
    }

    private Phase phase = Phase.USING_SCROLL;
    private boolean scrollDoesNotFit;
    private boolean levelReset;
    private @Nullable EnchantItemRefusalReason hint;

    /** @throws ArithmeticException an id of the command does not fit the wire */
    public EnchantItemScenario(EnchantItemCommand command) {
        this.itemId = Math.toIntExact(command.getItemId());
        this.expectedLevel = command.getExpectedEnchantLevel();
        this.scrollItemId = Math.toIntExact(command.getScrollItemId());
        this.scrollItemTemplateId = Math.toIntExact(command.getScrollItemTemplateId());
        final Long supportItem = command.getSupportItemId();
        this.supportItemId = supportItem == null ? null : Math.toIntExact(supportItem);
    }

    @Override
    public Step<EnchantItemOutcome, EnchantItemRefusalReason> start() {
        return ClientPackets.send(new CUseItem(scrollItemId, false));
    }

    @Override
    public Step<EnchantItemOutcome, EnchantItemRefusalReason> onPacket(byte[] packet) {
        final ByteBuf body = Unpooled.wrappedBuffer(packet);
        final int opcode = body.readUnsignedByte();
        if (opcode == GameServerOpcode.SYSTEM_MSG.opcode()) {
            final int message = SSystemMsg.read(body).id();
            return switch (phase) {
                case USING_SCROLL -> onScrollMessage(message);
                case PUTTING_ITEM -> {
                    scrollDoesNotFit |= message == MSG_SCROLL_DOES_NOT_FIT;
                    yield new Step.Wait<>();
                }
                case PUTTING_SUPPORT_ITEM -> new Step.Wait<>();
                case ENCHANTING -> onEnchantMessage(message);
            };
        }
        return switch (phase) {
            case USING_SCROLL ->
                opcode == GameServerOpcode.CHOOSE_INVENTORY_ITEM.opcode()
                        ? onWindow(SChooseInventoryItem.read(body))
                        : new Step.Wait<>();
            case PUTTING_ITEM ->
                isEx(opcode, body, GameServerExOpcode.EX_PUT_ENCHANT_TARGET_ITEM_RESULT)
                        ? onItemPut(SExPutEnchantTargetItemResult.read(body))
                        : new Step.Wait<>();
            case PUTTING_SUPPORT_ITEM ->
                isEx(opcode, body, GameServerExOpcode.EX_PUT_ENCHANT_SUPPORT_ITEM_RESULT)
                        ? onSupportItemPut(SExPutEnchantSupportItemResult.read(body))
                        : new Step.Wait<>();
            case ENCHANTING ->
                opcode == GameServerOpcode.ENCHANT_RESULT.opcode()
                        ? onResult(SEnchantResult.read(body))
                        : new Step.Wait<>();
        };
    }

    @Override
    public Step<EnchantItemOutcome, EnchantItemRefusalReason> noMoreReplies() {
        return phase == Phase.ENCHANTING
                ? new Step.Unanswered<>(hint)
                : new Step.Refused<>(EnchantItemRefusalReason.ACTIONS_DISABLED);
    }

    private Step<EnchantItemOutcome, EnchantItemRefusalReason> onScrollMessage(int message) {
        return switch (message) {
            case MSG_ITEM_USE_WHILE_STORE_OPEN -> new Step.Refused<>(EnchantItemRefusalReason.STORE_OR_TRADE_OPEN);
            case MSG_ENCHANT_IN_PROGRESS -> new Step.Refused<>(EnchantItemRefusalReason.CHARACTER_BUSY);
            default -> new Step.Wait<>();
        };
    }

    private Step<EnchantItemOutcome, EnchantItemRefusalReason> onWindow(SChooseInventoryItem window) {
        if (window.scrollItemTemplateId() != scrollItemTemplateId) {
            return new Step.Wait<>();
        }
        phase = Phase.PUTTING_ITEM;
        return ClientPackets.send(new CExTryToPutEnchantTargetItem(itemId));
    }

    private Step<EnchantItemOutcome, EnchantItemRefusalReason> onItemPut(SExPutEnchantTargetItemResult result) {
        if (result.objectId() == SExPutEnchantTargetItemResult.REFUSED) {
            return new Step.Refused<>(
                    scrollDoesNotFit
                            ? EnchantItemRefusalReason.SCROLL_NOT_APPLICABLE
                            : EnchantItemRefusalReason.ACTIONS_DISABLED);
        }
        if (result.objectId() != itemId) {
            return new Step.Wait<>();
        }
        if (supportItemId == null) {
            return enchant();
        }
        phase = Phase.PUTTING_SUPPORT_ITEM;
        return ClientPackets.send(CExTryToPutEnchantSupportItem.builder()
                .supportObjectId(supportItemId)
                .objectId(itemId)
                .build());
    }

    private Step<EnchantItemOutcome, EnchantItemRefusalReason> onSupportItemPut(SExPutEnchantSupportItemResult result) {
        if (result.objectId() == SExPutEnchantSupportItemResult.REFUSED) {
            return new Step.Refused<>(EnchantItemRefusalReason.SCROLL_NOT_APPLICABLE);
        }
        return result.objectId() == supportItemId ? enchant() : new Step.Wait<>();
    }

    private Step<EnchantItemOutcome, EnchantItemRefusalReason> enchant() {
        phase = Phase.ENCHANTING;
        return ClientPackets.send(new CRequestEnchantItem(itemId));
    }

    private Step<EnchantItemOutcome, EnchantItemRefusalReason> onEnchantMessage(int message) {
        switch (message) {
            case MSG_ENCHANT_WHILE_STORE_OPEN -> {
                return new Step.Refused<>(EnchantItemRefusalReason.STORE_OR_TRADE_OPEN);
            }
            case MSG_ENCHANT_LEVEL_RESET -> levelReset = true;
            case MSG_ENCHANT_CONDITIONS_NOT_MET -> hint = EnchantItemRefusalReason.SCROLL_NOT_APPLICABLE;
            case MSG_NOT_ENOUGH_ITEMS -> hint = EnchantItemRefusalReason.MATERIAL_NOT_FOUND;
            default -> {}
        }
        return new Step.Wait<>();
    }

    private Step<EnchantItemOutcome, EnchantItemRefusalReason> onResult(SEnchantResult result) {
        return switch (result.result()) {
            // The level can be lower: that is what a cursed scroll does.
            case SEnchantResult.SUCCESS ->
                new Step.Done<>(EnchantItemOutcome.builder()
                        .enchantLevel(result.level())
                        .received(List.of())
                        .build());
            case SEnchantResult.DESTROYED -> destroyed(result, crystals(result));
            case SEnchantResult.DESTROYED_WITHOUT_CRYSTALS -> destroyed(result, List.of());
            case SEnchantResult.FAILED_ITEM_KEPT ->
                new Step.Done<>(EnchantItemOutcome.builder()
                        .failureOutcome(keptOutcome(result))
                        .enchantLevel(result.level())
                        .received(List.of())
                        .build());
            case SEnchantResult.CANCELLED -> new Step.Unanswered<>(hint);
            default -> throw new PacketDecodeException("Unknown enchant result " + result.result());
        };
    }

    private EnchantFailureOutcome keptOutcome(SEnchantResult result) {
        if (result.level() > expectedLevel) {
            throw contradicts(result);
        }
        // A reset and a decrease can end on the same level: only the message tells them apart.
        if (levelReset) {
            return EnchantFailureOutcome.RESET;
        }
        return result.level() < expectedLevel ? EnchantFailureOutcome.DECREASE : EnchantFailureOutcome.RETAIN;
    }

    private PacketDecodeException contradicts(SEnchantResult result) {
        return new PacketDecodeException("Enchant result " + result.result() + " with level " + result.level()
                + " contradicts the level " + expectedLevel + " before it or the messages");
    }

    private static List<ReceivedItem> crystals(SEnchantResult result) {
        return result.crystalCount() == 0
                ? List.of()
                : List.of(new ReceivedItem(result.crystalItemTemplateId(), result.crystalCount()));
    }

    private Step<EnchantItemOutcome, EnchantItemRefusalReason> destroyed(
            SEnchantResult result, List<ReceivedItem> crystals) {
        // Some servers answer a reset with the code of a destroyed item, and the item is still there.
        if (levelReset) {
            throw contradicts(result);
        }
        return new Step.Done<>(EnchantItemOutcome.builder()
                .failureOutcome(EnchantFailureOutcome.DESTROY)
                .received(crystals)
                .build());
    }

    private static boolean isEx(int opcode, ByteBuf body, GameServerExOpcode expected) {
        return (opcode == GameServerExOpcode.PREFIX) && (body.readUnsignedShortLE() == expected.opcode());
    }
}
