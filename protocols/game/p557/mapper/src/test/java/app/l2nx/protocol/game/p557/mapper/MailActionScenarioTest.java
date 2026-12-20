/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import static app.l2nx.protocol.game.p557.mapper.MailFixtures.assertSends;
import static app.l2nx.protocol.game.p557.mapper.MailFixtures.assertWaits;
import static app.l2nx.protocol.game.p557.mapper.MailFixtures.message;
import static app.l2nx.protocol.game.p557.mapper.PacketFixtures.INITIATOR;
import static app.l2nx.protocol.game.p557.mapper.PacketFixtures.bytes;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.commands.mail.AcceptMailCommand;
import app.l2nx.gs.adapter.api.kafka.commands.mail.CancelMailCommand;
import app.l2nx.gs.adapter.api.kafka.commands.mail.DeleteMailCommand;
import app.l2nx.gs.adapter.api.kafka.commands.mail.ReadMailCommand;
import app.l2nx.gs.adapter.api.kafka.commands.mail.ReturnMailCommand;
import app.l2nx.gs.adapter.api.kafka.commands.mail.model.MailRefusalReason;
import app.l2nx.gs.adapter.api.kafka.events.mail.model.MailDeletionSide;
import app.l2nx.protocol.codec.PacketDecodeException;
import app.l2nx.protocol.game.p557.clientpackets.CExCancelSendPost;
import app.l2nx.protocol.game.p557.clientpackets.CExDeleteReceivedPost;
import app.l2nx.protocol.game.p557.clientpackets.CExDeleteSentPost;
import app.l2nx.protocol.game.p557.clientpackets.CExReceivePost;
import app.l2nx.protocol.game.p557.clientpackets.CExRejectPost;
import app.l2nx.protocol.game.p557.clientpackets.CExRequestReceivedPost;
import app.l2nx.protocol.game.p557.clientpackets.GameClientPacket;
import app.l2nx.protocol.game.p557.serverpackets.PostState;
import app.l2nx.protocol.game.p557.serverpackets.SActionFail;
import app.l2nx.protocol.game.p557.serverpackets.SExChangePostState;
import app.l2nx.protocol.game.p557.serverpackets.SExReplyReceivedPost;
import app.l2nx.protocol.game.scenario.Scenario;
import app.l2nx.protocol.game.scenario.Step;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class MailActionScenarioTest {
    private static final int MAIL = 0x10014a2c;
    private static final int OTHER_MAIL = 7;
    private static final int MSG_ITEM_RECEIVED = 3012;
    private static final MailRef REF = new MailRef(MAIL, Instant.ofEpochSecond(1_800_043_200));
    private static final UUID KEY = new UUID(0, 1);

    private enum Action {
        ACCEPT(
                () -> new AcceptMailScenario(AcceptMailCommand.builder()
                        .characterId(7)
                        .mail(REF)
                        .deadline(Instant.EPOCH)
                        .idempotencyKey(KEY)
                        .initiator(INITIATOR)
                        .build()),
                new CExReceivePost(MAIL),
                true,
                PostState.READ),
        RETURN(
                () -> new ReturnMailScenario(ReturnMailCommand.builder()
                        .characterId(7)
                        .mail(REF)
                        .deadline(Instant.EPOCH)
                        .idempotencyKey(KEY)
                        .initiator(INITIATOR)
                        .build()),
                new CExRejectPost(MAIL),
                true,
                PostState.ATTACHMENTS_TAKEN),
        CANCEL(
                () -> new CancelMailScenario(CancelMailCommand.builder()
                        .characterId(7)
                        .mail(REF)
                        .deadline(Instant.EPOCH)
                        .idempotencyKey(KEY)
                        .initiator(INITIATOR)
                        .build()),
                new CExCancelSendPost(MAIL),
                false,
                PostState.DELETED),
        DELETE_RECEIVED(
                () -> new DeleteMailScenario(new DeleteMailCommand(7, REF, MailDeletionSide.RECEIVER, INITIATOR)),
                new CExDeleteReceivedPost(List.of(MAIL)),
                true,
                PostState.DELETED),
        DELETE_SENT(
                () -> new DeleteMailScenario(new DeleteMailCommand(7, REF, MailDeletionSide.SENDER, INITIATOR)),
                new CExDeleteSentPost(List.of(MAIL)),
                false,
                PostState.DELETED),
        READ(
                () -> new ReadMailScenario(new ReadMailCommand(7, REF, INITIATOR)),
                new CExRequestReceivedPost(MAIL),
                true,
                PostState.READ);

        private final Supplier<Scenario<MailRef, MailRefusalReason>> scenario;
        private final GameClientPacket request;
        private final boolean receivedBox;
        private final PostState doneState;

        Action(
                Supplier<Scenario<MailRef, MailRefusalReason>> scenario,
                GameClientPacket request,
                boolean receivedBox,
                PostState doneState) {
            this.scenario = scenario;
            this.request = request;
            this.receivedBox = receivedBox;
            this.doneState = doneState;
        }

        private Scenario<MailRef, MailRefusalReason> started() {
            final Scenario<MailRef, MailRefusalReason> started = scenario.get();
            started.start();
            return started;
        }

        /** Only the state change is missing: an accept also needs a message. */
        private Scenario<MailRef, MailRefusalReason> startedUpToTheStateChange() {
            final Scenario<MailRef, MailRefusalReason> started = started();
            if (this == ACCEPT) {
                assertWaits(started.onPacket(message(MSG_ITEM_RECEIVED)));
            }
            return started;
        }
    }

    @ParameterizedTest
    @EnumSource
    void start_shouldSendOneRequest(Action action) {
        assertSends(action.scenario.get().start(), action.request);
    }

    @ParameterizedTest
    @EnumSource
    void onPacket_shouldEndAsDone_whenTheStateOfTheMailChanged(Action action) {
        final Scenario<MailRef, MailRefusalReason> scenario = action.startedUpToTheStateChange();
        assertWaits(scenario.onPacket(message(3073)));

        assertThat(scenario.onPacket(
                        change(action.receivedBox, to(OTHER_MAIL, action.doneState), to(MAIL, action.doneState))))
                .isEqualTo(new Step.Done<>(REF));
    }

    @Test
    void onPacket_shouldEndAsDone_whenTheAcceptIsToldAsTakenAttachments() {
        assertThat(Action.ACCEPT.started().onPacket(change(true, to(MAIL, PostState.ATTACHMENTS_TAKEN))))
                .isEqualTo(new Step.Done<>(REF));
    }

    @Test
    void onPacket_shouldEndAsDone_whenTheReceivedMessageFollowsTheReadState() {
        final Scenario<MailRef, MailRefusalReason> scenario = Action.ACCEPT.started();
        assertWaits(scenario.onPacket(change(true, to(MAIL, PostState.READ))));

        assertThat(scenario.onPacket(message(MSG_ITEM_RECEIVED))).isEqualTo(new Step.Done<>(REF));
    }

    @Test
    void noMoreReplies_shouldEndUnanswered_whenTheMailToAcceptWasOnlyRead() {
        final Scenario<MailRef, MailRefusalReason> scenario = Action.ACCEPT.started();
        assertWaits(scenario.onPacket(change(true, to(MAIL, PostState.READ))));

        assertThat(scenario.noMoreReplies()).isEqualTo(new Step.Unanswered<>(null));
    }

    @ParameterizedTest
    @EnumSource
    void onPacket_shouldWait_whenAnotherMailChanged(Action action) {
        final Scenario<MailRef, MailRefusalReason> scenario = action.startedUpToTheStateChange();

        assertWaits(scenario.onPacket(change(action.receivedBox, to(OTHER_MAIL, action.doneState))));
        assertWaits(scenario.onPacket(change(!action.receivedBox, to(MAIL, action.doneState))));
        assertThat(scenario.noMoreReplies()).isEqualTo(new Step.Unanswered<>(null));
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource({"ACCEPT, DELETED", "RETURN, DELETED", "RETURN, READ", "CANCEL, READ", "DELETE_RECEIVED, READ"})
    void onPacket_shouldWait_whenTheMailChangedToAnotherState(Action action, PostState state) {
        assertWaits(action.startedUpToTheStateChange().onPacket(change(action.receivedBox, to(MAIL, state))));
    }

    @Test
    void onPacket_shouldWait_whenOnlyTheMailItselfCame() {
        assertWaits(Action.READ.started().onPacket(receivedPost(MAIL)));
    }

    @ParameterizedTest
    @EnumSource
    void onPacket_shouldRefuse_whenTheCharacterCannotAct(Action action) {
        assertThat(action.started().onPacket(bytes(new SActionFail(0))))
                .isEqualTo(new Step.Refused<>(MailRefusalReason.ACTIONS_DISABLED));
    }

    @ParameterizedTest
    @EnumSource
    void noMoreReplies_shouldEndUnanswered_whenNothingCame(Action action) {
        assertThat(action.started().noMoreReplies()).isEqualTo(new Step.Unanswered<>(null));
    }

    @ParameterizedTest
    @EnumSource
    void onPacket_shouldFail_whenTheStateChangeIsCutShort(Action action) {
        final Scenario<MailRef, MailRefusalReason> scenario = action.startedUpToTheStateChange();
        final byte[] packet = change(action.receivedBox, to(MAIL, action.doneState));

        assertThatThrownBy(() -> scenario.onPacket(Arrays.copyOf(packet, packet.length - 1)))
                .isInstanceOf(PacketDecodeException.class);
    }

    @ParameterizedTest(name = "{0}, message {1}: {2}")
    @CsvSource({
        "ACCEPT, 2977, TRADE_OPEN",
        "ACCEPT, 2978, STORE_OPEN",
        "ACCEPT, 2979, CHARACTER_BUSY",
        "ACCEPT, 2980, NOT_ENOUGH_ADENA",
        "RETURN, 2977, TRADE_OPEN",
        "RETURN, 3066, NOT_IN_PEACE_ZONE",
        "CANCEL, 2982, NOT_IN_PEACE_ZONE",
        "CANCEL, 2983, TRADE_OPEN",
        "CANCEL, 2984, STORE_OPEN",
        "CANCEL, 2985, CHARACTER_BUSY",
        "CANCEL, 3030, MAIL_ALREADY_ACCEPTED",
        "DELETE_RECEIVED, 3066, NOT_IN_PEACE_ZONE",
        "DELETE_SENT, 3066, NOT_IN_PEACE_ZONE"
    })
    void noMoreReplies_shouldRefuse_whenAMessageToldWhy(Action action, int message, MailRefusalReason expected) {
        final Scenario<MailRef, MailRefusalReason> scenario = action.started();
        assertWaits(scenario.onPacket(message(message)));
        assertWaits(scenario.onPacket(message(2001)));

        assertThat(scenario.noMoreReplies()).isEqualTo(new Step.Refused<>(expected));
    }

    @ParameterizedTest(name = "{0}, message {1}: {2}")
    @CsvSource({"ACCEPT, 2976, NOT_IN_PEACE_ZONE", "ACCEPT, 2981, INVENTORY_FULL", "CANCEL, 2988, INVENTORY_FULL"})
    void noMoreReplies_shouldHint_whenTheMessageHasSeveralMeanings(Action action, int message, MailRefusalReason hint) {
        final Scenario<MailRef, MailRefusalReason> scenario = action.started();
        assertWaits(scenario.onPacket(message(message)));

        assertThat(scenario.noMoreReplies()).isEqualTo(new Step.Unanswered<>(hint));
    }

    private static SExChangePostState.Change to(int mailId, PostState state) {
        return new SExChangePostState.Change(mailId, state);
    }

    private static byte[] change(boolean receivedBox, SExChangePostState.Change... changes) {
        return bytes(new SExChangePostState(receivedBox, List.of(changes)));
    }

    private static byte[] receivedPost(int mailId) {
        return bytes(SExReplyReceivedPost.builder()
                .mailId(mailId)
                .senderName("Alice")
                .attachments(List.of())
                .build());
    }
}
