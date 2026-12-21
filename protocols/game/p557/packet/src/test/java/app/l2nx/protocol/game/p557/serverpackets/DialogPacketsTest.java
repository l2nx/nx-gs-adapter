/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import static app.l2nx.protocol.codec.test.GoldenBytes.read;
import static app.l2nx.protocol.codec.test.GoldenBytes.written;
import static app.l2nx.protocol.codec.test.WireHex.d;
import static app.l2nx.protocol.codec.test.WireHex.s;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Frames built from the layout a server of the protocol writes, not verified against a capture. */
class DialogPacketsTest {
    private static final List<String> MENU = List.of(
            "bypass _bbshome",
            "bypass _bbsgetfav",
            "bypass _bbsloc",
            "bypass _bbsclan",
            "bypass _bbsmemo",
            "bypass _maillist_0_1_0_",
            "bypass _bbsfriends",
            "bypass _bbsaddfav");

    @Nested
    class NpcHtmlMessageCodec {
        @Test
        void read_shouldMatchTheReferenceLayout() {
            final String frame = "19" + d(0x4a000101) + s("<html><body>Hi</body></html>") + d(5588) + d(1) + "02";

            final SNpcHtmlMessage actual = read(frame.substring(2), SNpcHtmlMessage::read);

            assertThat(actual).isEqualTo(new SNpcHtmlMessage(0x4a000101, "<html><body>Hi</body></html>", 5588, 1, 2));
            assertThat(written(actual::write)).isEqualTo(frame);
        }
    }

    @Nested
    class ShowBoardCodec {
        @Test
        void read_shouldSplitThePartIdFromItsHtml() {
            final String frame = board("01", "101\b<html><body>Shop</body>");

            final SShowBoard actual = read(frame.substring(2), SShowBoard::read);

            assertThat(actual.shown()).isTrue();
            assertThat(actual.menu()).isEqualTo(MENU);
            assertThat(actual.partId()).isEqualTo("101");
            assertThat(actual.partHtml()).isEqualTo("<html><body>Shop</body>");
            assertThat(written(actual::write)).isEqualTo(frame);
        }

        @ParameterizedTest(name = "[{0}]")
        @CsvSource({"''", "null"})
        void read_shouldHaveNoHtml_whenThePartIsAbsent(String absent) {
            final String frame = board("01", "103\b" + absent);

            final SShowBoard actual = read(frame.substring(2), SShowBoard::read);

            assertThat(actual.partId()).isEqualTo("103");
            assertThat(actual.partHtml()).isNull();
            assertThat(written(actual::write)).isEqualTo(frame);
        }

        @Test
        void read_shouldHaveNoPart_whenTheBoardIsClosed() {
            final String frame = board("00", "");

            final SShowBoard actual = read(frame.substring(2), SShowBoard::read);

            assertThat(actual.shown()).isFalse();
            assertThat(actual.partId()).isNull();
            assertThat(actual.partHtml()).isNull();
            assertThat(written(actual::write)).isEqualTo(frame);
        }

        private static String board(String shown, String content) {
            final StringBuilder frame = new StringBuilder("7b").append(shown);
            MENU.forEach(command -> frame.append(s(command)));
            return frame.append(s(content)).toString();
        }
    }
}
