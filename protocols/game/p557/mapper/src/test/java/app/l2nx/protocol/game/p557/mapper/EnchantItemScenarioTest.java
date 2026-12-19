/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import static app.l2nx.gs.adapter.api.kafka.commands.item.enchant.model.EnchantItemRefusalReason.ACTIONS_DISABLED;
import static app.l2nx.gs.adapter.api.kafka.commands.item.enchant.model.EnchantItemRefusalReason.SCROLL_NOT_APPLICABLE;
import static app.l2nx.gs.adapter.api.kafka.commands.item.enchant.model.EnchantItemRefusalReason.STORE_OR_TRADE_OPEN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.l2nx.gs.adapter.api.domain.item.EnchantFailureOutcome;
import app.l2nx.gs.adapter.api.domain.item.ReceivedItem;
import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.item.enchant.EnchantItemCommand;
import app.l2nx.gs.adapter.api.kafka.commands.item.enchant.model.EnchantItemRefusalReason;
import app.l2nx.protocol.codec.PacketDecodeException;
import app.l2nx.protocol.game.p557.clientpackets.CExTryToPutEnchantSupportItem;
import app.l2nx.protocol.game.p557.clientpackets.CExTryToPutEnchantTargetItem;
import app.l2nx.protocol.game.p557.clientpackets.CRequestEnchantItem;
import app.l2nx.protocol.game.p557.clientpackets.CUseItem;
import app.l2nx.protocol.game.p557.clientpackets.GameClientPacket;
import app.l2nx.protocol.game.p557.serverpackets.GameServerPacket;
import app.l2nx.protocol.game.p557.serverpackets.SActionFail;
import app.l2nx.protocol.game.p557.serverpackets.SChooseInventoryItem;
import app.l2nx.protocol.game.p557.serverpackets.SEnchantResult;
import app.l2nx.protocol.game.p557.serverpackets.SExPutEnchantSupportItemResult;
import app.l2nx.protocol.game.p557.serverpackets.SExPutEnchantTargetItemResult;
import app.l2nx.protocol.game.p557.serverpackets.SNetPing;
import app.l2nx.protocol.game.p557.serverpackets.SSystemMsg;
import app.l2nx.protocol.game.scenario.EnchantItemOutcome;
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

class EnchantItemScenarioTest {
    private static final int ITEM = 0x10014a2c;
    private static final int OTHER_ITEM = 0x10014a2f;
    private static final int SCROLL = 0x10014a2b;
    private static final int SCROLL_TEMPLATE = 729;
    private static final int SUPPORT_ITEM = 0x10014a2d;
    private static final int LEVEL = 4;

    private final EnchantItemScenario scenario =
            new EnchantItemScenario(command().build());
    private final EnchantItemScenario withSupportItem = new EnchantItemScenario(command()
            .supportItemId((long) SUPPORT_ITEM)
            .supportItemTemplateId(12362L)
            .build());

    @Nested
    class UsingTheScroll {
        @Test
        void start_shouldUseTheScroll() {
            assertSends(scenario.start(), new CUseItem(SCROLL, false));
        }

        @Test
        void onPacket_shouldPutTheItem_whenTheWindowOfTheScrollOpens() {
            scenario.start();

            assertSends(onPacket(new SChooseInventoryItem(SCROLL_TEMPLATE)), new CExTryToPutEnchantTargetItem(ITEM));
        }

        @ParameterizedTest
        @CsvSource({"1065, STORE_OR_TRADE_OPEN", "2188, CHARACTER_BUSY"})
        void onPacket_shouldRefuse_whenTheScrollCannotBeUsedNow(int message, EnchantItemRefusalReason expected) {
            scenario.start();

            assertRefused(onPacket(new SSystemMsg(message)), expected);
        }

        @Test
        void onPacket_shouldWait_whenThePacketIsNotItsOwn() {
            scenario.start();

            assertForeignPacketsWait();
            assertWaits(onPacket(new SChooseInventoryItem(SCROLL_TEMPLATE + 1)));
            assertWaits(onPacket(new SExPutEnchantTargetItemResult(ITEM)));
            assertWaits(onPacket(success(LEVEL + 1)));
            assertSends(onPacket(new SChooseInventoryItem(SCROLL_TEMPLATE)), new CExTryToPutEnchantTargetItem(ITEM));
        }

        @Test
        void noMoreReplies_shouldRefuse() {
            scenario.start();

            assertRefused(scenario.noMoreReplies(), ACTIONS_DISABLED);
        }
    }

    @Nested
    class PuttingTheItem {
        @Test
        void onPacket_shouldEnchant_whenTheItemIsAcceptedAndNoSupportItemIsNamed() {
            puttingTheItem(scenario);

            assertSends(onPacket(new SExPutEnchantTargetItemResult(ITEM)), new CRequestEnchantItem(ITEM));
        }

        @Test
        void onPacket_shouldRefuse_whenTheScrollDoesNotFitTheItem() {
            puttingTheItem(scenario);
            assertWaits(onPacket(new SSystemMsg(424)));

            assertRefused(onPacket(new SExPutEnchantTargetItemResult(0)), SCROLL_NOT_APPLICABLE);
        }

