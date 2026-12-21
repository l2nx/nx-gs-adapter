/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import static app.l2nx.protocol.codec.test.GoldenBytes.read;
import static app.l2nx.protocol.codec.test.GoldenBytes.written;
import static app.l2nx.protocol.codec.test.WireHex.d;
import static app.l2nx.protocol.codec.test.WireHex.h;
import static app.l2nx.protocol.codec.test.WireHex.q;
import static app.l2nx.protocol.codec.test.WireHex.s;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Frames built from the layout a server of the protocol reads, not verified against a capture. */
class ShopPacketsTest {
    @Test
    void cAction_shouldMatchTheReferenceLayout() {
        final String frame = "1f" + d(0x10014a2b) + d(83400) + d(-147900) + d(-3400) + "01";

        final CAction actual = read(frame.substring(2), CAction::decode);

        assertThat(actual).isEqualTo(new CAction(0x10014a2b, 83400, -147900, -3400, true));
        assertThat(written(actual::encode)).isEqualTo(frame);
    }

    @Test
    void cPassCmdToServer_shouldMatchTheReferenceLayout() {
        final String frame = "23" + s("01a2f 5");

        final CPassCmdToServer actual = read(frame.substring(2), CPassCmdToServer::decode);

        assertThat(actual).isEqualTo(new CPassCmdToServer("01a2f 5"));
        assertThat(written(actual::encode)).isEqualTo(frame);
    }

    @Test
    void cPassCmdToServer_shouldRefuse_whenTheCommandHoldsATerminator() {
        assertThatThrownBy(() -> new CPassCmdToServer("01a2f 5\0")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void cBuyItem_shouldMatchTheReferenceLayout() {
        final String frame = "40" + d(3000100) + d(2) + d(1835) + q(5_000_000_000L) + d(57) + q(1);

        final CBuyItem actual = read(frame.substring(2), CBuyItem::decode);

        assertThat(actual)
                .isEqualTo(new CBuyItem(
                        3000100, List.of(new CBuyItem.Line(1835, 5_000_000_000L), new CBuyItem.Line(57, 1))));
        assertThat(written(actual::encode)).isEqualTo(frame);
    }

    @Test
    void cMultiSellChoose_shouldMatchTheReferenceLayout() {
        final String frame = "b0" + d(20001) + d(7) + q(3) + h(16) + d(24001) + d(24002) + d(24003);

        final CMultiSellChoose actual = read(frame.substring(2), CMultiSellChoose::decode);

        assertThat(actual)
                .isEqualTo(CMultiSellChoose.builder()
                        .listId(20001)
                        .entryId(7)
                        .amount(3)
                        .enchantLevel(16)
                        .option1Id(24001)
                        .option2Id(24002)
                        .option3Id(24003)
                        .build());
        assertThat(written(actual::encode)).isEqualTo(frame);
    }
}
