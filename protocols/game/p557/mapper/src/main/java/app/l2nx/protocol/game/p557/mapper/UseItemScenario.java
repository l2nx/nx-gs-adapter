/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.gs.adapter.api.kafka.commands.item.use.ItemUseRefusalReason;
import app.l2nx.gs.adapter.api.kafka.commands.item.use.UseItemCommand;
import app.l2nx.protocol.game.p557.clientpackets.CUseItem;
import app.l2nx.protocol.game.p557.serverpackets.GameServerOpcode;
import app.l2nx.protocol.game.p557.serverpackets.SInventoryUpdate;
import app.l2nx.protocol.game.p557.serverpackets.SInventoryUpdate.ChangeType;
import app.l2nx.protocol.game.p557.serverpackets.SSystemMsg;
import app.l2nx.protocol.game.p557.serverpackets.SystemMessageParam;
import app.l2nx.protocol.game.scenario.Scenario;
import app.l2nx.protocol.game.scenario.Step;
import app.l2nx.protocol.game.scenario.UseItemOutcome;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * The server opens, reads or equips whatever it is given, so the runner starts it only for a usable item. A server may
 * take the item after the current hit or on cast success, so the runner waits out silence.
 */
public final class UseItemScenario implements Scenario<UseItemOutcome, ItemUseRefusalReason> {
    private static final int MSG_REUSE_SECONDS = 2303;
    private static final int MSG_REUSE_MINUTES = 2304;
    private static final int MSG_REUSE_HOURS = 2305;

    private final int itemId;
    private final int itemTemplateId;
    private final long countBefore;
    private final Set<Integer> useSkillIds;

    private @Nullable ItemUseRefusalReason hint;

    /**
     * @param countBefore pieces of the item, read just before {@link #start()}
     * @param useSkillIds the item's skills cast on use: servers name the skill, not the item, when it holds the reuse
     * @throws ArithmeticException an id of the command does not fit the wire
     */
    public UseItemScenario(UseItemCommand command, long countBefore, Set<Integer> useSkillIds) {
        this.itemId = Math.toIntExact(command.getItemId());
        this.itemTemplateId = Math.toIntExact(command.getItemTemplateId());
        this.countBefore = countBefore;
        this.useSkillIds = Set.copyOf(useSkillIds);
    }

    @Override
    public Step<UseItemOutcome, ItemUseRefusalReason> start() {
        return ClientPackets.send(new CUseItem(itemId, false));
    }

    @Override
    public Step<UseItemOutcome, ItemUseRefusalReason> onPacket(byte[] packet) {
        final ByteBuf body = Unpooled.wrappedBuffer(packet);
        final int opcode = body.readUnsignedByte();
        if (opcode == GameServerOpcode.INVENTORY_UPDATE.opcode()) {
            return onUpdate(SInventoryUpdate.read(body));
        }
        if (opcode == GameServerOpcode.SYSTEM_MSG.opcode()) {
            return onMessage(SSystemMsg.read(body));
        }
        return new Step.Wait<>();
    }

    @Override
    public Step<UseItemOutcome, ItemUseRefusalReason> noMoreReplies() {
        return new Step.Unanswered<>(hint);
    }

    private Step<UseItemOutcome, ItemUseRefusalReason> onUpdate(SInventoryUpdate update) {
        for (SInventoryUpdate.Change change : update.changes()) {
            if (change.item().objectId() != itemId) {
                continue;
            }
            if (change.type() == ChangeType.REMOVED) {
                return new Step.Done<>(new UseItemOutcome(0));
            }
            if (change.item().count() < countBefore) {
                return new Step.Done<>(new UseItemOutcome(change.item().count()));
            }
        }
        return new Step.Wait<>();
    }

    private Step<UseItemOutcome, ItemUseRefusalReason> onMessage(SSystemMsg message) {
        if (isReuseOfTheItem(message)) {
            return new Step.Refused<>(ItemUseRefusalReason.REUSE_DELAY);
        }
        final ItemUseRefusalReason likely = ItemUseMessages.hint(message.id());
        hint = likely == null ? hint : likely;
        return new Step.Wait<>();
    }

    private boolean isReuseOfTheItem(SSystemMsg message) {
        return switch (message.id()) {
            case MSG_REUSE_SECONDS, MSG_REUSE_MINUTES, MSG_REUSE_HOURS ->
                (message.params() != null) && message.params().stream().anyMatch(this::namesTheItem);
            default -> false;
        };
    }

    private boolean namesTheItem(SystemMessageParam param) {
        return switch (param) {
            case SystemMessageParam.ItemName item -> item.itemId() == itemTemplateId;
            case SystemMessageParam.SkillName skill -> useSkillIds.contains(skill.id());
            default -> false;
        };
    }
}
