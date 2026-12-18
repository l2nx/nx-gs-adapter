/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import static app.l2nx.protocol.codec.test.GoldenBytes.read;
import static app.l2nx.protocol.codec.test.GoldenBytes.written;
import static app.l2nx.protocol.codec.test.WireHex.d;
import static app.l2nx.protocol.codec.test.WireHex.h;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.l2nx.protocol.codec.PacketDecodeException;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SAbnormalStatusUpdateTest {
    /** Essence 557 server, capture 2026-12-05: one abnormal without a duration. */
    private static final String CAPTURED_ONE = "010050cb000001000000ffffffffffff";

    @Nested
    class Read {
        @Test
        void read_shouldReadNoAbnormals_whenTheCapturedBodyIsEmpty() {
            assertThat(read("0000", SAbnormalStatusUpdate::read).abnormals()).isEmpty();
        }

        @Test
        void read_shouldReadAnAbnormalWithoutDuration_whenTheCapturedRemainingIsMinusOne() {
            final SAbnormalStatusUpdate actual = read(CAPTURED_ONE, SAbnormalStatusUpdate::read);

            assertThat(actual.abnormals()).containsExactly(new SAbnormalStatusUpdate.Abnormal(52048, 1, 0, -1, null));
        }

        @Test
        void read_shouldReadEntriesToTheEndOfTheBody_whenTheCountExceedsThem() {
            final String body = h(3) + d(1204) + h(2) + h(0) + d(7) + h(1200);

            assertThat(read(body, SAbnormalStatusUpdate::read).abnormals())
                    .containsExactly(new SAbnormalStatusUpdate.Abnormal(1204, 2, 0, 7, 1200));
        }

        @Test
        void read_shouldReadTheWideRemaining_whenTheShortIsTheMarker() {
            final String body = h(1) + d(1204) + h(2) + h(0) + d(7) + h(0x7FFF) + d(86400);

            assertThat(read(body, SAbnormalStatusUpdate::read)
                            .abnormals()
                            .getFirst()
                            .remainingSec())
                    .isEqualTo(86400);
        }

        @Test
        void read_shouldFail_whenAnEntryIsCutShort() {
            assertThatThrownBy(() -> read(h(1) + d(1204) + h(2), SAbnormalStatusUpdate::read))
                    .isInstanceOf(PacketDecodeException.class);
        }
    }

    @Nested
    class Write {
        @Test
        void write_shouldMatchTheCapturedFrame_whenTheAbnormalHasNoDuration() {
            final SAbnormalStatusUpdate packet =
                    new SAbnormalStatusUpdate(List.of(new SAbnormalStatusUpdate.Abnormal(52048, 1, 0, -1, null)));

            assertThat(written(packet::write)).isEqualTo("85" + CAPTURED_ONE);
        }

        @Test
        void write_shouldBeReadBack_whenTheRemainingIsShortOrWide() {
            final SAbnormalStatusUpdate packet = new SAbnormalStatusUpdate(List.of(
                    new SAbnormalStatusUpdate.Abnormal(1204, 2, 0, 7, 1200),
                    new SAbnormalStatusUpdate.Abnormal(1240, 3, 1001, 9, 0x7FFF)));

            assertThat(read(written(packet::write).substring(2), SAbnormalStatusUpdate::read))
                    .isEqualTo(packet);
        }
    }
}
