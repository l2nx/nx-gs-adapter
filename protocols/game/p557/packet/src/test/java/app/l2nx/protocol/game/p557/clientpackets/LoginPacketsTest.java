/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import static app.l2nx.protocol.codec.test.GoldenBytes.hex;
import static app.l2nx.protocol.codec.test.GoldenBytes.pattern;
import static app.l2nx.protocol.codec.test.GoldenBytes.read;
import static app.l2nx.protocol.codec.test.WireHex.d;
import static app.l2nx.protocol.codec.test.WireHex.s;
import static app.l2nx.protocol.codec.test.WireHex.zeros;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.l2nx.protocol.codec.PacketDecodeException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class LoginPacketsTest {
    @Nested
    class ProtocolVersionCodec {
        private static final CVersion PACKET = CVersion.builder()
                .version(557)
                .unknown1(0)
                .playOk2(2)
                .aacBlock(pattern(CVersion.AAC_BLOCK_BYTES, 5))
                .build();

        @Test
        void decode_shouldReadOnlyTheVersion_whenTheBodyIsShorterThanTheStockForm() {
            assertThat(read(d(267) + zeros(256), CVersion::decode))
                    .isEqualTo(CVersion.builder()
                            .version(267)
                            .aacBlock(new byte[0])
                            .build());
        }

        @Test
        void constructor_shouldRefuseAnAacBlockOfAnotherLength() {
            final CVersion.CVersionBuilder packet = PACKET.toBuilder().aacBlock(new byte[CVersion.AAC_BLOCK_BYTES - 1]);

            assertThatIllegalArgumentException().isThrownBy(packet::build);
        }

        @Test
        void constructor_shouldRefuseFieldsAfterTheVersion_whenTheAacBlockIsEmpty() {
            final CVersion.CVersionBuilder packet = PACKET.toBuilder().aacBlock(new byte[0]);

            assertThatIllegalArgumentException().isThrownBy(packet::build);
        }

        @Test
        void toString_shouldPrintNeitherTheSessionKeyNorTheAacBlock() {
            assertThat(PACKET.toString()).isEqualTo("CVersion[version=557]");
        }
    }

    @Nested
    class AuthLoginCodec {
        private static final byte[] HWID = pattern(CLogin.HWID_BYTES, 3);
        private static final String KEYS = d(2) + d(1) + d(3) + d(4);
        private static final CLogin PACKET = CLogin.builder()
                .login("alice")
                .playOk2(2)
                .playOk1(1)
                .loginOk1(3)
                .loginOk2(4)
                .language(1)
                .extension(new byte[0])
                .hwid(HWID)
                .build();

        @Test
        void decode_shouldReadAnEmptyExtension_whenTheHwidFollowsTheLanguage() {
            final String body = s("alice") + KEYS + d(1) + hex(HWID);

            assertThat(read(body, CLogin::decode)).isEqualTo(PACKET);
        }

        @Test
        void decode_shouldFail_whenTheExtensionIsLongerThanAnyClientSends() {
            final String body = s("alice") + KEYS + d(1) + zeros(CLogin.MAX_EXTENSION + 1) + hex(HWID);

            assertThatThrownBy(() -> read(body, CLogin::decode)).isInstanceOf(PacketDecodeException.class);
        }

        @Test
        void decode_shouldFail_whenTheHwidIsShort() {
            final String body = s("alice") + KEYS + d(1) + zeros(CLogin.HWID_BYTES - 1);

            assertThatThrownBy(() -> read(body, CLogin::decode)).isInstanceOf(PacketDecodeException.class);
        }

        @Test
        void decode_shouldFail_whenTheLoginIsTooLong() {
            final String body = s("a".repeat(CLogin.MAX_LOGIN + 1)) + KEYS + d(1) + hex(HWID);

            assertThatThrownBy(() -> read(body, CLogin::decode)).isInstanceOf(PacketDecodeException.class);
        }

        @Test
        void constructor_shouldRefuseAnExtensionLongerThanAnyClientSends() {
            final CLogin.CLoginBuilder packet = PACKET.toBuilder().extension(new byte[CLogin.MAX_EXTENSION + 1]);

            assertThatIllegalArgumentException().isThrownBy(packet::build);
        }

        @Test
        void constructor_shouldRefuseAHwidOfAnotherLength() {
            final CLogin.CLoginBuilder packet = PACKET.toBuilder().hwid(new byte[16]);

            assertThatIllegalArgumentException().isThrownBy(packet::build);
        }

        @Test
        void toString_shouldPrintNeitherTheSessionKeyNorTheHwid() {
            assertThat(PACKET.toString()).isEqualTo("CLogin[login=alice, language=1]");
        }
    }

    @Nested
    class EnterWorldCodec {
        private static final CEnterWorld PACKET = CEnterWorld.builder()
                .tracert(pattern(CEnterWorld.TRACERT_BYTES, 11))
                .unknown1(1)
                .unknown2(2)
                .unknown3(3)
                .unknown4(4)
                .unknown5(pattern(CEnterWorld.UNKNOWN5_BYTES, 17))
                .unknown6(6)
                .build();

        @Test
        void decode_shouldFail_whenTheBodyIsShorterThanTheStockForm() {
            assertThatThrownBy(() -> read(zeros(103), CEnterWorld::decode)).isInstanceOf(PacketDecodeException.class);
        }

        @Test
        void constructor_shouldRefuseBlocksOfAnotherLength() {
            final CEnterWorld.CEnterWorldBuilder tracert =
                    PACKET.toBuilder().tracert(new byte[CEnterWorld.TRACERT_BYTES - 1]);
            final CEnterWorld.CEnterWorldBuilder unknown5 =
                    PACKET.toBuilder().unknown5(new byte[CEnterWorld.UNKNOWN5_BYTES + 1]);

            assertThatIllegalArgumentException().isThrownBy(tracert::build);
            assertThatIllegalArgumentException().isThrownBy(unknown5::build);
        }

        @Test
        void toString_shouldPrintNoneOfTheClientValues() {
            assertThat(PACKET.toString()).isEqualTo("CEnterWorld[]");
        }
    }
}
