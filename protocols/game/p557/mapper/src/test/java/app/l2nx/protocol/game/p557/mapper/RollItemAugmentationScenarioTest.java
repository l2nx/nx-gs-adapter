/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.l2nx.gs.adapter.api.domain.item.ItemAugmentation;
import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.RollItemAugmentationCommand;
import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.model.ItemAugmentationRefusalReason;
import app.l2nx.protocol.game.p557.clientpackets.CRequestRefine;
import app.l2nx.protocol.game.p557.serverpackets.GameServerPacket;
import app.l2nx.protocol.game.p557.serverpackets.SExVariationResult;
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

class RollItemAugmentationScenarioTest {
    private static final int ITEM = 0x10014a2c;
    private static final int LIFE_STONE = 0x10014a2b;

    private final RollItemAugmentationScenario scenario =
            new RollItemAugmentationScenario(RollItemAugmentationCommand.builder()
                    .characterId(7)
                    .itemId(ITEM)
                    .itemTemplateId(80)
                    .lifeStoneItemId(LIFE_STONE)
                    .lifeStoneItemTemplateId(8723)
                    .deadline(Instant.EPOCH)
                    .idempotencyKey(new UUID(0, 1))
                    .initiator(CommandInitiator.builder()
                            .source(CommandInitiator.USER_SOURCE)
                            .userId(new UUID(0, 2))
                            .build())
                    .build());

    @Test
    void start_shouldRollTheStoneOnTheItem() {
        assertThat(scenario.start())
                .isInstanceOfSatisfying(
                        Step.Send.class,
                        send -> assertThat((byte[]) send.packets().getFirst())
                                .isEqualTo(encoded(new CRequestRefine(ITEM, LIFE_STONE))));
    }

    @ParameterizedTest(name = "{0} / {1}")
    @CsvSource({"17508, 25002, 17508, 25002", "17508, 0, 17508,", "0, 25002, 25002,"})
    void noMoreReplies_shouldReportTheOptions_whenTheResultStood(
            int option1, int option2, int expected1, Integer expected2) {
        assertWaits(scenario.onPacket(result(option1, option2, 0)));
        assertWaits(scenario.onPacket(bytes(new SNetPing(7))));

        assertThat(scenario.noMoreReplies()).isEqualTo(new Step.Done<>(new ItemAugmentation(expected1, expected2)));
    }

    @Test
    void onPacket_shouldFail_whenTheResultIsTakenBack() {
        scenario.onPacket(result(17508, 25002, 0));

        assertThatThrownBy(() -> scenario.onPacket(refused())).isInstanceOf(IllegalStateException.class);
    }

    @ParameterizedTest(name = "{0} / {1} / {2}")
    @CsvSource({"17508, 25002, 1", "0, 0, 0"})
    void onPacket_shouldFail_whenTheContractHasNoPlaceForTheOptions(int option1, int option2, int option3) {
        assertThatThrownBy(() -> scenario.onPacket(result(option1, option2, option3)))
                .isInstanceOf(IllegalStateException.class);
    }

    @ParameterizedTest(name = "message {0}: {1}")
    @CsvSource({
        "1972, CHARACTER_BUSY",
        "1975, CHARACTER_BUSY",
        "1977, CHARACTER_BUSY",
        "1974, ACTIONS_DISABLED",
        "1976, ACTIONS_DISABLED",
        "1978, ACTIONS_DISABLED",
        "279, INSUFFICIENT_FEE"
    })
    void onPacket_shouldRefuse_whenAMessageToldWhy(int message, ItemAugmentationRefusalReason expected) {
        assertWaits(scenario.onPacket(message(message)));
        assertWaits(scenario.onPacket(message(2001)));

        assertThat(scenario.onPacket(refused())).isEqualTo(new Step.Refused<>(expected));
    }

    @Test
    void onPacket_shouldEndUnanswered_whenNothingToldWhy() {
        assertThat(scenario.onPacket(refused())).isEqualTo(new Step.Unanswered<>(null));
    }

    @Test
    void noMoreReplies_shouldEndUnanswered_whenNoResultCame() {
        assertWaits(scenario.onPacket(message(1972)));

        assertThat(scenario.noMoreReplies()).isEqualTo(new Step.Unanswered<>(null));
    }

    private static byte[] encoded(CRequestRefine packet) {
        final ByteBuf out = Unpooled.buffer();
        packet.encode(out);
        return ByteBufUtil.getBytes(out);
    }

    private static byte[] result(int option1, int option2, int option3) {
        return bytes(new SExVariationResult(option1, option2, option3, 0, 0, true));
    }

    private static byte[] refused() {
        return bytes(new SExVariationResult(0, 0, 0, 0, 0, false));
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
