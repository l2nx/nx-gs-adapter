/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import static app.l2nx.protocol.game.p557.mapper.ItemUseFixtures.ITEM;
import static app.l2nx.protocol.game.p557.mapper.ItemUseFixtures.ITEM_TEMPLATE;
import static app.l2nx.protocol.game.p557.mapper.ItemUseFixtures.OTHER_ITEM;
import static app.l2nx.protocol.game.p557.mapper.ItemUseFixtures.assertUses;
import static app.l2nx.protocol.game.p557.mapper.ItemUseFixtures.assertWaits;
import static app.l2nx.protocol.game.p557.mapper.ItemUseFixtures.counted;
import static app.l2nx.protocol.game.p557.mapper.ItemUseFixtures.message;
import static app.l2nx.protocol.game.p557.mapper.ItemUseFixtures.notWorn;
import static app.l2nx.protocol.game.p557.mapper.ItemUseFixtures.update;
import static app.l2nx.protocol.game.p557.mapper.ItemUseFixtures.worn;
import static app.l2nx.protocol.game.p557.mapper.PacketFixtures.INITIATOR;
import static app.l2nx.protocol.game.p557.mapper.PacketFixtures.bytes;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.l2nx.gs.adapter.api.kafka.commands.item.use.ItemUseRefusalReason;
import app.l2nx.gs.adapter.api.kafka.commands.item.use.SetItemEquippedCommand;
import app.l2nx.protocol.codec.PacketDecodeException;
import app.l2nx.protocol.game.p557.serverpackets.SActionFail;
import app.l2nx.protocol.game.p557.serverpackets.SInventoryUpdate.ChangeType;
import app.l2nx.protocol.game.p557.serverpackets.SNetPing;
import app.l2nx.protocol.game.scenario.SetItemEquippedOutcome;
import app.l2nx.protocol.game.scenario.Step;
import java.time.Instant;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SetItemEquippedScenarioTest {
    private static final int THIRD_ITEM = 0x10014a30;

    private final SetItemEquippedScenario putOn = started(true);
    private final SetItemEquippedScenario takeOff = started(false);

    @Test
    void start_shouldUseTheItem() {
        assertUses(new SetItemEquippedScenario(command(true)).start(), ITEM);
    }

    @Test
    void noMoreReplies_shouldReportBothItems_whenAWeaponReplacesAnother() {
        assertWaits(putOn.onPacket(update(notWorn(OTHER_ITEM), worn(ITEM))));

        assertDone(putOn.noMoreReplies(), OTHER_ITEM, ITEM);
    }

    @Test
    void noMoreReplies_shouldReportTheItem_whenItIsTakenOff() {
        assertWaits(takeOff.onPacket(update(notWorn(ITEM))));

        assertDone(takeOff.noMoreReplies(), ITEM);
    }

    @Test
    void noMoreReplies_shouldReportEveryChangedItemOnce_whenTheyComeInSeveralUpdates() {
        assertWaits(putOn.onPacket(update(notWorn(OTHER_ITEM))));
        assertWaits(putOn.onPacket(update(worn(ITEM))));
        assertWaits(putOn.onPacket(update(notWorn(THIRD_ITEM), notWorn(OTHER_ITEM))));

        assertDone(putOn.noMoreReplies(), OTHER_ITEM, ITEM, THIRD_ITEM);
    }

    @Test
    void noMoreReplies_shouldBeUnanswered_whenOnlyAnotherItemChanged() {
        assertWaits(putOn.onPacket(update(worn(OTHER_ITEM))));

        assertUnanswered(putOn.noMoreReplies(), null);
    }

    @Test
    void noMoreReplies_shouldBeUnanswered_whenTheItemIsNotInTheWantedState() {
        assertWaits(putOn.onPacket(update(notWorn(ITEM))));
        assertWaits(takeOff.onPacket(update(worn(ITEM))));

        assertUnanswered(putOn.noMoreReplies(), null);
        assertUnanswered(takeOff.noMoreReplies(), null);
    }

    @Test
    void noMoreReplies_shouldBeUnanswered_whenTheServerTakesTheWantedStateBack() {
        putOn.onPacket(update(worn(ITEM)));
        putOn.onPacket(update(notWorn(ITEM)));

        assertUnanswered(putOn.noMoreReplies(), null);
    }

    @Test
    void noMoreReplies_shouldBeUnanswered_whenTheItemIsGoneInsteadOfTakenOff() {
        takeOff.onPacket(update(counted(ChangeType.REMOVED, ITEM, 0)));

        assertUnanswered(takeOff.noMoreReplies(), null);
    }

    @ParameterizedTest(name = "message {0}: {1}")
    @CsvSource({
        "1065, CHARACTER_BUSY",
        "1471, CHARACTER_BUSY",
        "113, CONDITIONS_NOT_MET",
        "148, CONDITIONS_NOT_MET",
        "1507, CONDITIONS_NOT_MET",
        "1508, CONDITIONS_NOT_MET",
        "1509, CONDITIONS_NOT_MET",
        "1518, CONDITIONS_NOT_MET",
        "1685, CONDITIONS_NOT_MET",
        "1902, CONDITIONS_NOT_MET",
        "2453, CONDITIONS_NOT_MET",
        "4237, CONDITIONS_NOT_MET"
    })
    void noMoreReplies_shouldHintTheLikelyReason(int message, ItemUseRefusalReason expected) {
        assertWaits(putOn.onPacket(message(message)));

        assertUnanswered(putOn.noMoreReplies(), expected);
    }

    @Test
    void noMoreReplies_shouldHintTheLastListedMessage() {
        putOn.onPacket(message(1518));
        putOn.onPacket(message(1065));
        putOn.onPacket(message(110));

        assertUnanswered(putOn.noMoreReplies(), ItemUseRefusalReason.CHARACTER_BUSY);
    }

    @Test
    void noMoreReplies_shouldReportTheChange_whenAMessageCameToo() {
        putOn.onPacket(message(1518));
        putOn.onPacket(update(worn(ITEM)));

        assertDone(putOn.noMoreReplies(), ITEM);
    }

    @Test
    void onPacket_shouldWait_whenThePacketIsNotItsOwn() {
        assertWaits(putOn.onPacket(bytes(new SNetPing(7))));
        assertWaits(putOn.onPacket(bytes(new SActionFail(0))));
        assertWaits(putOn.onPacket(new byte[] {(byte) 0xFE, 0x57, 0x02, 1, 2, 3}));

        assertUnanswered(putOn.noMoreReplies(), null);
    }

    @Test
    void onPacket_shouldThrow_whenTheUpdateIsCutShort() {
        final byte[] whole = update(worn(ITEM));
        final byte[] cut = Arrays.copyOf(whole, whole.length - 3);

        assertThatThrownBy(() -> putOn.onPacket(cut)).isInstanceOf(PacketDecodeException.class);
    }

    private static SetItemEquippedScenario started(boolean equipped) {
        final SetItemEquippedScenario scenario = new SetItemEquippedScenario(command(equipped));
        scenario.start();
        return scenario;
    }

    private static SetItemEquippedCommand command(boolean equipped) {
        return SetItemEquippedCommand.builder()
                .characterId(1)
                .itemId(ITEM)
                .itemTemplateId(ITEM_TEMPLATE)
                .equipped(equipped)
                .ownerVerified(false)
                .deadline(Instant.EPOCH)
                .idempotencyKey(new UUID(0, 1))
                .initiator(INITIATOR)
                .build();
    }

    private static void assertDone(Step<?, ?> step, Integer... itemIds) {
        assertThat(step)
                .isEqualTo(new Step.Done<>(new SetItemEquippedOutcome(
                        Arrays.stream(itemIds).map(Integer::longValue).toList())));
    }

    private static void assertUnanswered(Step<?, ?> step, ItemUseRefusalReason hint) {
        assertThat(step).isEqualTo(new Step.Unanswered<>(hint));
    }
}
