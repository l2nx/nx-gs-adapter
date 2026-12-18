/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import static app.l2nx.protocol.codec.test.GoldenBytes.pattern;
import static app.l2nx.protocol.codec.test.GoldenBytes.read;
import static app.l2nx.protocol.codec.test.WireHex.s;
import static app.l2nx.protocol.codec.test.WireHex.zeros;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import app.l2nx.protocol.codec.PacketDecodeException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ClientInfoPacketsTest {
    @Nested
    class GameGuardReplyCodec {
        private static final CGameguardReply PACKET = new CGameguardReply(pattern(CGameguardReply.REPLY_BYTES, 21));

        @Test
        void constructor_shouldRefuseAReplyOfAnotherLength() {
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> new CGameguardReply(new byte[CGameguardReply.REPLY_BYTES - 5]));
        }

        @Test
        void toString_shouldPrintNoneOfTheAntiCheatValues() {
            assertThat(PACKET.toString()).isEqualTo("CGameguardReply[]");
        }
    }

    @Nested
    class RequestHardWareInfoCodec {
        private static final CExUserHardwareInfo PACKET = CExUserHardwareInfo.builder()
                .macAddress("SYNTHETIC-ID-0001")
                .cpuName("Synthetic CPU 8-Core Model")
                .cpuCoreCount(8)
                .vgaName("Synthetic GPU 4000 Graphics")
                .vgaDriverVersion("10.2.3.4567")
                .build();

        @Test
        void decode_shouldReadAnEmptyTextAsNull() {
            final String fixedAfterMac = zeros(6 * 4);
            final String fixedAfterCpu = zeros(10 * 4);
            final String body = s("") + fixedAfterMac + s("") + fixedAfterCpu + s("") + s("");

            assertThat(read(body, CExUserHardwareInfo::decode))
                    .isEqualTo(CExUserHardwareInfo.builder().build());
        }

        @Test
        void decode_shouldRefuseATextOverItsCap() {
            final String body = s("a".repeat(CExUserHardwareInfo.MAX_TEXT + 1));

            assertThatExceptionOfType(PacketDecodeException.class)
                    .isThrownBy(() -> read(body, CExUserHardwareInfo::decode));
        }

        @Test
        void constructor_shouldRefuseAnEmptyText() {
            final CExUserHardwareInfo.CExUserHardwareInfoBuilder packet =
                    PACKET.toBuilder().cpuName("");

            assertThatIllegalArgumentException().isThrownBy(packet::build);
        }

        @Test
        void toString_shouldPrintNoneOfTheMachineValues() {
            assertThat(PACKET.toString()).isEqualTo("CExUserHardwareInfo[]");
        }
    }
}
