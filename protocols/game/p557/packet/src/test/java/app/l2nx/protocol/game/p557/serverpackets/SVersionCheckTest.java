/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import static app.l2nx.protocol.codec.test.GoldenBytes.bytes;
import static app.l2nx.protocol.codec.test.GoldenBytes.read;
import static app.l2nx.protocol.codec.test.WireHex.c;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.l2nx.protocol.codec.PacketDecodeException;
import org.junit.jupiter.api.Test;

class SVersionCheckTest {
    private static final SVersionCheck PACKET = SVersionCheck.builder()
            .key(bytes("0102030405060708"))
            .encrypted(true)
            .serverId(3)
            .build();

    @Test
    void read_shouldFail_whenTheKeyIsShort() {
        assertThatThrownBy(() -> read(c(1) + "010203", SVersionCheck::read)).isInstanceOf(PacketDecodeException.class);
    }

    @Test
    void constructor_shouldRefuseAKeyThatIsNotItsTravellingHalf() {
        final SVersionCheck.SVersionCheckBuilder packet = PACKET.toBuilder().key(new byte[16]);

        assertThatIllegalArgumentException().isThrownBy(packet::build);
    }

    @Test
    void toString_shouldNotPrintTheKey() {
        assertThat(PACKET.toString()).isEqualTo("SVersionCheck[accepted=true, encrypted=true, serverId=3]");
    }
}
