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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.l2nx.protocol.codec.PacketDecodeException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class EnchantPacketsTest {
    private static final int ITEM = 0x10014a2c;

    @Nested
    class Window {
        @Test
        void sChooseInventoryItem_shouldMatchTheFormOfTheCapturedFrames() {
            final String frame = "7c" + d(729);

            final SChooseInventoryItem actual = read(frame.substring(2), SChooseInventoryItem::read);

            assertThat(actual).isEqualTo(new SChooseInventoryItem(729));
            assertThat(written(actual::write)).isEqualTo(frame);
        }

        @Test
        void sExPutEnchantTargetItemResult_shouldMatchTheFormOfTheCapturedFrames() {
            final String frame = "fe8200" + d(ITEM);

            final SExPutEnchantTargetItemResult actual = read(frame.substring(6), SExPutEnchantTargetItemResult::read);

            assertThat(actual).isEqualTo(new SExPutEnchantTargetItemResult(ITEM));
            assertThat(written(actual::write)).isEqualTo(frame);
        }

        @Test
        void sExPutEnchantSupportItemResult_shouldMatchTheReferenceLayout_notVerifiedAgainstACapture() {
            final String frame = "fe8300" + d(ITEM);

            final SExPutEnchantSupportItemResult actual =
                    read(frame.substring(6), SExPutEnchantSupportItemResult::read);

            assertThat(actual).isEqualTo(new SExPutEnchantSupportItemResult(ITEM));
            assertThat(written(actual::write)).isEqualTo(frame);
        }
    }

    @Nested
    class EnchantResult {
        @Test
        void read_shouldMatchTheFormOfTheCapturedFrames_whenTheEnchantSucceeded() {
            final String frame = "87" + d(0) + d(0) + q(0) + d(0) + q(0) + d(5);

            final SEnchantResult actual = read(frame.substring(2), SEnchantResult::read);

            assertThat(actual).isEqualTo(new SEnchantResult(0, 0, 0, 0, 0, 5));
            assertThat(written(actual::write)).isEqualTo(frame);
        }

        @Test
        void read_shouldMatchTheReferenceLayout_whenTheEnchantFailed_notVerifiedAgainstACapture() {
            final String frame = "87" + d(1) + d(1461) + q(306) + d(57) + q(1000) + d(0);

            final SEnchantResult actual = read(frame.substring(2), SEnchantResult::read);

            assertThat(actual)
                    .isEqualTo(SEnchantResult.builder()
                            .result(1)
                            .crystalItemTemplateId(1461)
                            .crystalCount(306)
                            .rewardItemTemplateId(57)
                            .rewardCount(1000)
                            .level(0)
                            .build());
            assertThat(written(actual::write)).isEqualTo(frame);
        }

        @Test
        void read_shouldFail_whenTheBodyIsCutShort() {
            final String body = d(0) + d(0) + q(0) + d(0) + q(0);

            assertThatThrownBy(() -> read(body, SEnchantResult::read)).isInstanceOf(PacketDecodeException.class);
        }
    }
}
