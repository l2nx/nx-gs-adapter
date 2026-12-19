/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import static app.l2nx.protocol.codec.test.GoldenBytes.read;
import static app.l2nx.protocol.codec.test.GoldenBytes.written;
import static app.l2nx.protocol.codec.test.WireHex.d;
import static app.l2nx.protocol.codec.test.WireHex.q;
import static app.l2nx.protocol.codec.test.WireHex.s;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.l2nx.protocol.codec.PacketDecodeException;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The reference layouts; none is verified against a capture. */
class MailPacketsTest {
    private static final int MAIL = 0x10014a2c;
    private static final int EXPIRES_AT = 1_800_043_200;

    private static final Item ITEM = Item.builder()
            .objectId(0x10000005)
            .itemId(57)
            .slot(3)
            .count(1_000_000)
            .type2(4)
            .mana(-1)
            .timeSec(-9999)
            .available(true)
            .build();

    @Test
    void sExShowSentPostList_shouldMatchTheReferenceLayout() {
        final String frame = "fead00" + d(1_800_000_000) + d(2) + d(MAIL) + s("Deal") + s("Alice") + d(1)
                + d(EXPIRES_AT) + d(1) + d(0) + d(1) + d(0) + d(7) + s("") + s("Bob") + d(0) + d(EXPIRES_AT + 1) + d(0)
                + d(1) + d(0) + d(0);

        final SExShowSentPostList actual = read(frame.substring(6), SExShowSentPostList::read);

        assertThat(actual)
                .isEqualTo(new SExShowSentPostList(
                        1_800_000_000,
                        List.of(
                                SExShowSentPostList.Mail.builder()
                                        .mailId(MAIL)
                                        .subject("Deal")
                                        .receiverName("Alice")
                                        .codPending(true)
                                        .expiresAt(EXPIRES_AT)
                                        .unread(true)
                                        .withItems(true)
                                        .build(),
                                SExShowSentPostList.Mail.builder()
                                        .mailId(7)
                                        .receiverName("Bob")
                                        .expiresAt(EXPIRES_AT + 1)
                                        .unknown1(1)
                                        .build())));
        assertThat(written(actual::write)).isEqualTo(frame);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void sExReplyWritePost_shouldMatchTheReferenceLayout(boolean sent) {
        final String frame = "feb500" + d(sent ? 1 : 0);

        final SExReplyWritePost actual = read(frame.substring(6), SExReplyWritePost::read);

        assertThat(actual).isEqualTo(new SExReplyWritePost(sent));
        assertThat(written(actual::write)).isEqualTo(frame);
    }

    @Nested
    class ChangePostState {
        @Test
        void read_shouldMatchTheReferenceLayout() {
            final String frame = "feb400" + d(1) + d(3) + d(MAIL) + d(0) + d(7) + d(1) + d(8) + d(2);

            final SExChangePostState actual = read(frame.substring(6), SExChangePostState::read);

            assertThat(actual)
                    .isEqualTo(new SExChangePostState(
                            true,
                            List.of(
                                    new SExChangePostState.Change(MAIL, PostState.DELETED),
                                    new SExChangePostState.Change(7, PostState.READ),
                                    new SExChangePostState.Change(8, PostState.ATTACHMENTS_TAKEN))));
            assertThat(written(actual::write)).isEqualTo(frame);
        }

        @Test
        void read_shouldFail_whenTheStateIsUnknown() {
            final String body = d(1) + d(1) + d(MAIL) + d(3);

            assertThatThrownBy(() -> read(body, SExChangePostState::read)).isInstanceOf(PacketDecodeException.class);
        }
    }

    @Nested
    class ReplyReceivedPost {
        @Test
        void read_shouldMatchTheReferenceLayout() {
            final String frame = "feac00" + d(0) + d(MAIL) + d(1) + d(0) + s("Alice") + s("Deal") + s("Take it") + d(1)
                    + written(ITEM::write) + d(0x10000005) + q(1_000) + d(1) + d(1);

            final SExReplyReceivedPost actual = read(frame.substring(6), SExReplyReceivedPost::read);

            assertThat(actual)
                    .isEqualTo(SExReplyReceivedPost.builder()
                            .mailId(MAIL)
                            .codPending(true)
                            .senderName("Alice")
                            .subject("Deal")
                            .body("Take it")
                            .attachments(List.of(ITEM))
                            .codAdena(1_000)
                            .withItems(true)
                            .returned(true)
                            .build());
            assertThat(written(actual::write)).isEqualTo(frame);
        }

        @ParameterizedTest
        @ValueSource(ints = {4, 5})
        void read_shouldFail_whenTheMailIsFromTheAuction(int senderType) {
            final String body = d(senderType) + d(0).repeat(40);

            assertThatThrownBy(() -> read(body, SExReplyReceivedPost::read)).isInstanceOf(PacketDecodeException.class);
        }
    }
}
