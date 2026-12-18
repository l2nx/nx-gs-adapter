/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.clientpackets;

import static app.l2nx.protocol.codec.test.GoldenBytes.read;
import static app.l2nx.protocol.codec.test.GoldenBytes.written;
import static app.l2nx.protocol.codec.test.WireHex.c;
import static app.l2nx.protocol.codec.test.WireHex.d;
import static app.l2nx.protocol.codec.test.WireHex.h;
import static app.l2nx.protocol.codec.test.WireHex.q;
import static app.l2nx.protocol.codec.test.WireHex.s;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import app.l2nx.protocol.codec.PacketDecodeException;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class MailPacketsTest {
    private static String ex(GameClientExOpcode opcode) {
        return c(GameClientExOpcode.PREFIX) + h(opcode.opcode());
    }

    @Nested
    class EmptyPackets {
        static Stream<Arguments> packets() {
            return Stream.of(
                    arguments(
                            GameClientExOpcode.EX_REQUEST_POST_ITEM_LIST,
                            CExRequestPostItemList.INSTANCE,
                            (Function<ByteBuf, Object>) CExRequestPostItemList::decode,
                            (Consumer<ByteBuf>) CExRequestPostItemList.INSTANCE::encode),
                    arguments(
                            GameClientExOpcode.EX_REQUEST_RECEIVED_POST_LIST,
                            CExRequestReceivedPostList.INSTANCE,
                            (Function<ByteBuf, Object>) CExRequestReceivedPostList::decode,
                            (Consumer<ByteBuf>) CExRequestReceivedPostList.INSTANCE::encode),
                    arguments(
                            GameClientExOpcode.EX_REQUEST_SENT_POST_LIST,
                            CExRequestSentPostList.INSTANCE,
                            (Function<ByteBuf, Object>) CExRequestSentPostList::decode,
                            (Consumer<ByteBuf>) CExRequestSentPostList.INSTANCE::encode));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("packets")
        void decode_shouldBeTheInstance(
                GameClientExOpcode opcode,
                Object instance,
                Function<ByteBuf, Object> decode,
                Consumer<ByteBuf> encode) {
            assertThat(read("", decode)).isSameAs(instance);
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("packets")
        void encode_shouldWriteTheExOpcodeOnly(
                GameClientExOpcode opcode,
                Object instance,
                Function<ByteBuf, Object> decode,
                Consumer<ByteBuf> encode) {
            assertThat(written(encode)).isEqualTo(ex(opcode));
        }
    }

    @Nested
    class MailIdPackets {
        static Stream<Arguments> packets() {
            return Stream.of(
                    packet(
                            GameClientExOpcode.EX_REQUEST_RECEIVED_POST,
                            CExRequestReceivedPost::decode,
                            CExRequestReceivedPost::new,
                            id -> new CExRequestReceivedPost(id)::encode),
                    packet(
                            GameClientExOpcode.EX_RECEIVE_POST,
                            CExReceivePost::decode,
                            CExReceivePost::new,
                            id -> new CExReceivePost(id)::encode),
                    packet(
                            GameClientExOpcode.EX_REJECT_POST,
                            CExRejectPost::decode,
                            CExRejectPost::new,
                            id -> new CExRejectPost(id)::encode),
                    packet(
                            GameClientExOpcode.EX_REQUEST_SENT_POST,
                            CExRequestSentPost::decode,
                            CExRequestSentPost::new,
                            id -> new CExRequestSentPost(id)::encode),
                    packet(
                            GameClientExOpcode.EX_CANCEL_SEND_POST,
                            CExCancelSendPost::decode,
                            CExCancelSendPost::new,
                            id -> new CExCancelSendPost(id)::encode));
        }

        private static Arguments packet(
                GameClientExOpcode opcode,
                Function<ByteBuf, Object> decode,
                IntFunction<Object> create,
                IntFunction<Consumer<ByteBuf>> encoder) {
            return arguments(opcode, decode, create, encoder);
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("packets")
        void decode_shouldReadTheMailId(
                GameClientExOpcode opcode,
                Function<ByteBuf, Object> decode,
                IntFunction<Object> create,
                IntFunction<Consumer<ByteBuf>> encoder) {
            assertThat(read(d(42), decode)).isEqualTo(create.apply(42));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("packets")
        void encode_shouldWriteTheExOpcodeAndTheMailId(
                GameClientExOpcode opcode,
                Function<ByteBuf, Object> decode,
                IntFunction<Object> create,
                IntFunction<Consumer<ByteBuf>> encoder) {
            assertThat(written(encoder.apply(42))).isEqualTo(ex(opcode) + d(42));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("packets")
        void decode_shouldFail_whenTheMailIdIsMissing(
                GameClientExOpcode opcode,
                Function<ByteBuf, Object> decode,
                IntFunction<Object> create,
                IntFunction<Consumer<ByteBuf>> encoder) {
            assertThatThrownBy(() -> read("2a00", decode)).isInstanceOf(PacketDecodeException.class);
        }
    }

    @Nested
    class DeletePackets {
        static Stream<Arguments> packets() {
            return Stream.of(
                    arguments(
                            GameClientExOpcode.EX_DELETE_RECEIVED_POST,
                            (Function<ByteBuf, Object>) CExDeleteReceivedPost::decode,
                            (Function<List<Integer>, Object>) CExDeleteReceivedPost::new,
                            (Function<List<Integer>, Consumer<ByteBuf>>) ids -> new CExDeleteReceivedPost(ids)::encode),
                    arguments(
                            GameClientExOpcode.EX_DELETE_SENT_POST,
                            (Function<ByteBuf, Object>) CExDeleteSentPost::decode,
                            (Function<List<Integer>, Object>) CExDeleteSentPost::new,
                            (Function<List<Integer>, Consumer<ByteBuf>>) ids -> new CExDeleteSentPost(ids)::encode));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("packets")
        void decode_shouldReadTheMailIds(
                GameClientExOpcode opcode,
                Function<ByteBuf, Object> decode,
                Function<List<Integer>, Object> create,
                Function<List<Integer>, Consumer<ByteBuf>> encoder) {
            assertThat(read(d(3) + d(1) + d(2) + d(3), decode)).isEqualTo(create.apply(List.of(1, 2, 3)));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("packets")
        void decode_shouldReadAnEmptyList_whenTheCountIsZero(
                GameClientExOpcode opcode,
                Function<ByteBuf, Object> decode,
                Function<List<Integer>, Object> create,
                Function<List<Integer>, Consumer<ByteBuf>> encoder) {
            assertThat(read(d(0), decode)).isEqualTo(create.apply(List.of()));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("packets")
        void encode_shouldWriteTheCountAndTheMailIds(
                GameClientExOpcode opcode,
                Function<ByteBuf, Object> decode,
                Function<List<Integer>, Object> create,
                Function<List<Integer>, Consumer<ByteBuf>> encoder) {
            assertThat(written(encoder.apply(List.of(7, 8)))).isEqualTo(ex(opcode) + d(2) + d(7) + d(8));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("packets")
        void decode_shouldFail_whenTheCountDoesNotFitTheFrame(
                GameClientExOpcode opcode,
                Function<ByteBuf, Object> decode,
                Function<List<Integer>, Object> create,
                Function<List<Integer>, Consumer<ByteBuf>> encoder) {
            assertThatThrownBy(() -> read(d(3) + d(1) + d(2), decode)).isInstanceOf(PacketDecodeException.class);
        }
    }

    @Nested
    class RequestSendPostCodec {
        private static final int ATTACHMENTS = 8;

        private static String eightAttachmentsWithCod() {
            final StringBuilder body = new StringBuilder(s("Bob") + d(1) + s("Deal") + s("Pay on delivery"));
            body.append(d(ATTACHMENTS));
            for (int i = 0; i < ATTACHMENTS; i++) {
                body.append(d(0x10000001 + i)).append(q(i + 1L));
            }
            return body.append(q(5_000_000L)).toString();
        }

        private static CExSendPost eightAttachmentsWithCodPacket() {
            final List<CExSendPost.Attachment> attachments = new ArrayList<>();
            for (int i = 0; i < ATTACHMENTS; i++) {
                attachments.add(CExSendPost.Attachment.builder()
                        .objectId(0x10000001 + i)
                        .count(i + 1L)
                        .build());
            }
            return CExSendPost.builder()
                    .receiverName("Bob")
                    .cashOnDelivery(true)
                    .subject("Deal")
                    .body("Pay on delivery")
                    .attachments(attachments)
                    .codAdena(5_000_000L)
                    .build();
        }

        @Test
        void decode_shouldReadEightAttachmentsAndCashOnDelivery() {
            assertThat(read(eightAttachmentsWithCod(), CExSendPost::decode)).isEqualTo(eightAttachmentsWithCodPacket());
        }

        @Test
        void encode_shouldWriteEightAttachmentsAndCashOnDelivery() {
            assertThat(written(eightAttachmentsWithCodPacket()::encode))
                    .isEqualTo(ex(GameClientExOpcode.EX_SEND_POST) + eightAttachmentsWithCod());
        }

        @Test
        void decode_shouldReadAPlainLetter_whenThereAreNoAttachments() {
            assertThat(read(s("Bob") + d(0) + s("Hi") + s("") + d(0) + q(0), CExSendPost::decode))
                    .isEqualTo(CExSendPost.builder()
                            .receiverName("Bob")
                            .subject("Hi")
                            .body("")
                            .attachments(List.of())
                            .build());
        }

        @Test
        void encode_shouldWriteAnEmptyBody_whenTheBodyIsNull() {
            final CExSendPost packet = CExSendPost.builder()
                    .receiverName("Bob")
                    .subject("Hi")
                    .attachments(List.of())
                    .build();

            assertThat(written(packet::encode))
                    .isEqualTo(ex(GameClientExOpcode.EX_SEND_POST) + s("Bob") + d(0) + s("Hi") + s("") + d(0) + q(0));
        }

        @Test
        void decode_shouldFail_whenTheAttachmentCountDoesNotFitTheFrame() {
            final String body = s("Bob") + d(0) + s("Hi") + s("") + d(2) + d(1) + q(1) + q(0);

            assertThatThrownBy(() -> read(body, CExSendPost::decode)).isInstanceOf(PacketDecodeException.class);
        }

        @Test
        void decode_shouldFail_whenTheAmountIsMissing() {
            final String body = s("Bob") + d(1) + s("Hi") + s("") + d(1) + d(1) + q(1);

            assertThatThrownBy(() -> read(body, CExSendPost::decode)).isInstanceOf(PacketDecodeException.class);
        }
    }
}
