/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.gs.adapter.api.domain.Attribute;
import app.l2nx.gs.adapter.api.kafka.commands.item.attribute.EnchantItemAttributeCommand;
import app.l2nx.gs.adapter.api.kafka.commands.item.attribute.model.AttributeEnchantStopReason;
import app.l2nx.gs.adapter.api.kafka.commands.item.attribute.model.EnchantItemAttributeRefusalReason;
import app.l2nx.protocol.codec.PacketDecodeException;
import app.l2nx.protocol.game.p557.clientpackets.CExChooseInventoryAttributeItem;
import app.l2nx.protocol.game.p557.clientpackets.CUseItem;
import app.l2nx.protocol.game.p557.serverpackets.GameServerExOpcode;
import app.l2nx.protocol.game.p557.serverpackets.GameServerOpcode;
import app.l2nx.protocol.game.p557.serverpackets.SExAttributeEnchantResult;
import app.l2nx.protocol.game.p557.serverpackets.SExChooseInventoryAttributeItem;
import app.l2nx.protocol.game.p557.serverpackets.SSystemMsg;
import app.l2nx.protocol.game.scenario.EnchantItemAttributeOutcome;
import app.l2nx.protocol.game.scenario.Scenario;
import app.l2nx.protocol.game.scenario.Step;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Uses the stone, then enchants the item the server lists for it; an unlisted item ends in a cancel, so the stone does
 * not stay chosen. The runner has verified both items: the server uses whatever it is given.
 */
