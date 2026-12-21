/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import static app.l2nx.protocol.codec.test.GoldenBytes.read;
import static app.l2nx.protocol.codec.test.GoldenBytes.written;
import static app.l2nx.protocol.codec.test.WireHex.c;
import static app.l2nx.protocol.codec.test.WireHex.d;
import static app.l2nx.protocol.codec.test.WireHex.h;
import static app.l2nx.protocol.codec.test.WireHex.q;
import static app.l2nx.protocol.codec.test.WireHex.zeros;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import app.l2nx.protocol.codec.PacketDecodeException;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Frames built from the layout a server of the protocol writes, not verified against a capture. */
class ShopPacketsTest {
    private static final int CLAN_REPUTATION = -200;
    private static final String PLAIN = zeros(12) + zeros(16) + "00" + "00" + "00";

    @Nested
    class MultiSellListCodec {
        @Test
        void read_shouldMatchTheReferenceLayout_whenTheListHasChancesAndPoints() {
            final String product = d(91930) + q(0x4000) + h(5) + q(10) + h(3) + d(12_500_000)
                    + (d(24001) + d(24002) + d(24003)) + (h(0) + h(150) + h(1) + h(2) + h(3) + h(4) + h(5) + h(6))
                    + (c(2) + d(11) + d(12)) + (c(1) + d(30)) + "00";
            final String points = d(CLAN_REPUTATION) + h(0xFFFF) + q(5_000_000_000L) + h(0) + PLAIN;
            final String adena = d(57) + h(4) + q(100) + h(0) + PLAIN;
            final String frame = "d0" + "00" + d(20001) + "00" + d(2) + d(1) + d(40) + d(1) + "00" + "01" + d(0x20)
                    + (d(7) + "01" + h(0) + PLAIN + h(1) + h(2)) + product + points + adena;

            final SMultiSellList actual = read(frame.substring(2), SMultiSellList::read);

            final SMultiSellList.Details plain = new SMultiSellList.Details(
                    new Item.Augmentation(0, 0, 0),
                    new Item.Attribute(0, 0, List.of(0, 0, 0, 0, 0, 0)),
                    new Item.Ensoul(List.of(), List.of()));
            assertThat(actual)
                    .isEqualTo(SMultiSellList.builder()
                            .listId(20001)
                            .page(2)
                            .finished(true)
                            .pageSize(40)
                            .withChances(true)
                            .entries(List.of(new SMultiSellList.Entry(
                                    7,
                                    true,
                                    0,
                                    plain,
                                    List.of(SMultiSellList.Product.builder()
                                            .itemId(91930)
                                            .bodyPart(0x4000)
                                            .type2(5)
                                            .count(10)
                                            .enchantLevel(3)
                                            .chanceMicroPercent(12_500_000)
                                            .details(new SMultiSellList.Details(
                                                    new Item.Augmentation(24001, 24002, 24003),
                                                    new Item.Attribute(0, 150, List.of(1, 2, 3, 4, 5, 6)),
                                                    new Item.Ensoul(List.of(11, 12), List.of(30))))
                                            .build()),
                                    List.of(
                                            new SMultiSellList.Ingredient(
                                                    CLAN_REPUTATION, 0xFFFF, 5_000_000_000L, 0, plain),
                                            new SMultiSellList.Ingredient(57, 4, 100, 0, plain)))))
                            .build());
            assertThat(written(actual::write)).isEqualTo(frame);
        }

        @Test
        void read_shouldRefuse_whenTheEntryCountDoesNotFitTheFrame() {
            final String frame =
                    "00" + d(20001) + "00" + d(1) + d(1) + d(40) + d(Integer.MAX_VALUE) + "00" + "00" + d(0x20);

            assertThatThrownBy(() -> read(frame, SMultiSellList::read)).isInstanceOf(PacketDecodeException.class);
        }
    }

    @Nested
    class ExBuySellListCodec {
        private static final String POTION = item(0, 1835, 0, 5);
        private static final String SWORD = item(0x10014a2b, 2, 1, 0);

        @Test
        void read_shouldReadTheProductsThatAreThere_whenTheServerCountsTheSoldOutOnesToo() {
            final String frame = "febb00" + d(0) + q(1_000_000) + d(3000100) + d(17) + h(3) + POTION + q(110)
                    + item(0, 736, 25, 5) + q(440);

            final SExBuySellList.Buy actual = (SExBuySellList.Buy) read(frame.substring(6), SExBuySellList::read);

            assertThat(actual)
                    .extracting(
                            SExBuySellList.Buy::adena,
                            SExBuySellList.Buy::listId,
                            SExBuySellList.Buy::usedSlots,
                            SExBuySellList.Buy::total)
                    .containsExactly(1_000_000L, 3000100, 17, 3);
            assertThat(actual.products())
                    .extracting(
                            product -> product.item().itemId(),
                            product -> product.item().count(),
                            SExBuySellList.Product::price)
                    .containsExactly(tuple(1835, 0L, 110L), tuple(736, 25L, 440L));
            assertThat(written(actual::write)).isEqualTo(frame);
        }

        @Test
        void read_shouldReadTheSellAndRefundLists() {
            final String frame = "febb00" + d(1) + d(17) + h(1) + SWORD + q(295) + h(1) + POTION + d(0) + q(55) + "01";

            final SExBuySellList.Sell actual = (SExBuySellList.Sell) read(frame.substring(6), SExBuySellList::read);

            assertThat(actual.usedSlots()).isEqualTo(17);
            assertThat(actual.items())
                    .singleElement()
                    .extracting(product -> product.item().objectId(), SExBuySellList.Product::price)
                    .containsExactly(0x10014a2b, 295L);
            assertThat(actual.refunds())
                    .singleElement()
                    .extracting(
                            refund -> refund.item().itemId(),
                            SExBuySellList.Refund::index,
                            SExBuySellList.Refund::price)
                    .containsExactly(1835, 0, 55L);
            assertThat(actual.done()).isTrue();
            assertThat(written(actual::write)).isEqualTo(frame);
        }

        private static String item(int objectId, int itemId, long count, int type2) {
            return h(0) + d(objectId) + d(itemId) + "00" + q(count) + c(type2) + "00" + h(0) + q(0) + h(0) + "00" + d(0)
                    + d(-9999) + "01" + h(0);
        }
    }
}
