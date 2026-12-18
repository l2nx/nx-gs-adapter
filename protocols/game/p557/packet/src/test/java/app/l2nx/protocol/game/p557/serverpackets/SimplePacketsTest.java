/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import static app.l2nx.protocol.codec.test.GoldenBytes.read;
import static app.l2nx.protocol.codec.test.GoldenBytes.written;
import static app.l2nx.protocol.codec.test.WireHex.d;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.l2nx.protocol.codec.PacketDecodeException;
import org.junit.jupiter.api.Test;

class SimplePacketsTest {
    @Test
    void read_shouldFail_whenTheDieBodyIsShorterThanTheLayout() {
        assertThatThrownBy(() -> read(d(0x10000001), SDie::read)).isInstanceOf(PacketDecodeException.class);
    }

    @Test
    void sPledgeInfo_shouldBeWrittenAndReadWithoutAnAlliance() {
        final SPledgeInfo packet = SPledgeInfo.builder()
                .serverId(2)
                .clanId(0x10000010)
                .clanName("Knights")
                .build();

        final String frame = written(packet::write);

        assertThat(read(frame.substring(2), SPledgeInfo::read)).isEqualTo(packet);
    }

    @Test
    void sExUserInfoInvenweight_shouldMatchTheCapturedFrame() {
        final String captured = "fe6901" + "a5ef7910" + "24130000" + "266a6100";

        final SExUserInfoInvenweight actual = read(captured.substring(6), SExUserInfoInvenweight::read);

        assertThat(actual).isEqualTo(new SExUserInfoInvenweight(0x1079efa5, 0x1324, 0x616a26));
        assertThat(written(actual::write)).isEqualTo(captured);
    }

    @Test
    void sActionFail_shouldMatchTheServerLayout() {
        final String frame = "1f" + "00000000";

        final SActionFail actual = read(frame.substring(2), SActionFail::read);

        assertThat(actual).isEqualTo(new SActionFail(0));
        assertThat(written(actual::write)).isEqualTo(frame);
    }
}
