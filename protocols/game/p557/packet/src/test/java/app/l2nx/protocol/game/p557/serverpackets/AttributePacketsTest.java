/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import static app.l2nx.protocol.codec.test.GoldenBytes.read;
import static app.l2nx.protocol.codec.test.GoldenBytes.written;
import static app.l2nx.protocol.codec.test.WireHex.d;
import static app.l2nx.protocol.codec.test.WireHex.h;
import static app.l2nx.protocol.codec.test.WireHex.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.l2nx.protocol.codec.PacketDecodeException;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class AttributePacketsTest {
    @Nested
    class ChooseItem {
        private static final String WIND = d(0) + d(0) + d(1) + d(0) + d(0) + d(0);

        @Test
        void read_shouldMatchTheReferenceLayout_notVerifiedAgainstACapture() {
            final String frame = "fe6300" + d(9548) + q(37) + WIND + d(3) + d(2) + d(0x10014a2c) + d(0x10014a2d);

            final SExChooseInventoryAttributeItem actual =
                    read(frame.substring(6), SExChooseInventoryAttributeItem::read);

            assertThat(actual)
                    .isEqualTo(SExChooseInventoryAttributeItem.builder()
                            .stoneTemplateId(9548)
                            .stoneCount(37)
                            .attribute(2)
                            .level(3)
                            .itemObjectIds(List.of(0x10014a2c, 0x10014a2d))
                            .build());
            assertThat(written(actual::write)).isEqualTo(frame);
        }

        @Test
        void read_shouldRefuseACountTheBodyCannotHold() {
            final String body = d(9548) + q(37) + WIND + d(3) + d(Integer.MAX_VALUE) + d(1);

            assertThatThrownBy(() -> read(body, SExChooseInventoryAttributeItem::read))
                    .isInstanceOf(PacketDecodeException.class);
        }

        @Test
        void read_shouldRefuseNoneOrTwoAttributes() {
            final String none = d(9548) + q(1) + d(0).repeat(6) + d(3) + d(0);
            final String two = d(9548) + q(1) + d(1).repeat(2) + d(0).repeat(4) + d(3) + d(0);

            assertThatThrownBy(() -> read(none, SExChooseInventoryAttributeItem::read))
                    .isInstanceOf(PacketDecodeException.class)
                    .hasMessageContaining("no attribute");
            assertThatThrownBy(() -> read(two, SExChooseInventoryAttributeItem::read))
                    .isInstanceOf(PacketDecodeException.class)
                    .hasMessageContaining("two attributes");
        }

        @Test
        void constructor_shouldRefuseAnUnknownAttribute() {
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> new SExChooseInventoryAttributeItem(9548, 1, 6, 3, List.of()));
        }
    }

    @Nested
    class EnchantResult {
        @Test
        void read_shouldMatchTheReferenceLayout_notVerifiedAgainstACapture() {
            final String frame = "fe6200" + d(0) + "01" + h(2) + h(100) + h(150) + h(5) + h(3);

            final SExAttributeEnchantResult actual = read(frame.substring(6), SExAttributeEnchantResult::read);

            assertThat(actual).isEqualTo(new SExAttributeEnchantResult(0, true, 2, 100, 150, 5, 3));
            assertThat(written(actual::write)).isEqualTo(frame);
        }

        @Test
        void read_shouldFail_whenTheBodyIsCutShort() {
            final String body = d(0) + "01" + h(2) + h(100);

            assertThatThrownBy(() -> read(body, SExAttributeEnchantResult::read))
                    .isInstanceOf(PacketDecodeException.class);
        }
    }
}
