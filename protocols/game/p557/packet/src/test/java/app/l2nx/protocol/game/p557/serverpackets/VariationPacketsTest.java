/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import static app.l2nx.protocol.codec.test.GoldenBytes.read;
import static app.l2nx.protocol.codec.test.GoldenBytes.written;
import static app.l2nx.protocol.codec.test.WireHex.d;
import static app.l2nx.protocol.codec.test.WireHex.q;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class VariationPacketsTest {
    private static final int ITEM = 0x10014a2c;

    @Test
    void sExVariationResult_shouldMatchTheReferenceLayout_notVerifiedAgainstACapture() {
        final String frame = "fe5700" + d(17508) + d(25002) + d(0) + q(36) + q(20) + d(1);

        final SExVariationResult actual = read(frame.substring(6), SExVariationResult::read);

        assertThat(actual).isEqualTo(new SExVariationResult(17508, 25002, 0, 36, 20, true));
        assertThat(written(actual::write)).isEqualTo(frame);
    }

    @Test
    void sExApplyVariationOption_shouldMatchTheReferenceLayout_notVerifiedAgainstACapture() {
        final String frame = "fe0903" + "01" + d(ITEM) + d(17508) + d(25002) + d(0);

        final SExApplyVariationOption actual = read(frame.substring(6), SExApplyVariationOption::read);

        assertThat(actual).isEqualTo(new SExApplyVariationOption(true, ITEM, 17508, 25002, 0));
        assertThat(written(actual::write)).isEqualTo(frame);
    }
}
