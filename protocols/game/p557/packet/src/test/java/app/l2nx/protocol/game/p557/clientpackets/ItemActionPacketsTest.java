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
    private static final int ITEM = 0x10014a2c;
    private static final int SUPPORT_ITEM = 0x10014a2d;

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

    @Test
    void cExTryToPutEnchantTargetItem_shouldMatchTheFormOfTheCapturedFrames() {
        final String frame = "d04900" + d(ITEM);

        final CExTryToPutEnchantTargetItem actual = read(frame.substring(6), CExTryToPutEnchantTargetItem::decode);

        assertThat(actual).isEqualTo(new CExTryToPutEnchantTargetItem(ITEM));
        assertThat(written(actual::encode)).isEqualTo(frame);
    }

    @Test
    void cExTryToPutEnchantSupportItem_shouldMatchTheReferenceLayout_notVerifiedAgainstACapture() {
        final String frame = "d04a00" + d(SUPPORT_ITEM) + d(ITEM);

        final CExTryToPutEnchantSupportItem actual = read(frame.substring(6), CExTryToPutEnchantSupportItem::decode);

        assertThat(actual).isEqualTo(new CExTryToPutEnchantSupportItem(SUPPORT_ITEM, ITEM));
        assertThat(written(actual::encode)).isEqualTo(frame);
    }

    @Test
    void cRequestEnchantItem_shouldMatchTheFormOfTheCapturedFrames() {
        final String frame = "5f" + d(ITEM) + "00";

        final CRequestEnchantItem actual = read(frame.substring(2), CRequestEnchantItem::decode);

        assertThat(actual).isEqualTo(new CRequestEnchantItem(ITEM));
        assertThat(written(actual::encode)).isEqualTo(frame);
    }
}
