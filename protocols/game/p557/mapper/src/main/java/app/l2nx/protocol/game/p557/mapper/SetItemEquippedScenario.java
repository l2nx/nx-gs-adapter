/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.gs.adapter.api.kafka.commands.item.use.ItemUseRefusalReason;
import app.l2nx.gs.adapter.api.kafka.commands.item.use.SetItemEquippedCommand;
import app.l2nx.protocol.game.p557.clientpackets.CUseItem;
import app.l2nx.protocol.game.p557.serverpackets.GameServerOpcode;
import app.l2nx.protocol.game.p557.serverpackets.Item;
import app.l2nx.protocol.game.p557.serverpackets.SInventoryUpdate;
import app.l2nx.protocol.game.p557.serverpackets.SInventoryUpdate.ChangeType;
import app.l2nx.protocol.game.p557.serverpackets.SSystemMsg;
import app.l2nx.protocol.game.scenario.Scenario;
import app.l2nx.protocol.game.scenario.SetItemEquippedOutcome;
import app.l2nx.protocol.game.scenario.Step;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * The packet toggles and the server uses whatever it is given, so the runner starts it only for an equippable item
 * not yet in the wanted state. A server may postpone the change until a hit or cast ends, so the runner waits out silence.
 */
public final class SetItemEquippedScenario implements Scenario<SetItemEquippedOutcome, ItemUseRefusalReason> {
    private final int itemId;
    private final boolean equipped;

    private final Set<Long> changedItemIds = new LinkedHashSet<>();
    private boolean inWantedState;
    private @Nullable ItemUseRefusalReason hint;

    /** @throws ArithmeticException an id of the command does not fit the wire */
    public SetItemEquippedScenario(SetItemEquippedCommand command) {
        this.itemId = Math.toIntExact(command.getItemId());
        this.equipped = command.isEquipped();
    }

    @Override
    public Step<SetItemEquippedOutcome, ItemUseRefusalReason> start() {
        return ClientPackets.send(new CUseItem(itemId, false));
    }

    @Override
    public Step<SetItemEquippedOutcome, ItemUseRefusalReason> onPacket(byte[] packet) {
        final ByteBuf body = Unpooled.wrappedBuffer(packet);
        final int opcode = body.readUnsignedByte();
        if (opcode == GameServerOpcode.INVENTORY_UPDATE.opcode()) {
            onUpdate(SInventoryUpdate.read(body));
        } else if (opcode == GameServerOpcode.SYSTEM_MSG.opcode()) {
            final ItemUseRefusalReason likely =
                    ItemUseMessages.hint(SSystemMsg.read(body).id());
            hint = likely == null ? hint : likely;
        }
        return new Step.Wait<>();
    }

    @Override
    public Step<SetItemEquippedOutcome, ItemUseRefusalReason> noMoreReplies() {
        return inWantedState
                ? new Step.Done<>(new SetItemEquippedOutcome(List.copyOf(changedItemIds)))
                : new Step.Unanswered<>(hint);
    }

    private void onUpdate(SInventoryUpdate update) {
        for (SInventoryUpdate.Change change : update.changes()) {
            final Item item = change.item();
            changedItemIds.add((long) item.objectId());
            if (item.objectId() == itemId) {
                // The last change wins: the server may take an item off again right after it was put on.
                inWantedState = (change.type() != ChangeType.REMOVED) && ((item.equipped() != 0) == equipped);
            }
        }
    }
}