        @Test
        void onPacket_shouldRefuseAsDisabledActions_whenTheItemIsRefusedWithoutAReason() {
            puttingTheItem(scenario);

            assertRefused(onPacket(new SExPutEnchantTargetItemResult(0)), ACTIONS_DISABLED);
        }

        @Test
        void onPacket_shouldWait_whenThePacketIsNotItsOwn() {
            puttingTheItem(scenario);

            assertForeignPacketsWait();
            assertWaits(onPacket(new SExPutEnchantTargetItemResult(OTHER_ITEM)));
            assertWaits(onPacket(new SExPutEnchantSupportItemResult(0)));
            assertWaits(onPacket(new SSystemMsg(1065)));
            assertSends(onPacket(new SExPutEnchantTargetItemResult(ITEM)), new CRequestEnchantItem(ITEM));
        }

        @Test
        void noMoreReplies_shouldRefuse() {
            puttingTheItem(scenario);

            assertRefused(scenario.noMoreReplies(), ACTIONS_DISABLED);
        }
    }

    @Nested
    class PuttingTheSupportItem {
        @Test
        void onPacket_shouldPutTheSupportItemAndThenEnchant() {
            puttingTheItem(withSupportItem);

            assertSends(
                    withSupportItem.onPacket(bytes(new SExPutEnchantTargetItemResult(ITEM))),
                    new CExTryToPutEnchantSupportItem(SUPPORT_ITEM, ITEM));
            assertSends(
                    withSupportItem.onPacket(bytes(new SExPutEnchantSupportItemResult(SUPPORT_ITEM))),
                    new CRequestEnchantItem(ITEM));
        }

        @Test
        void onPacket_shouldRefuse_whenTheSupportItemIsRefused() {
            puttingTheSupportItem();

            assertRefused(
                    withSupportItem.onPacket(bytes(new SExPutEnchantSupportItemResult(0))), SCROLL_NOT_APPLICABLE);
        }

        @Test
        void onPacket_shouldWait_whenTheAnswerIsAboutAnotherItem() {
            puttingTheSupportItem();

            assertWaits(withSupportItem.onPacket(bytes(new SExPutEnchantSupportItemResult(OTHER_ITEM))));
            assertWaits(withSupportItem.onPacket(bytes(new SExPutEnchantTargetItemResult(0))));
        }

        @Test
        void noMoreReplies_shouldRefuse() {
            puttingTheSupportItem();

            assertRefused(withSupportItem.noMoreReplies(), ACTIONS_DISABLED);
        }
    }

    @Nested
    class Enchanting {
        @ParameterizedTest(name = "level {0}")
        @ValueSource(ints = {LEVEL - 1, LEVEL, LEVEL + 1, LEVEL + 3})
        void onPacket_shouldReportTheLevel_whenTheEnchantSucceeded(int level) {
            enchanting();

            assertDone(onPacket(success(level)), new EnchantItemOutcome(null, level, List.of()));
        }

        @Test
        void onPacket_shouldReportTheCrystals_whenTheItemIsDestroyed() {
            enchanting();

            assertDone(
                    onPacket(new SEnchantResult(1, 1461, 306, 57, 1000, 0)),
                    new EnchantItemOutcome(EnchantFailureOutcome.DESTROY, null, List.of(new ReceivedItem(1461, 306))));
        }

        @ParameterizedTest(name = "result {0}")
        @ValueSource(ints = {1, 4})
        void onPacket_shouldReportNothingReceived_whenTheDestroyedItemGivesNoCrystals(int result) {
            enchanting();

            assertDone(
                    onPacket(new SEnchantResult(result, 0, 0, 0, 0, 0)),
                    new EnchantItemOutcome(EnchantFailureOutcome.DESTROY, null, List.of()));
        }

        @ParameterizedTest(name = "level {0}: {1}")
        @CsvSource({"3, DECREASE", "0, DECREASE", "4, RETAIN"})
        void onPacket_shouldTellTheFailureByTheLevel_whenTheItemIsKept(int level, EnchantFailureOutcome expected) {
            enchanting();

            assertDone(onPacket(kept(level)), new EnchantItemOutcome(expected, level, List.of()));
        }

        @ParameterizedTest(name = "level {0}")
        @ValueSource(ints = {0, 3, LEVEL})
        void onPacket_shouldReportAReset_whenItsMessageCameBeforeTheResult(int level) {
            enchanting();
            assertWaits(onPacket(new SSystemMsg(1517)));

            assertDone(onPacket(kept(level)), new EnchantItemOutcome(EnchantFailureOutcome.RESET, level, List.of()));
        }

        @Test
        void onPacket_shouldRefuse_whenAStoreIsOpen() {
            enchanting();

            assertRefused(onPacket(new SSystemMsg(1688)), STORE_OR_TRADE_OPEN);
        }

        @Test
        void onPacket_shouldWait_whenThePacketIsNotItsOwn() {
            enchanting();

            assertForeignPacketsWait();
            assertWaits(onPacket(new SExPutEnchantTargetItemResult(0)));
            assertWaits(onPacket(new SSystemMsg(1065)));
            assertDone(onPacket(success(LEVEL + 1)), new EnchantItemOutcome(null, LEVEL + 1, List.of()));
        }

