/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import static app.l2nx.protocol.codec.test.GoldenBytes.read;
import static app.l2nx.protocol.codec.test.GoldenBytes.written;
import static app.l2nx.protocol.codec.test.WireHex.d;
import static app.l2nx.protocol.codec.test.WireHex.q;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ItemActionPacketsTest {
    private static final int STONE = 0x10014a2b;

    @Test
    void cUseItem_shouldMatchTheFormOfTheCapturedFrames() {
        final String frame = "19" + d(STONE) + d(0);

        final CUseItem actual = read(frame.substring(2), CUseItem::decode);

        assertThat(actual).isEqualTo(new CUseItem(STONE, false));
        assertThat(written(actual::encode)).isEqualTo(frame);
        assertThat(written(new CUseItem(STONE, true)::encode)).isEqualTo("19" + d(STONE) + d(1));
    }

    @Test
    void cExChooseInventoryAttributeItem_shouldMatchTheReferenceLayout_notVerifiedAgainstACapture() {
        final String frame = "d03200" + d(0x10014a2c) + q(10);

        final CExChooseInventoryAttributeItem actual =
                read(frame.substring(6), CExChooseInventoryAttributeItem::decode);

        assertThat(actual).isEqualTo(new CExChooseInventoryAttributeItem(0x10014a2c, 10));
        assertThat(written(actual::encode)).isEqualTo(frame);
    }
}
