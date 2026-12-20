/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import static app.l2nx.protocol.game.p557.mapper.MailFixtures.assertSends;
import static app.l2nx.protocol.game.p557.mapper.MailFixtures.assertWaits;
import static app.l2nx.protocol.game.p557.mapper.MailFixtures.message;
import static app.l2nx.protocol.game.p557.mapper.PacketFixtures.bytes;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.commands.mail.SendPlayerMailCommand;
import app.l2nx.gs.adapter.api.kafka.commands.mail.model.MailRefusalReason;
import app.l2nx.gs.adapter.api.kafka.commands.mail.model.PlayerMailItem;
import app.l2nx.protocol.codec.PacketDecodeException;
import app.l2nx.protocol.game.p557.clientpackets.CExRequestSentPostList;
import app.l2nx.protocol.game.p557.clientpackets.CExSendPost;
import app.l2nx.protocol.game.p557.serverpackets.SActionFail;
import app.l2nx.protocol.game.p557.serverpackets.SExReplyWritePost;
import app.l2nx.protocol.game.p557.serverpackets.SExShowSentPostList;
import app.l2nx.protocol.game.scenario.Step;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class SendPlayerMailScenarioTest {
    private static final int ITEM = 0x10014a2c;
    private static final int ADENA_STACK = 0x10000005;
    private static final int EXPIRES_AT = 1_800_043_200;
    private static final int MAILBOX_LIMIT = 240;

    private static final SExShowSentPostList.Mail OLD = mail(1, "Alice", EXPIRES_AT - 60);
    private static final SExShowSentPostList.Mail NEW = mail(2, "Alice", EXPIRES_AT);

    private final SendPlayerMailScenario scenario =
            new SendPlayerMailScenario(command().adena(5_000L).codAdena(1_000L).build(), (long) ADENA_STACK);

    @Test
    void constructor_shouldFail_whenTheAdenaHasNoStack() {
        final SendPlayerMailCommand command = command().adena(1L).build();

        assertThatIllegalArgumentException().isThrownBy(() -> new SendPlayerMailScenario(command, null));
    }

    @Test
    void start_shouldRequestTheSentList() {
        assertSends(scenario.start(), CExRequestSentPostList.INSTANCE);
    }

    @Nested
    class FirstList {
        @Test
        void onPacket_shouldSendTheMailWithTheAdenaAsAnItemLine() {
            scenario.start();

            assertSends(
                    scenario.onPacket(list(OLD)),
                    CExSendPost.builder()
                            .receiverName("alice")
                            .cashOnDelivery(true)
                            .subject("Deal")
                            .body("Take it")
                            .attachments(List.of(
                                    new CExSendPost.Attachment(ITEM, 3),
                                    new CExSendPost.Attachment(ADENA_STACK, 5_000)))
                            .codAdena(1_000)
                            .build());
        }

        @Test
        void onPacket_shouldSendATextOnlyMail() {
            final SendPlayerMailScenario textOnly =
                    new SendPlayerMailScenario(command().items(List.of()).build(), null);
            textOnly.start();

            assertSends(
                    textOnly.onPacket(list()),
                    CExSendPost.builder()
                            .receiverName("alice")
                            .subject("Deal")
                            .body("Take it")
                            .attachments(List.of())
                            .build());
        }

        @Test
        void noMoreReplies_shouldEndUnanswered_whenTheListDoesNotCome() {
            scenario.start();
            assertWaits(scenario.onPacket(message(2975)));

            assertThat(scenario.noMoreReplies()).isEqualTo(new Step.Unanswered<>(null));
        }

        @ParameterizedTest(name = "{0} bytes of 240 mails")
        @ValueSource(ints = {3, 7, 11, 5_000, 60_000})
        void onPacket_shouldEndUnanswered_whenTheListIsCutShort(int length) {
            scenario.start();

            assertThat(scenario.onPacket(Arrays.copyOf(list(fullMailbox()), length)))
                    .isEqualTo(new Step.Unanswered<>(null));
        }
    }

    @Nested
    class Sent {
        @Test
        void onPacket_shouldRequestTheListAgain() {
            startSending(OLD);

            assertSends(scenario.onPacket(notice(true)), CExRequestSentPostList.INSTANCE);
        }

        @Test
        void onPacket_shouldReportTheNewMailOfTheReceiver() {
            startLocating(OLD);
            assertWaits(scenario.onPacket(message(3009)));
            assertWaits(scenario.onPacket(bytes(new SActionFail(0))));

            assertDone(scenario.onPacket(list(NEW, mail(3, "Bob", EXPIRES_AT), OLD)));
        }

        @Test
        void onPacket_shouldReportTheNewMail_whenItTookTheIdOfAnOldOne() {
            startLocating(mail(2, "Alice", EXPIRES_AT - 60));

            assertDone(scenario.onPacket(list(NEW)));
        }

        @Test
        void onPacket_shouldReportTheNewMail_whenTheMailboxIsFull() {
            startLocating(fullMailbox());
            final SExShowSentPostList.Mail[] after = fullMailbox();
            after[0] = NEW;

            assertDone(scenario.onPacket(list(after)));
        }

        @Test
        void onPacket_shouldFail_whenNoNewMailMatches() {
            startLocating(OLD);

            assertThatThrownBy(() -> scenario.onPacket(list(OLD, mail(3, "Bob", EXPIRES_AT))))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        void onPacket_shouldFail_whenTwoNewMailsMatch() {
            startLocating(OLD);

            assertThatThrownBy(() -> scenario.onPacket(list(NEW, mail(3, "Alice", EXPIRES_AT), OLD)))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        void onPacket_shouldFail_whenTheSecondListIsCutShort() {
            startLocating(OLD);

            assertThatThrownBy(() -> scenario.onPacket(Arrays.copyOf(list(NEW, OLD), 40)))
                    .isInstanceOf(PacketDecodeException.class);
        }

        @Test
        void noMoreReplies_shouldFail_whenTheSecondListDoesNotCome() {
            startLocating(OLD);

            assertThatThrownBy(scenario::noMoreReplies).isInstanceOf(IllegalStateException.class);
        }

        @Test
        void onPacket_shouldFail_whenABadItemWasToldBeforeTheSuccess() {
            startSending(OLD);
            assertWaits(scenario.onPacket(message(2974)));

            assertThatThrownBy(() -> scenario.onPacket(notice(true))).isInstanceOf(IllegalStateException.class);
        }
    }

    @Nested
    class NotSent {
        @ParameterizedTest(name = "message {0}: {1}")
        @CsvSource({
            "1228, RECEIVER_BLOCKED_SENDER",
            "1370, RECEIVER_GM_ONLY",
            "2966, COD_REQUIRES_ITEMS",
            "2969, MAIL_SEND_TOO_SOON",
            "2971, TRADE_OPEN",
            "2972, STORE_OPEN",
            "2973, CHARACTER_BUSY",
            "2975, NOT_ENOUGH_ADENA",
            "3002, RECEIVER_NOT_FOUND",
            "3016, TOO_MANY_ATTACHMENTS",
            "3019, SELF_SEND",
            "3074, TEXT_TOO_LONG",
            "3075, TEXT_TOO_LONG"
        })
        void noMoreReplies_shouldRefuse_whenAMessageToldWhy(int message, MailRefusalReason expected) {
            startSending(OLD);
            assertWaits(scenario.onPacket(message(message)));
            assertWaits(scenario.onPacket(message(2001)));

            assertThat(scenario.noMoreReplies()).isEqualTo(new Step.Refused<>(expected));
        }

        @ParameterizedTest(name = "message {0}: {1}")
        @CsvSource({"2968, MAILBOX_FULL", "2970, NOT_IN_PEACE_ZONE", "2974, ITEM_NOT_MAILABLE"})
        void noMoreReplies_shouldHint_whenTheMessageHasSeveralMeanings(int message, MailRefusalReason hint) {
            startSending(OLD);
            assertWaits(scenario.onPacket(message(message)));

            assertThat(scenario.noMoreReplies()).isEqualTo(new Step.Unanswered<>(hint));
        }

        @Test
        void noMoreReplies_shouldEndUnanswered_whenNothingCame() {
            startSending(OLD);

            assertThat(scenario.noMoreReplies()).isEqualTo(new Step.Unanswered<>(null));
        }

        @Test
        void onPacket_shouldRefuse_whenTheReplyIsUnsuccessfulAndAMessageToldWhy() {
            startSending(OLD);
            scenario.onPacket(message(2975));

            assertThat(scenario.onPacket(notice(false)))
                    .isEqualTo(new Step.Refused<>(MailRefusalReason.NOT_ENOUGH_ADENA));
        }

        @Test
        void onPacket_shouldEndUnanswered_whenTheReplyIsUnsuccessfulAndNothingToldWhy() {
            startSending(OLD);

            assertThat(scenario.onPacket(notice(false))).isEqualTo(new Step.Unanswered<>(null));
        }

        @Test
        void onPacket_shouldRefuse_whenTheCharacterCannotAct() {
            startSending(OLD);

            assertThat(scenario.onPacket(bytes(new SActionFail(0))))
                    .isEqualTo(new Step.Refused<>(MailRefusalReason.ACTIONS_DISABLED));
        }
    }

    private void startSending(SExShowSentPostList.Mail... before) {
        scenario.start();
        scenario.onPacket(list(before));
    }

    private void startLocating(SExShowSentPostList.Mail... before) {
        startSending(before);
        scenario.onPacket(notice(true));
    }

    private static void assertDone(Step<MailRef, MailRefusalReason> step) {
        assertThat(step).isEqualTo(new Step.Done<>(new MailRef(2, Instant.ofEpochSecond(EXPIRES_AT))));
    }

    private static SExShowSentPostList.Mail[] fullMailbox() {
        final SExShowSentPostList.Mail[] mails = new SExShowSentPostList.Mail[MAILBOX_LIMIT];
        Arrays.setAll(
                mails,
                i -> mail(1_000 + i, "Alice", EXPIRES_AT - i).toBuilder()
                        .subject("x".repeat(128))
                        .build());
        return mails;
    }

    private static SExShowSentPostList.Mail mail(int id, String receiverName, int expiresAt) {
        return SExShowSentPostList.Mail.builder()
                .mailId(id)
                .subject("Deal")
                .receiverName(receiverName)
                .expiresAt(expiresAt)
                .build();
    }

    private static byte[] list(SExShowSentPostList.Mail... mails) {
        return bytes(new SExShowSentPostList(1_800_000_000, List.of(mails)));
    }

    private static byte[] notice(boolean sent) {
        return bytes(new SExReplyWritePost(sent));
    }

    private static SendPlayerMailCommand.Builder command() {
        return SendPlayerMailCommand.builder()
                .characterId(7)
                .receiverName("alice")
                .title("Deal")
                .body("Take it")
                .items(List.of(new PlayerMailItem(ITEM, 80, 3)))
                .deadline(Instant.EPOCH)
                .idempotencyKey(new UUID(0, 1))
                .initiator(PacketFixtures.INITIATOR);
    }
}
