/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.l2nx.gs.adapter.api.domain.item.ItemAugmentation;
import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.ApplyItemAugmentationCommand;
import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.model.ItemAugmentationRefusalReason;
import app.l2nx.protocol.game.p557.clientpackets.CExApplyVariationOption;
import app.l2nx.protocol.game.p557.serverpackets.GameServerPacket;
import app.l2nx.protocol.game.p557.serverpackets.SExApplyVariationOption;
import app.l2nx.protocol.game.p557.serverpackets.SNetPing;
import app.l2nx.protocol.game.p557.serverpackets.SSystemMsg;
import app.l2nx.protocol.game.scenario.Step;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ApplyItemAugmentationScenarioTest {
    private static final int ITEM = 0x10014a2c;
    private static final int OTHER_ITEM = 0x10014a2d;
    private static final ItemAugmentation CANDIDATE = new ItemAugmentation(17508, 25002);

    private final ApplyItemAugmentationScenario scenario = scenario(CANDIDATE);

    @ParameterizedTest(name = "{0} / {1}")
    @CsvSource({"17508, 25002, 25002", "17508, , 0"})
    void start_shouldApplyTheCandidate(int option1, Integer option2, int expected2) {
        assertThat(scenario(new ItemAugmentation(option1, option2)).start())
                .isInstanceOfSatisfying(
                        Step.Send.class,
                        send -> assertThat((byte[]) send.packets().getFirst())
                                .isEqualTo(encoded(new CExApplyVariationOption(ITEM, option1, expected2, 0))));
    }

    @Test
    void onPacket_shouldReportTheCandidate_whenTheServerAppliedIt() {
        assertWaits(scenario.onPacket(bytes(new SNetPing(7))));
        assertWaits(scenario.onPacket(applied(OTHER_ITEM, 17508)));

        assertThat(scenario.onPacket(applied(ITEM, 17508))).isEqualTo(new Step.Done<>(CANDIDATE));
    }

    @Test
    void onPacket_shouldFail_whenOtherOptionsWereApplied() {
        assertThatThrownBy(() -> scenario.onPacket(applied(ITEM, 17509))).isInstanceOf(IllegalStateException.class);
    }

    @ParameterizedTest(name = "message {0}: {1}")
    @CsvSource({"1972, CHARACTER_BUSY", "1977, CHARACTER_BUSY", "1978, ACTIONS_DISABLED"})
    void onPacket_shouldRefuse_whenAMessageToldWhy(int message, ItemAugmentationRefusalReason expected) {
        assertWaits(scenario.onPacket(message(message)));

        assertThat(scenario.onPacket(refused())).isEqualTo(new Step.Refused<>(expected));
    }

    @Test
    void onPacket_shouldEndUnanswered_whenNothingToldWhy() {
        assertThat(scenario.onPacket(refused())).isEqualTo(new Step.Unanswered<>(null));
    }

    @Test
    void noMoreReplies_shouldEndUnanswered() {
        assertThat(scenario.noMoreReplies()).isEqualTo(new Step.Unanswered<>(null));
    }

    private static ApplyItemAugmentationScenario scenario(ItemAugmentation candidate) {
        return new ApplyItemAugmentationScenario(ApplyItemAugmentationCommand.builder()
                .characterId(7)
                .itemId(ITEM)
                .itemTemplateId(80)
                .candidate(candidate)
                .deadline(Instant.EPOCH)
                .idempotencyKey(new UUID(0, 1))
                .initiator(CommandInitiator.builder()
                        .source(CommandInitiator.USER_SOURCE)
                        .userId(new UUID(0, 2))
                        .build())
                .build());
    }

    private static byte[] encoded(CExApplyVariationOption packet) {
        final ByteBuf out = Unpooled.buffer();
        packet.encode(out);
        return ByteBufUtil.getBytes(out);
    }

    private static byte[] applied(int itemId, int option1) {
        return bytes(new SExApplyVariationOption(true, itemId, option1, 25002, 0));
    }

    private static byte[] refused() {
        return bytes(new SExApplyVariationOption(false, 0, 0, 0, 0));
    }

    private static void assertWaits(Step<ItemAugmentation, ItemAugmentationRefusalReason> step) {
        assertThat(step).isEqualTo(new Step.Wait<>());
    }

    private static byte[] message(int id) {
        return bytes(new SSystemMsg(id));
    }

    private static byte[] bytes(GameServerPacket packet) {
        final ByteBuf out = Unpooled.buffer();
        packet.write(out);
        return ByteBufUtil.getBytes(out);
    }
}
