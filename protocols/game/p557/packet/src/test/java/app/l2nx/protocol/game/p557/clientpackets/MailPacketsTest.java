/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import static app.l2nx.protocol.codec.test.GoldenBytes.read;
import static app.l2nx.protocol.codec.test.GoldenBytes.written;
import static app.l2nx.protocol.codec.test.WireHex.d;
import static app.l2nx.protocol.codec.test.WireHex.q;
import static app.l2nx.protocol.codec.test.WireHex.s;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

/** The reference layouts; none is verified against a capture. */
class MailPacketsTest {
    private static final int MAIL = 0x10014a2c;

    static Stream<Arguments> packets() {
        return Stream.of(
                packet("d06900", CExRequestSentPostList.INSTANCE, CExRequestSentPostList::decode),
                packet("d06600" + d(MAIL), new CExRequestReceivedPost(MAIL), CExRequestReceivedPost::decode),
                packet("d06700" + d(MAIL), new CExReceivePost(MAIL), CExReceivePost::decode),
                packet("d06800" + d(MAIL), new CExRejectPost(MAIL), CExRejectPost::decode),
                packet("d06c00" + d(MAIL), new CExCancelSendPost(MAIL), CExCancelSendPost::decode),
                packet(
                        "d06500" + d(2) + d(MAIL) + d(7),
                        new CExDeleteReceivedPost(List.of(MAIL, 7)),
                        CExDeleteReceivedPost::decode),
                packet(
                        "d06a00" + d(2) + d(MAIL) + d(7),
                        new CExDeleteSentPost(List.of(MAIL, 7)),
                        CExDeleteSentPost::decode));
    }

    private static Arguments packet(
            String frame, GameClientPacket expected, Function<ByteBuf, GameClientPacket> decode) {
        return arguments(frame, expected, decode);
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("packets")
    void decode_shouldMatchTheReferenceLayout(
            String frame, GameClientPacket expected, Function<ByteBuf, GameClientPacket> decode) {
        assertThat(read(frame.substring(6), decode)).isEqualTo(expected);
        assertThat(written(expected::encode)).isEqualTo(frame);
    }

    @Nested
    class SendPost {
        @Test
        void decode_shouldMatchTheReferenceLayout() {
            final String frame = "d06300" + s("Alice") + d(1) + s("Deal") + s("Take it") + d(2) + d(MAIL) + q(1) + d(57)
                    + q(5_000_000_000L) + q(1_000);

            final CExSendPost actual = read(frame.substring(6), CExSendPost::decode);

            assertThat(actual)
                    .isEqualTo(CExSendPost.builder()
                            .receiverName("Alice")
                            .cashOnDelivery(true)
                            .subject("Deal")
                            .body("Take it")
                            .attachments(List.of(
                                    new CExSendPost.Attachment(MAIL, 1),
                                    new CExSendPost.Attachment(57, 5_000_000_000L)))
                            .codAdena(1_000)
                            .build());
            assertThat(written(actual::encode)).isEqualTo(frame);
        }

        @Test
        void decode_shouldReadAnEmptyBodyAsNone() {
            final String frame = "d06300" + s("Alice") + d(0) + s("Deal") + s("") + d(0) + q(0);

            final CExSendPost actual = read(frame.substring(6), CExSendPost::decode);

            assertThat(actual.body()).isNull();
            assertThat(written(actual::encode)).isEqualTo(frame);
        }

        @ParameterizedTest(name = "terminator in field {index}")
        @CsvSource({"Ali|ce, Deal, Take it", "Alice, De|al, Take it", "Alice, Deal, Take| it"})
        void constructor_shouldRefuseATextTheWireWouldCut(String receiverName, String subject, String body) {
            final CExSendPost.CExSendPostBuilder packet = CExSendPost.builder()
                    .receiverName(receiverName.replace('|', '\0'))
                    .subject(subject.replace('|', '\0'))
                    .body(body.replace('|', '\0'))
                    .attachments(List.of());

            assertThatIllegalArgumentException().isThrownBy(packet::build);
        }
    }
}
