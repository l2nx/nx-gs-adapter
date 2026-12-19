/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.gs.adapter.api.domain.item.ItemAugmentation;
import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.ApplyItemAugmentationCommand;
import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.model.ItemAugmentationRefusalReason;
import app.l2nx.protocol.game.p557.clientpackets.CExApplyVariationOption;
import app.l2nx.protocol.game.p557.serverpackets.GameServerExOpcode;
import app.l2nx.protocol.game.p557.serverpackets.GameServerOpcode;
import app.l2nx.protocol.game.p557.serverpackets.SExApplyVariationOption;
import app.l2nx.protocol.game.p557.serverpackets.SSystemMsg;
import app.l2nx.protocol.game.scenario.Scenario;
import app.l2nx.protocol.game.scenario.Step;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.jspecify.annotations.Nullable;

/**
 * The runner has verified that the candidate is pending: the server also reports success for options the item already
 * carries.
 */
public final class ApplyItemAugmentationScenario implements Scenario<ItemAugmentation, ItemAugmentationRefusalReason> {
    private final ItemAugmentation candidate;
    private final CExApplyVariationOption request;

    private @Nullable ItemAugmentationRefusalReason refusal;

    public ApplyItemAugmentationScenario(ApplyItemAugmentationCommand command) {
        this.candidate = command.getCandidate();
        final Integer option2 = candidate.getOption2Id();
        this.request = CExApplyVariationOption.builder()
                .objectId(Math.toIntExact(command.getItemId()))
                .option1(candidate.getOption1Id())
                .option2(option2 == null ? 0 : option2)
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
                && (body.readUnsignedShortLE() == GameServerExOpcode.EX_APPLY_VARIATION_OPTION.opcode())) {
            return onAnswer(SExApplyVariationOption.read(body));
        }
        return new Step.Wait<>();
    }

    @Override
    public Step<ItemAugmentation, ItemAugmentationRefusalReason> noMoreReplies() {
        return new Step.Unanswered<>(null);
    }

    private Step<ItemAugmentation, ItemAugmentationRefusalReason> onAnswer(SExApplyVariationOption answer) {
        if (!answer.success()) {
            return refusal != null ? new Step.Refused<>(refusal) : new Step.Unanswered<>(null);
        }
        if (answer.objectId() != request.objectId()) {
            return new Step.Wait<>();
        }
        if ((answer.option1() != request.option1()) || (answer.option2() != request.option2())) {
            throw new IllegalStateException("The server applied other options: " + answer);
        }
        return new Step.Done<>(candidate);
    }
}
