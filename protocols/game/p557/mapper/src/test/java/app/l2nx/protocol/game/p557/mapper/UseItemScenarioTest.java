/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import static app.l2nx.protocol.game.p557.mapper.ItemUseFixtures.ITEM;
import static app.l2nx.protocol.game.p557.mapper.ItemUseFixtures.ITEM_TEMPLATE;
import static app.l2nx.protocol.game.p557.mapper.ItemUseFixtures.OTHER_ITEM;
import static app.l2nx.protocol.game.p557.mapper.ItemUseFixtures.OTHER_ITEM_TEMPLATE;
import static app.l2nx.protocol.game.p557.mapper.ItemUseFixtures.assertUses;
import static app.l2nx.protocol.game.p557.mapper.ItemUseFixtures.assertWaits;
import static app.l2nx.protocol.game.p557.mapper.ItemUseFixtures.counted;
import static app.l2nx.protocol.game.p557.mapper.ItemUseFixtures.message;
import static app.l2nx.protocol.game.p557.mapper.ItemUseFixtures.update;
import static app.l2nx.protocol.game.p557.mapper.PacketFixtures.INITIATOR;
import static app.l2nx.protocol.game.p557.mapper.PacketFixtures.bytes;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.l2nx.gs.adapter.api.kafka.commands.item.use.ItemUseRefusalReason;
import app.l2nx.gs.adapter.api.kafka.commands.item.use.UseItemCommand;
import app.l2nx.protocol.codec.PacketDecodeException;
import app.l2nx.protocol.game.p557.serverpackets.SActionFail;
import app.l2nx.protocol.game.p557.serverpackets.SInventoryUpdate.ChangeType;
import app.l2nx.protocol.game.p557.serverpackets.SNetPing;
import app.l2nx.protocol.game.p557.serverpackets.SystemMessageParam.IntNumber;
import app.l2nx.protocol.game.p557.serverpackets.SystemMessageParam.ItemName;
import app.l2nx.protocol.game.p557.serverpackets.SystemMessageParam.SkillName;
import app.l2nx.protocol.game.scenario.Step;
import app.l2nx.protocol.game.scenario.UseItemOutcome;
import java.time.Instant;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class UseItemScenarioTest {
    private static final long COUNT = 42;
    private static final int SKILL = 2037;
    private static final int OTHER_SKILL = 2032;

    private final UseItemScenario scenario = new UseItemScenario(command(), COUNT, Set.of(SKILL));
    private Step<UseItemOutcome, ItemUseRefusalReason> first;

    @BeforeEach
    void start() {
        first = scenario.start();
    }

    @Test
    void start_shouldUseTheItem() {
        assertUses(first, ITEM);
    }

    @Test
    void onPacket_shouldReportTheRest_whenOnePieceIsSpent() {
        assertDone(scenario.onPacket(update(counted(ChangeType.MODIFIED, ITEM, COUNT - 1))), COUNT - 1);
    }

    @Test
    void onPacket_shouldReportNothingLeft_whenTheItemIsRemoved() {
        assertDone(scenario.onPacket(update(counted(ChangeType.REMOVED, ITEM, COUNT))), 0);
    }

    @Test
    void onPacket_shouldFindTheItem_whenTheUpdateListsOthersToo() {
        assertDone(
                scenario.onPacket(update(
                        counted(ChangeType.REMOVED, OTHER_ITEM, 1), counted(ChangeType.MODIFIED, ITEM, COUNT - 1))),
                COUNT - 1);
    }

    @ParameterizedTest(name = "count {0}")
    @ValueSource(longs = {COUNT, COUNT + 1})
    void onPacket_shouldWait_whenTheCountIsNotLower(long count) {
        assertWaits(scenario.onPacket(update(counted(ChangeType.MODIFIED, ITEM, count))));

        assertDone(scenario.onPacket(update(counted(ChangeType.MODIFIED, ITEM, COUNT - 1))), COUNT - 1);
    }

    @Test
    void onPacket_shouldWait_whenTheUpdateIsAboutAnotherItem() {
        assertWaits(scenario.onPacket(update(counted(ChangeType.MODIFIED, OTHER_ITEM, 1))));
        assertWaits(scenario.onPacket(update(counted(ChangeType.REMOVED, OTHER_ITEM, 1))));

        assertUnanswered(scenario.noMoreReplies(), null);
    }

    @ParameterizedTest(name = "message {0}")
    @ValueSource(ints = {2303, 2304, 2305})
    void onPacket_shouldRefuse_whenTheReuseOfTheItemIsNotOver(int message) {
        assertThat(scenario.onPacket(message(message, new ItemName(ITEM_TEMPLATE), new IntNumber(5))))
                .isEqualTo(new Step.Refused<>(ItemUseRefusalReason.REUSE_DELAY));
    }

    @ParameterizedTest(name = "message {0}")
    @ValueSource(ints = {2303, 2304, 2305})
    void onPacket_shouldWait_whenTheReuseIsOfAnotherItem(int message) {
        // The remaining time equals the template's id: only an item parameter names an item.
        assertWaits(
                scenario.onPacket(message(message, new ItemName(OTHER_ITEM_TEMPLATE), new IntNumber(ITEM_TEMPLATE))));

        assertUnanswered(scenario.noMoreReplies(), null);
    }

    @ParameterizedTest(name = "message {0}")
    @ValueSource(ints = {2303, 2304, 2305})
    void onPacket_shouldRefuse_whenTheReuseOfASkillOfTheItemIsNotOver(int message) {
        assertThat(scenario.onPacket(message(message, new SkillName(SKILL, 3, 0), new IntNumber(5))))
                .isEqualTo(new Step.Refused<>(ItemUseRefusalReason.REUSE_DELAY));
    }

    @Test
    void onPacket_shouldWait_whenTheReuseIsOfAnotherSkill() {
        assertWaits(scenario.onPacket(message(2303, new SkillName(OTHER_SKILL, 1, 0), new IntNumber(SKILL))));

        assertUnanswered(scenario.noMoreReplies(), null);
    }

    @Test
    void onPacket_shouldWait_whenTheParametersOfTheReuseMessageAreUnreadable() {
        final byte[] whole = message(2303, new ItemName(ITEM_TEMPLATE));

        assertWaits(scenario.onPacket(Arrays.copyOf(whole, whole.length - 1)));
    }

    @Test
    void onPacket_shouldWait_whenAnotherMessageNamesTheItem() {
        assertWaits(scenario.onPacket(message(29, new ItemName(ITEM_TEMPLATE), new IntNumber(1))));
    }

    @ParameterizedTest(name = "message {0}: {1}")
    @CsvSource({"1471, CHARACTER_BUSY", "113, CONDITIONS_NOT_MET"})
    void noMoreReplies_shouldHintTheLikelyReason(int message, ItemUseRefusalReason expected) {
        assertWaits(scenario.onPacket(message(message)));

        assertUnanswered(scenario.noMoreReplies(), expected);
    }

    @Test
    void onPacket_shouldReportTheSpend_whenAMessageCameBeforeIt() {
        scenario.onPacket(message(113));

        assertDone(scenario.onPacket(update(counted(ChangeType.MODIFIED, ITEM, COUNT - 1))), COUNT - 1);
    }

    @Test
    void onPacket_shouldWait_whenThePacketIsNotItsOwn() {
        assertWaits(scenario.onPacket(bytes(new SNetPing(7))));
        assertWaits(scenario.onPacket(bytes(new SActionFail(0))));
        assertWaits(scenario.onPacket(new byte[] {(byte) 0xFE, 0x57, 0x02, 1, 2, 3}));

        assertUnanswered(scenario.noMoreReplies(), null);
    }

    @Test
    void onPacket_shouldThrow_whenTheUpdateIsCutShort() {
        final byte[] whole = update(counted(ChangeType.MODIFIED, ITEM, COUNT - 1));
        final byte[] cut = Arrays.copyOf(whole, whole.length - 3);

        assertThatThrownBy(() -> scenario.onPacket(cut)).isInstanceOf(PacketDecodeException.class);
    }

    private static UseItemCommand command() {
        return UseItemCommand.builder()
                .characterId(1)
                .itemId(ITEM)
                .itemTemplateId(ITEM_TEMPLATE)
                .ownerVerified(false)
                .deadline(Instant.EPOCH)
                .idempotencyKey(new UUID(0, 1))
                .initiator(INITIATOR)
                .build();
    }

    private static void assertDone(Step<?, ?> step, long remainingCount) {
        assertThat(step).isEqualTo(new Step.Done<>(new UseItemOutcome(remainingCount)));
    }

    private static void assertUnanswered(Step<?, ?> step, ItemUseRefusalReason hint) {
        assertThat(step).isEqualTo(new Step.Unanswered<>(hint));
    }
}
