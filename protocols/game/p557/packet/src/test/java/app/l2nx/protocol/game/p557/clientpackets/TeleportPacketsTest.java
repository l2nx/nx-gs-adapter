/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import static app.l2nx.protocol.codec.test.GoldenBytes.read;
import static app.l2nx.protocol.codec.test.GoldenBytes.written;
import static app.l2nx.protocol.codec.test.WireHex.d;
import static app.l2nx.protocol.codec.test.WireHex.h;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Frames captured from an Essence 557 client. */
class TeleportPacketsTest {
    private static final String USER_BOOKMARK = "d04e00";

    @Nested
    class ExUserBookmarkCodec {
        @Test
        void cExUserBookmarkSlotInfo_shouldMatchTheCapturedFrame() {
            final String captured = "d04e0000000000";

            final CExUserBookmark actual = read(captured.substring(6), CExUserBookmark::decode);

            assertThat(actual).isEqualTo(CExUserBookmarkSlotInfo.INSTANCE);
            assertThat(written(actual::encode)).isEqualTo(captured);
        }

        @Test
        void cExUserBookmarkTeleport_shouldMatchTheReferenceLayout_notVerifiedAgainstACapture() {
            final String frame = USER_BOOKMARK + d(4) + d(3);

            final CExUserBookmark actual = read(frame.substring(6), CExUserBookmark::decode);

            assertThat(actual).isEqualTo(new CExUserBookmarkTeleport(3));
            assertThat(written(actual::encode)).isEqualTo(frame);
        }

        @Test
        void decode_shouldReturnNull_whenTheSubIdHasNoRecord() {
            final String saveFrame =
                    "d04e0001000000170435043c043b0438042000210432043504420430040000010000004b04320430043f040000";

            assertThat(read(saveFrame.substring(6), CExUserBookmark::decode)).isNull();
        }
    }

    @Nested
    class RequestTargetCanceldCodec {
        @Test
        void cTargetUnselected_shouldMatchTheReferenceLayout_notVerifiedAgainstACapture() {
            final String frame = "48" + h(1);

            final CTargetUnselected actual = read(frame.substring(2), CTargetUnselected::decode);

            assertThat(actual).isEqualTo(new CTargetUnselected(true));
            assertThat(written(actual::encode)).isEqualTo(frame);
        }
    }

    @Nested
    class ValidatePositionCodec {
        @ParameterizedTest(name = "{0}")
        @CsvSource({
            "during a cast,596f440000cbb70000cacfffff000000000000000000,17519,47051,-12342,0",
            "walking,5988450000ccb80000cacfffffdf0600000000000000,17800,47308,-12342,1759"
        })
        void cValidatePosition_shouldMatchTheCapturedFrame(
                String frame, String captured, int x, int y, int z, int heading) {
            final CValidatePosition actual = read(captured.substring(2), CValidatePosition::decode);

            assertThat(actual)
                    .isEqualTo(CValidatePosition.builder()
                            .x(x)
                            .y(y)
                            .z(z)
                            .heading(heading)
                            .vehicleId(0)
                            .build());
            assertThat(written(actual::encode)).isEqualTo(captured);
        }
    }
}
