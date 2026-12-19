/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.gs.adapter.api.domain.item.ItemAugmentation;
import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.RollItemAugmentationCommand;
import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.model.ItemAugmentationRefusalReason;
import app.l2nx.protocol.game.p557.clientpackets.CRequestRefine;
import app.l2nx.protocol.game.p557.serverpackets.GameServerExOpcode;
import app.l2nx.protocol.game.p557.serverpackets.GameServerOpcode;
import app.l2nx.protocol.game.p557.serverpackets.SExVariationResult;
import app.l2nx.protocol.game.p557.serverpackets.SSystemMsg;
import app.l2nx.protocol.game.scenario.Scenario;
import app.l2nx.protocol.game.scenario.Step;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.jspecify.annotations.Nullable;

/**
 * The server sends the result before it spends and takes it back if the spend fails, so only the end of the replies
 * settles the roll. Whether the options went on the item or wait as a candidate is for the runner to tell.
 */
public final class RollItemAugmentationScenario implements Scenario<ItemAugmentation, ItemAugmentationRefusalReason> {
    private final CRequestRefine request;

    private @Nullable ItemAugmentation drawn;
    private @Nullable ItemAugmentationRefusalReason refusal;

    public RollItemAugmentationScenario(RollItemAugmentationCommand command) {
        this.request = CRequestRefine.builder()
                .objectId(Math.toIntExact(command.getItemId()))
                .lifeStoneObjectId(Math.toIntExact(command.getLifeStoneItemId()))
                .build();
    }

    @Override
    public Step<ItemAugmentation, ItemAugmentationRefusalReason> start() {
        return ClientPackets.send(request);
    }

    @Override
    public Step<ItemAugmentation, ItemAugmentationRefusalReason> onPacket(byte[] packet) {
        final ByteBuf body = Unpooled.wrappedBuffer(packet);
        final int opcode = body.readUnsignedByte();
        if (opcode == GameServerOpcode.SYSTEM_MSG.opcode()) {
            final ItemAugmentationRefusalReason told =
                    AugmentationMessages.refusal(SSystemMsg.read(body).id());
            refusal = told != null ? told : refusal;
        } else if ((opcode == GameServerExOpcode.PREFIX)
                && (body.readUnsignedShortLE() == GameServerExOpcode.EX_VARIATION_RESULT.opcode())) {
            return onResult(SExVariationResult.read(body));
        }
        return new Step.Wait<>();
    }

    @Override
    public Step<ItemAugmentation, ItemAugmentationRefusalReason> noMoreReplies() {
        return drawn != null ? new Step.Done<>(drawn) : new Step.Unanswered<>(null);
    }

    private Step<ItemAugmentation, ItemAugmentationRefusalReason> onResult(SExVariationResult result) {
        if (result.success()) {
            drawn = augmentation(result);
            return new Step.Wait<>();
        }
        if (drawn != null) {
            throw new IllegalStateException("The server took the result of the roll back");
        }
        return refusal != null ? new Step.Refused<>(refusal) : new Step.Unanswered<>(null);
    }

    private static ItemAugmentation augmentation(SExVariationResult result) {
        if ((result.option3() != 0) || ((result.option1() == 0) && (result.option2() == 0))) {
            throw new IllegalStateException("Unexpected options of a roll: " + result);
        }
        if (result.option1() == 0) {
            return new ItemAugmentation(result.option2(), null);
        }
        return new ItemAugmentation(result.option1(), result.option2() == 0 ? null : result.option2());
    }
}
