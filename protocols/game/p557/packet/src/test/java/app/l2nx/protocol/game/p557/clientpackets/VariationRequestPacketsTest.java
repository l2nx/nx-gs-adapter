/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import static app.l2nx.protocol.codec.test.GoldenBytes.read;
import static app.l2nx.protocol.codec.test.GoldenBytes.written;
import static app.l2nx.protocol.codec.test.WireHex.d;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class VariationRequestPacketsTest {
    private static final int ITEM = 0x10014a2c;
    private static final int LIFE_STONE = 0x10014a2b;

    @Test
    void cRequestRefine_shouldMatchTheReferenceLayout_notVerifiedAgainstACapture() {
        final String frame = "d03e00" + d(ITEM) + d(LIFE_STONE) + "00";

        final CRequestRefine actual = read(frame.substring(6), CRequestRefine::decode);

        assertThat(actual).isEqualTo(new CRequestRefine(ITEM, LIFE_STONE));
        assertThat(written(actual::encode)).isEqualTo(frame);
    }

    @Test
    void cExApplyVariationOption_shouldMatchTheReferenceLayout_notVerifiedAgainstACapture() {
        final String frame = "d04b02" + d(ITEM) + d(17508) + d(25002) + d(0);

        final CExApplyVariationOption actual = read(frame.substring(6), CExApplyVariationOption::decode);

        assertThat(actual).isEqualTo(new CExApplyVariationOption(ITEM, 17508, 25002, 0));
        assertThat(written(actual::encode)).isEqualTo(frame);
    }
}