        @ParameterizedTest
        @CsvSource({"355, SCROLL_NOT_APPLICABLE", "351, MATERIAL_NOT_FOUND"})
        void onPacket_shouldBeUnansweredWithTheLikelyReason_whenTheResultIsAmbiguous(
                int message, EnchantItemRefusalReason expected) {
            enchanting();
            assertWaits(onPacket(new SSystemMsg(message)));

            assertThat(onPacket(ambiguous())).isEqualTo(new Step.Unanswered<>(expected));
        }

        @Test
        void onPacket_shouldBeUnansweredWithoutAHint_whenNoMessageExplainsTheAmbiguousResult() {
            enchanting();

            assertThat(onPacket(ambiguous())).isEqualTo(new Step.Unanswered<>(null));
        }

        @ParameterizedTest
        @CsvSource({"355, SCROLL_NOT_APPLICABLE", "351, MATERIAL_NOT_FOUND"})
        void noMoreReplies_shouldBeUnansweredWithTheLikelyReason(int message, EnchantItemRefusalReason expected) {
            enchanting();
            onPacket(new SSystemMsg(message));

            assertThat(scenario.noMoreReplies()).isEqualTo(new Step.Unanswered<>(expected));
        }

        @Test
        void noMoreReplies_shouldBeUnansweredWithoutAHint_whenNoMessageOfTheRequestCame() {
            puttingTheItem(scenario);
            onPacket(new SSystemMsg(355));
            onPacket(new SExPutEnchantTargetItemResult(ITEM));
            onPacket(new SActionFail(0));

            assertThat(scenario.noMoreReplies()).isEqualTo(new Step.Unanswered<>(null));
        }

        @ParameterizedTest(name = "result {0}, level {1}, reset message: {2}")
        @CsvSource({"3, 4, false", "5, 4, false", "6, 5, false", "6, 5, true", "1, 0, true", "4, 0, true"})
        void onPacket_shouldThrow_whenTheResultIsUnknownOrContradictory(int result, int level, boolean reset) {
            enchanting();
            if (reset) {
                onPacket(new SSystemMsg(1517));
            }

            assertThatThrownBy(() -> onPacket(new SEnchantResult(result, 0, 0, 0, 0, level)))
                    .isInstanceOf(PacketDecodeException.class);
        }

        @Test
        void onPacket_shouldThrow_whenTheResultIsCutShort() {
            enchanting();
            final byte[] whole = bytes(success(LEVEL + 1));
            final byte[] cut = Arrays.copyOf(whole, whole.length - 3);

            assertThatThrownBy(() -> scenario.onPacket(cut)).isInstanceOf(PacketDecodeException.class);
        }
    }

    private void enchanting() {
        puttingTheItem(scenario);
        onPacket(new SExPutEnchantTargetItemResult(ITEM));
    }

    private void puttingTheSupportItem() {
        puttingTheItem(withSupportItem);
        withSupportItem.onPacket(bytes(new SExPutEnchantTargetItemResult(ITEM)));
    }

    private static void puttingTheItem(EnchantItemScenario scenario) {
        scenario.start();
        scenario.onPacket(bytes(new SChooseInventoryItem(SCROLL_TEMPLATE)));
    }

    private Step<EnchantItemOutcome, EnchantItemRefusalReason> onPacket(GameServerPacket packet) {
        return scenario.onPacket(bytes(packet));
    }

    private void assertForeignPacketsWait() {
        assertWaits(onPacket(new SNetPing(7)));
        assertWaits(onPacket(new SActionFail(0)));
        assertWaits(scenario.onPacket(new byte[] {(byte) 0xFE, 0x57, 0x02, 1, 2, 3}));
    }

    private static EnchantItemCommand.Builder command() {
        return EnchantItemCommand.builder()
                .characterId(1)
                .itemId(ITEM)
                .itemTemplateId(6608)
                .expectedEnchantLevel(LEVEL)
                .scrollItemId(SCROLL)
                .scrollItemTemplateId(SCROLL_TEMPLATE)
                .ownerVerified(true)
                .deadline(Instant.EPOCH)
                .idempotencyKey(new UUID(0, 1))
                .initiator(CommandInitiator.builder()
                        .source(CommandInitiator.USER_SOURCE)
                        .userId(new UUID(0, 2))
                        .build());
    }

    private static SEnchantResult success(int level) {
        return new SEnchantResult(0, 0, 0, 0, 0, level);
    }

    private static SEnchantResult ambiguous() {
        return new SEnchantResult(2, 0, 0, 0, 0, 0);
    }

    private static SEnchantResult kept(int level) {
        return new SEnchantResult(6, 0, 0, 0, 0, level);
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

    private static void assertRefused(Step<?, ?> step, EnchantItemRefusalReason reason) {
        assertThat(step).isEqualTo(new Step.Refused<>(reason));
    }

    private static void assertDone(Step<?, ?> step, EnchantItemOutcome expected) {
        assertThat(step).isEqualTo(new Step.Done<>(expected));
    }
}