public final class EnchantItemAttributeScenario
        implements Scenario<EnchantItemAttributeOutcome, EnchantItemAttributeRefusalReason> {
    private static final int MSG_ITEMS_DISAPPEARED = 301;
    private static final int MSG_ITEM_DISAPPEARED = 302;
    private static final int MSG_NOT_ENOUGH_ITEMS = 351;
    private static final int MSG_ITEM_USE_WHILE_STORE_OPEN = 1065;
    private static final int MSG_ATTRIBUTE_WHILE_STORE_OPEN = 2143;
    private static final int MSG_ATTRIBUTE_CANCELLED = 2145;
    private static final int MSG_ATTRIBUTE_REQUIREMENT_NOT_MET = 2146;
    private static final int MSG_ANOTHER_ATTRIBUTE = 2150;

    /** By the code of the attribute packets. */
    private static final List<Attribute> ATTRIBUTES =
            List.of(Attribute.FIRE, Attribute.WATER, Attribute.WIND, Attribute.EARTH, Attribute.HOLY, Attribute.DARK);

    private final int itemId;
    private final int stoneItemId;
    private final int count;

    private enum Phase {
        USING_STONE,
        ENCHANTING,
        CANCELLING
    }

    private Phase phase = Phase.USING_STONE;

    /** Stones in the used stack, known from {@link Phase#ENCHANTING} on. */
    private long stones;

    private boolean itemsSpent;
    private @Nullable EnchantItemAttributeRefusalReason hint;

    /** @throws ArithmeticException an id of the command does not fit the wire */
    public EnchantItemAttributeScenario(EnchantItemAttributeCommand command) {
        this.itemId = Math.toIntExact(command.getItemId());
        this.stoneItemId = Math.toIntExact(command.getStoneItemId());
        this.count = command.getCount();
    }

    @Override
    public Step<EnchantItemAttributeOutcome, EnchantItemAttributeRefusalReason> start() {
        return ClientPackets.send(new CUseItem(stoneItemId, false));
    }

    @Override
    public Step<EnchantItemAttributeOutcome, EnchantItemAttributeRefusalReason> onPacket(byte[] packet) {
        final ByteBuf body = Unpooled.wrappedBuffer(packet);
        final int opcode = body.readUnsignedByte();
        if (opcode == GameServerOpcode.SYSTEM_MSG.opcode()) {
            final int message = SSystemMsg.read(body).id();
            return switch (phase) {
                case USING_STONE -> onStoneMessage(message);
                case ENCHANTING -> onEnchantMessage(message);
                case CANCELLING -> message == MSG_ATTRIBUTE_CANCELLED ? notApplicable() : new Step.Wait<>();
            };
        }
        if (opcode == GameServerOpcode.ACTION_FAIL.opcode()) {
            // It also answers other actions of the character, so it never decides on its own.
            hint = EnchantItemAttributeRefusalReason.ACTIONS_DISABLED;
            return new Step.Wait<>();
        }
        if (opcode != GameServerExOpcode.PREFIX) {
            return new Step.Wait<>();
        }
        final int exOpcode = body.readUnsignedShortLE();
        if ((phase == Phase.USING_STONE)
                && (exOpcode == GameServerExOpcode.EX_CHOOSE_INVENTORY_ATTRIBUTE_ITEM.opcode())) {
            return onItems(SExChooseInventoryAttributeItem.read(body));
        }
        if ((phase == Phase.ENCHANTING) && (exOpcode == GameServerExOpcode.EX_ATTRIBUTE_ENCHANT_RESULT.opcode())) {
            return new Step.Done<>(outcome(SExAttributeEnchantResult.read(body)));
        }
        return new Step.Wait<>();
    }

    @Override
    public Step<EnchantItemAttributeOutcome, EnchantItemAttributeRefusalReason> noMoreReplies() {
        return switch (phase) {
            case USING_STONE -> new Step.Refused<>(EnchantItemAttributeRefusalReason.ACTIONS_DISABLED);
            case ENCHANTING -> {
                if (itemsSpent) {
                    throw new IllegalStateException("Items were spent and no result came");
                }
                yield new Step.Unanswered<>(hint);
            }
            case CANCELLING -> notApplicable();
        };
    }

    private Step<EnchantItemAttributeOutcome, EnchantItemAttributeRefusalReason> onItems(
            SExChooseInventoryAttributeItem window) {
        if (!window.itemObjectIds().contains(itemId)) {
            phase = Phase.CANCELLING;
            return ClientPackets.send(CExChooseInventoryAttributeItem.cancel());
        }
        phase = Phase.ENCHANTING;
        stones = window.stoneCount();
        hint = null;
        return ClientPackets.send(new CExChooseInventoryAttributeItem(itemId, count));
    }

    private Step<EnchantItemAttributeOutcome, EnchantItemAttributeRefusalReason> onStoneMessage(int message) {
        return message == MSG_ITEM_USE_WHILE_STORE_OPEN
                ? new Step.Refused<>(EnchantItemAttributeRefusalReason.STORE_OR_TRADE_OPEN)
                : new Step.Wait<>();
    }

    private Step<EnchantItemAttributeOutcome, EnchantItemAttributeRefusalReason> onEnchantMessage(int message) {
        switch (message) {
            case MSG_ATTRIBUTE_WHILE_STORE_OPEN -> {
                return new Step.Refused<>(EnchantItemAttributeRefusalReason.STORE_OR_TRADE_OPEN);
            }
            case MSG_ATTRIBUTE_REQUIREMENT_NOT_MET, MSG_ANOTHER_ATTRIBUTE -> {
                return notApplicable();
            }
            // Also comes after the stones are spent, before the result or instead of it.
            case MSG_ATTRIBUTE_CANCELLED -> hint = EnchantItemAttributeRefusalReason.STONE_NOT_APPLICABLE;
            case MSG_ITEMS_DISAPPEARED, MSG_ITEM_DISAPPEARED -> itemsSpent = true;
            case MSG_NOT_ENOUGH_ITEMS -> hint = EnchantItemAttributeRefusalReason.MATERIAL_NOT_FOUND;
            default -> {}
        }
        return new Step.Wait<>();
    }

    private EnchantItemAttributeOutcome outcome(SExAttributeEnchantResult result) {
        if (result.attribute() >= ATTRIBUTES.size()) {
            throw new PacketDecodeException("Unknown attribute " + result.attribute());
        }
        return EnchantItemAttributeOutcome.builder()
                .attribute(ATTRIBUTES.get(result.attribute()))
                .previousPower(result.previousPower())
                .power(result.power())
                .successCount(result.successCount())
                .failCount(result.failCount())
                .stopReason(stopReason(result.successCount() + result.failCount()))
                .build();
    }

    private AttributeEnchantStopReason stopReason(int attempts) {
        if (attempts < Math.min(count, stones)) {
            return AttributeEnchantStopReason.LIMIT_REACHED;
        }
        return attempts == count ? AttributeEnchantStopReason.COUNT_DONE : AttributeEnchantStopReason.STONES_EXHAUSTED;
    }

    private static Step<EnchantItemAttributeOutcome, EnchantItemAttributeRefusalReason> notApplicable() {
        return new Step.Refused<>(EnchantItemAttributeRefusalReason.STONE_NOT_APPLICABLE);
    }
}
