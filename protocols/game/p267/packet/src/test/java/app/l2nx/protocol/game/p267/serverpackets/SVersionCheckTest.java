/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.serverpackets;

import static app.l2nx.protocol.codec.test.GoldenBytes.bytes;
import static app.l2nx.protocol.codec.test.GoldenBytes.read;
import static app.l2nx.protocol.codec.test.GoldenBytes.written;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.l2nx.protocol.codec.PacketDecodeException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SVersionCheckTest {
    private static final String KEY = "0102030405060708";
    private static final SVersionCheck PACKET =
            SVersionCheck.builder().accepted(true).key(bytes(KEY)).serverId(3).build();

    @Nested
    class Write {
        @Test
        void write_shouldWriteTheVersionCheckLayout() {
            assertThat(written(PACKET::write)).isEqualTo("2e01" + KEY + "01000000" + "03000000" + "01" + "00000000");
        }

        @Test
        void write_shouldTurnEncryptionOff_whenRefused() {
            final SVersionCheck refusal = PACKET.toBuilder()
                    .accepted(false)
                    .key(new byte[SVersionCheck.KEY_BYTES])
                    .serverId(0)
                    .build();

            assertThat(written(refusal::write))
                    .isEqualTo("2e00" + "0000000000000000" + "00000000" + "00000000" + "01" + "00000000");
        }
    }

    @Nested
    class Read {
        @Test
        void read_shouldReadBackWhatWriteWrote() {
            assertThat(read(written(PACKET::write).substring(2), SVersionCheck::read))
                    .isEqualTo(PACKET);
        }

        @Test
        void read_shouldFail_whenTheKeyIsShort() {
            assertThatThrownBy(() -> read("01" + "010203", SVersionCheck::read))
                    .isInstanceOf(PacketDecodeException.class);
        }
    }

    @Nested
    class Constructor {
        @Test
        void constructor_shouldRefuseAKeyThatIsNotItsTravellingHalf() {
            final SVersionCheck.SVersionCheckBuilder packet = PACKET.toBuilder().key(new byte[16]);

            assertThatIllegalArgumentException().isThrownBy(packet::build);
        }
    }
}
