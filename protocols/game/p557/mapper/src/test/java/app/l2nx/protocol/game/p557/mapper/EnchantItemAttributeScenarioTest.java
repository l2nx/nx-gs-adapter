/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import static app.l2nx.gs.adapter.api.kafka.commands.item.attribute.model.EnchantItemAttributeRefusalReason.ACTIONS_DISABLED;
import static app.l2nx.gs.adapter.api.kafka.commands.item.attribute.model.EnchantItemAttributeRefusalReason.STONE_NOT_APPLICABLE;
import static app.l2nx.gs.adapter.api.kafka.commands.item.attribute.model.EnchantItemAttributeRefusalReason.STORE_OR_TRADE_OPEN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.l2nx.gs.adapter.api.domain.Attribute;
import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.item.attribute.EnchantItemAttributeCommand;
import app.l2nx.gs.adapter.api.kafka.commands.item.attribute.model.AttributeEnchantStopReason;
import app.l2nx.gs.adapter.api.kafka.commands.item.attribute.model.EnchantItemAttributeRefusalReason;
import app.l2nx.protocol.codec.PacketDecodeException;
import app.l2nx.protocol.game.p557.clientpackets.CExChooseInventoryAttributeItem;
import app.l2nx.protocol.game.p557.clientpackets.CUseItem;
import app.l2nx.protocol.game.p557.clientpackets.GameClientPacket;
import app.l2nx.protocol.game.p557.serverpackets.GameServerPacket;
import app.l2nx.protocol.game.p557.serverpackets.SActionFail;
import app.l2nx.protocol.game.p557.serverpackets.SExAttributeEnchantResult;
import app.l2nx.protocol.game.p557.serverpackets.SExChooseInventoryAttributeItem;
import app.l2nx.protocol.game.p557.serverpackets.SNetPing;
import app.l2nx.protocol.game.p557.serverpackets.SSystemMsg;
import app.l2nx.protocol.game.scenario.EnchantItemAttributeOutcome;
import app.l2nx.protocol.game.scenario.Step;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class EnchantItemAttributeScenarioTest {
    private static final int ITEM = 0x10014a2c;
    private static final int OTHER_ITEM = 0x10014a2d;
    private static final int STONE = 0x10014a2b;

    private final EnchantItemAttributeScenario scenario = scenario(10);

    @Nested
    class UsingTheStone {
        @Test
        void start_shouldUseTheStone() {
            assertSends(scenario.start(), new CUseItem(STONE, false));
        }

        @Test
        void onPacket_shouldEnchantTheItem_whenTheServerListsIt() {
            scenario.start();

            assertSends(scenario.onPacket(window(37, OTHER_ITEM, ITEM)), new CExChooseInventoryAttributeItem(ITEM, 10));
        }

        @Test
        void onPacket_shouldRefuse_whenAStoreIsOpen() {
            scenario.start();

            assertRefused(scenario.onPacket(bytes(new SSystemMsg(1065))), STORE_OR_TRADE_OPEN);
        }

        @Test
        void onPacket_shouldWait_whenThePacketIsNotItsOwn() {
            scenario.start();

            assertWaits(scenario.onPacket(bytes(new SNetPing(7))));
            assertWaits(scenario.onPacket(new byte[] {(byte) 0xFE, 0x57, 0x02, 1, 2, 3}));
            assertWaits(scenario.onPacket(bytes(new SSystemMsg(2143))));
            assertWaits(scenario.onPacket(result(1, 0)));
            assertSends(scenario.onPacket(window(37, ITEM)), new CExChooseInventoryAttributeItem(ITEM, 10));
        }

        @ParameterizedTest(name = "ActionFail came: {0}")
        @ValueSource(booleans = {true, false})
        void noMoreReplies_shouldRefuse(boolean actionFailed) {
            scenario.start();
            if (actionFailed) {
                assertWaits(scenario.onPacket(bytes(new SActionFail(0))));
            }

            assertRefused(scenario.noMoreReplies(), ACTIONS_DISABLED);
        }
    }

    @Nested
    class ItemNotListed {
        @Test
        void onPacket_shouldCancelTheStone_thenRefuse() {
            scenario.start();

            assertSends(scenario.onPacket(window(37, OTHER_ITEM)), new CExChooseInventoryAttributeItem(-1, 0));
            assertWaits(scenario.onPacket(bytes(new SSystemMsg(1065))));
            assertRefused(scenario.onPacket(bytes(new SSystemMsg(2145))), STONE_NOT_APPLICABLE);
        }

        @Test
        void noMoreReplies_shouldRefuse_whenTheCancelIsNotAnswered() {
            scenario.start();
            scenario.onPacket(window(37, OTHER_ITEM));

            assertRefused(scenario.noMoreReplies(), STONE_NOT_APPLICABLE);
        }
    }

    @Nested
    class Enchanting {
        @Test
        void onPacket_shouldReportTheBatch() {
            enchanting(scenario, 37);

            assertThat(scenario.onPacket(result(7, 3)))
                    .isEqualTo(new Step.Done<>(EnchantItemAttributeOutcome.builder()
                            .attribute(Attribute.WIND)
                            .previousPower(100)
                            .power(150)
                            .successCount(7)
                            .failCount(3)
                            .stopReason(AttributeEnchantStopReason.COUNT_DONE)
                            .build()));
        }

        @ParameterizedTest(name = "count {0}, stones {1}, attempts {2}+{3}: {4}")
        @CsvSource({
            "10, 37, 4, 2, LIMIT_REACHED",
            "10, 37, 10, 0, COUNT_DONE",
            "10, 6, 5, 1, STONES_EXHAUSTED",
            "10, 6, 2, 1, LIMIT_REACHED",
            "10, 10, 4, 6, COUNT_DONE",
            "1, 1, 0, 1, COUNT_DONE"
        })
        void onPacket_shouldTellWhyTheBatchStopped(
                int count, long stones, int successes, int failures, AttributeEnchantStopReason expected) {
            final EnchantItemAttributeScenario asked = scenario(count);
            enchanting(asked, stones);

            assertThat(asked.onPacket(result(successes, failures)))
                    .isInstanceOfSatisfying(
                            Step.Done.class,
                            done -> assertThat(((EnchantItemAttributeOutcome) done.outcome()).stopReason())
                                    .isEqualTo(expected));
        }

        @Test
        void onPacket_shouldReportTheBatch_whenMessagesComeBeforeTheResult() {
            enchanting(scenario, 37);

            assertWaits(scenario.onPacket(bytes(new SActionFail(0))));
            assertWaits(scenario.onPacket(bytes(new SSystemMsg(301))));
            assertWaits(scenario.onPacket(bytes(new SSystemMsg(2145))));
            assertWaits(scenario.onPacket(window(37, ITEM)));

            assertThat(scenario.onPacket(result(4, 2))).isInstanceOf(Step.Done.class);
        }

        @ParameterizedTest
        @CsvSource({"2143, STORE_OR_TRADE_OPEN", "2146, STONE_NOT_APPLICABLE", "2150, STONE_NOT_APPLICABLE"})
        void onPacket_shouldRefuse_whenTheMessageIsOfThisRequestOnly(
                int message, EnchantItemAttributeRefusalReason expected) {
            enchanting(scenario, 37);

            assertRefused(scenario.onPacket(bytes(new SSystemMsg(message))), expected);
        }

        @ParameterizedTest
        @CsvSource({"2145, STONE_NOT_APPLICABLE", "351, MATERIAL_NOT_FOUND"})
        void noMoreReplies_shouldBeUnansweredWithTheLikelyReason(
                int message, EnchantItemAttributeRefusalReason expected) {
            enchanting(scenario, 37);
            scenario.onPacket(bytes(new SSystemMsg(message)));

            assertThat(scenario.noMoreReplies()).isEqualTo(new Step.Unanswered<>(expected));
        }

        @Test
        void noMoreReplies_shouldBeUnanswered_whenTheActionFailed() {
            enchanting(scenario, 37);
            scenario.onPacket(bytes(new SActionFail(0)));

            assertThat(scenario.noMoreReplies()).isEqualTo(new Step.Unanswered<>(ACTIONS_DISABLED));
        }

        @ParameterizedTest
        @ValueSource(ints = {301, 302})
        void noMoreReplies_shouldThrow_whenItemsWereSpentWithoutAResult(int disappeared) {
            enchanting(scenario, 37);
            assertWaits(scenario.onPacket(bytes(new SSystemMsg(disappeared))));
            assertWaits(scenario.onPacket(bytes(new SSystemMsg(2145))));

            assertThatThrownBy(scenario::noMoreReplies).isInstanceOf(IllegalStateException.class);
        }

        @Test
        void noMoreReplies_shouldBeUnansweredWithoutAHint_whenOnlyTheStoneWasAnswered() {
            scenario.start();
            scenario.onPacket(bytes(new SActionFail(0)));
            scenario.onPacket(window(37, ITEM));

            assertThat(scenario.noMoreReplies()).isEqualTo(new Step.Unanswered<>(null));
        }

        @Test
        void onPacket_shouldThrow_whenTheResultIsBroken() {
            enchanting(scenario, 37);
            final byte[] whole = result(7, 3);
            final byte[] cut = Arrays.copyOf(whole, whole.length - 3);
            final byte[] unknownAttribute = bytes(new SExAttributeEnchantResult(0, true, 6, 100, 150, 7, 3));

            assertThatThrownBy(() -> scenario.onPacket(cut)).isInstanceOf(PacketDecodeException.class);
            assertThatThrownBy(() -> scenario.onPacket(unknownAttribute)).isInstanceOf(PacketDecodeException.class);
        }
    }

    private static void enchanting(EnchantItemAttributeScenario scenario, long stones) {
        scenario.start();
        scenario.onPacket(window(stones, ITEM));
    }

    private static EnchantItemAttributeScenario scenario(int count) {
        return new EnchantItemAttributeScenario(EnchantItemAttributeCommand.builder()
                .characterId(1)
                .itemId(ITEM)
                .itemTemplateId(6608)
                .stoneItemId(STONE)
                .stoneItemTemplateId(9548)
                .count(count)
                .ownerVerified(true)
                .deadline(Instant.EPOCH)
                .idempotencyKey(new UUID(0, 1))
                .initiator(CommandInitiator.builder()
                        .source(CommandInitiator.USER_SOURCE)
                        .userId(new UUID(0, 2))
                        .build())
                .build());
    }

    private static byte[] window(long stones, Integer... items) {
        return bytes(new SExChooseInventoryAttributeItem(9548, stones, 2, 3, List.of(items)));
    }

    private static byte[] result(int successes, int failures) {
        return bytes(new SExAttributeEnchantResult(0, true, 2, 100, 150, successes, failures));
    }

    private static byte[] bytes(GameServerPacket packet) {
        final ByteBuf out = Unpooled.buffer();
        packet.write(out);
        return ByteBufUtil.getBytes(out);
    }

    private static void assertSends(Step<?, ?> step, GameClientPacket expected) {
        final ByteBuf out = Unpooled.buffer();
        expected.encode(out);
        assertThat(step).isInstanceOf(Step.Send.class);
        assertThat(((Step.Send<?, ?>) step).packets()).containsExactly(ByteBufUtil.getBytes(out));
    }

    private static void assertWaits(Step<?, ?> step) {
        assertThat(step).isEqualTo(new Step.Wait<>());
    }

    private static void assertRefused(Step<?, ?> step, EnchantItemAttributeRefusalReason reason) {
        assertThat(step).isEqualTo(new Step.Refused<>(reason));
    }
}
