/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.html;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class L2HtmlTest {
    private static final String BOARD_SHOP = "board-shop.htm";
    private static final String NPC_DIALOG = "npc-dialog.htm";
    private static final String SERVICES = "services.htm";

    @Nested
    class Clickables {
        @Test
        void clickables_shouldNumberButtonsAndLinksInDocumentOrder() {
            final List<Clickable> actual = L2Html.parse(page(BOARD_SHOP)).clickables();

            assertThat(actual)
                    .containsExactly(
                            new Clickable(0, "Open", "1a2", List.of()),
                            new Clickable(1, "Open", "1a3", List.of()),
                            new Clickable(2, "Info", null, List.of()),
                            new Clickable(3, "Home", "_bbshome", List.of()));
        }

        @Test
        void clickables_shouldLabelAButtonByItsCaption_whenTheCaptionIsBetweenTheTags() {
            final List<Clickable> actual = L2Html.parse(page(NPC_DIALOG)).clickables();

            assertThat(actual)
                    .extracting(Clickable::label)
                    .containsExactly("\"Show me your weapons.\"", "Sell", "Back");
        }

        @Test
        void clickables_shouldNameEachVariableOnce() {
            final Clickable actual = L2Html.parse(page(SERVICES)).clickables().getFirst();

            assertThat(actual.variables()).containsExactly("count", "kind", "note");
        }

        @Test
        void clickables_shouldFindEveryClick_whenTagsAreUnclosedOrMisnested() {
            final String html = """
                    <body><table><tr><td><font color="LEVEL"><center><button value="A" action="bypass a"></font>
                    <tr><td><button action="bypass b" value="B"><td><a action="bypass c">C<a action="bypass d">D</td>
                    </table></center><button value=" E " action="bypass -h e" <br>""";

            assertThat(L2Html.parse(html).clickables())
                    .extracting(Clickable::label, Clickable::bypass)
                    .containsExactly(
                            tuple("A", "a"), tuple("B", "b"), tuple("C", "c"), tuple("D", "d"), tuple("E", "e"));
        }

        @Test
        void clickables_shouldHaveNoLabel_whenALinkHoldsOnlyAnImage() {
            final String html = "<a action=\"bypass -h 1\"><img src=\"icon.skill0001\"></a>";

            assertThat(L2Html.parse(html).clickables()).containsExactly(new Clickable(0, null, "1", List.of()));
        }
    }

    @Nested
    class BypassOf {
        private final L2Html services = L2Html.parse(page(SERVICES));

        @Test
        void bypassOf_shouldReplaceEveryVariable() {
            final BypassResult actual = services.bypassOf(
                    services.clickables().getFirst(),
                    Map.of("count", "12", "kind", "Blessed scroll", "note", "$1 $kind"));

            assertThat(actual).isEqualTo(new BypassResult.Filled("1a2 12 Blessed scroll $1 $kind 12"));
        }

        @ParameterizedTest(name = "{0} {1} {2}: {3}")
        @CsvSource(
                nullValues = "-",
                ignoreLeadingAndTrailingWhitespace = false,
                value = {
                    "-,Normal,hi,INPUT_REQUIRED",
                    "'  ',Normal,hi,INPUT_REQUIRED",
                    "12345,Normal,hi,INPUT_INVALID",
                    "1a,Normal,hi,INPUT_INVALID",
                    "-1,Normal,hi,INPUT_INVALID",
                    "1,normal,hi,INPUT_INVALID",
                    "1,Normal;Blessed scroll,hi,INPUT_INVALID",
                    "1,Normal,seventeen letters,INPUT_INVALID",
                    "1,Normal,a\tb,INPUT_INVALID",
                    "1,Normal,a\0b,INPUT_INVALID"
                })
        void bypassOf_shouldRefuse_whenAValueBreaksItsInput(
                String count, String kind, String note, BypassResult.Refusal expected) {
            final Map<String, String> values = new HashMap<>();
            values.put("count", count);
            values.put("kind", kind);
            values.put("note", note);

            assertThat(services.bypassOf(services.clickables().getFirst(), values))
                    .isEqualTo(expected);
        }

        @Test
        void bypassOf_shouldStillCheckTheValue_whenThePageHasNoInputOfTheVariable() {
            final Clickable rename = services.clickables().get(2);

            assertThat(services.bypassOf(rename, Map.of("newName", "Ann")))
                    .isEqualTo(new BypassResult.Filled("1a4 Ann"));
            assertThat(services.bypassOf(rename, Map.of("newName", "Ann\n")))
                    .isEqualTo(BypassResult.Refusal.INPUT_INVALID);
        }

        @Test
        void bypassOf_shouldRefuse_whenTheActionIsNotABypass() {
            final L2Html board = L2Html.parse(page(BOARD_SHOP));

            assertThat(board.bypassOf(board.clickables().get(2), Map.of()))
                    .isEqualTo(BypassResult.Refusal.NOT_A_BYPASS);
        }
    }

    @Nested
    class WithClickIds {
        @ParameterizedTest
        @ValueSource(strings = {BOARD_SHOP, NPC_DIALOG, SERVICES})
        void withClickIds_shouldCarryTheNumbersOfTheClickables(String name) {
            final L2Html html = L2Html.parse(page(name));

            assertThat(Jsoup.parse(html.withClickIds()).select("[data-click]"))
                    .map(element -> Map.entry(element.attr("data-click"), label(element)))
                    .containsExactlyElementsOf(html.clickables().stream()
                            .map(clickable -> Map.entry(String.valueOf(clickable.number()), clickable.label()))
                            .toList());
        }

        @ParameterizedTest
        @ValueSource(strings = {BOARD_SHOP, NPC_DIALOG, SERVICES})
        void withClickIds_shouldLeaveNoActionOfTheServer(String name) {
            assertThat(L2Html.parse(page(name)).withClickIds()).doesNotContain("bypass", "action", "link help");
        }

        @Test
        void withClickIds_shouldKeepWhatFollowsAnUnclosedButtonOutsideIt() {
            final String html = "<button value=\"Potions\" action=\"bypass -h x\"> from 100 <b>adena</b>"
                    + "<Button ICON=\"NORMAL\" action=\"bypass -h y\">Scrolls</Button> any level<fstring>12</fstring>";

            assertThat(L2Html.parse(html).withClickIds())
                    .contains("<body><button value=\"Potions\" data-click=\"0\"> from 100 <b>adena</b>"
                            + "<button icon=\"NORMAL\" data-click=\"1\">Scrolls</button> any level"
                            + "<fstring>12</fstring></body>");
        }

        @Test
        void withClickIds_shouldDropAClickIdThePageBroughtItself() {
            final String html = "<font data-click=\"0\">Fake</font><button value=\"Real\" action=\"bypass -h x\">";

            assertThat(Jsoup.parse(L2Html.parse(html).withClickIds()).select("[data-click]"))
                    .extracting(L2HtmlTest::label)
                    .containsExactly("Real");
        }
    }

    @Nested
    class Clean {
        @Test
        void clean_shouldKeepThePage() {
            final String board = L2Html.clean(L2Html.parse(page(BOARD_SHOP)).withClickIds());
            final String services = L2Html.clean(L2Html.parse(page(SERVICES)).withClickIds());

            assertThat(board)
                    .contains(
                            "<table width=\"560\" cellpadding=\"0\" cellspacing=\"0\""
                                    + " background=\"L2UI_CT1.Windows_DF_TooltipBG\">",
                            "<img src=\"icon.etc_potion_i00\" width=\"32\" height=\"32\">",
                            "<font color=\"CDB38B\" name=\"hs12\">Potions</font><br1></br1>from 100 adena",
                            "<button value=\"Open\" width=\"80\" height=\"26\" back=\"L2UI_CT1.Button_DF_Down\""
                                    + " fore=\"L2UI_CT1.Button_DF\" data-click=\"0\"></button> any level</td>",
                            "<a data-click=\"3\">Home</a>");
            assertThat(services)
                    .contains(
                            "<edit var=\"count\" width=\"80\" height=\"12\" type=\"number\" length=\"4\"></edit>",
                            "<combobox var=\"kind\" width=\"120\" list=\"Normal;Blessed scroll;Ancient\"></combobox>");
        }

        @Test
        void clean_shouldLeaveNothingInsideAnInput_forAParserThatDoesNotKnowTheClient() {
            final Document browser = Jsoup.parse(L2Html.clean(page(SERVICES)));

            assertThat(browser.select("button, edit, combobox"))
                    .isNotEmpty()
                    .allMatch(input -> input.childNodeSize() == 0);
        }

        @Test
        void clean_shouldKeepTheCaptionInsideItsButton() {
            assertThat(L2Html.clean(L2Html.parse(page(NPC_DIALOG)).withClickIds()))
                    .contains("<button align=\"LEFT\" icon=\"NORMAL\" msg=\"1040\" data-click=\"1\">Sell</button>");
        }

        @ParameterizedTest
        @ValueSource(
                strings = {
                    "<script>",
                    "<style>",
                    "<textarea>",
                    "<title>",
                    "<plaintext>",
                    "<iframe>",
                    "<xmp>",
                    "<noframes>",
                    "<noembed>",
                    "<title></titlex>",
                    "<svg><![CDATA[",
                    "<!--"
                })
        void clean_shouldKeepTheButtonsOfThePage_whenAPlayersTitleOpensAnHtmlTag(String title) {
            final String html = "<html><title>Clans</title><body><table><tr><td>Leader " + title
                    + "</td></tr></table><button value=\"Join\" action=\"bypass -h 1\"></body></html>";

            assertThat(L2Html.clean(L2Html.parse(html).withClickIds()))
                    .isEqualTo(
                            "<table><tr><td>Leader </td></tr></table><button value=\"Join\" data-click=\"0\"></button>");
        }

        @ParameterizedTest
        @ValueSource(
                strings = {
                    "<script src=\"https://evil.example\">",
                    "<font color=\"LEVEL\" onclick=\"alert(1)\" style=\"position:fixed\">",
                    "<a href=\"javascript:alert(1)\">",
                    "<img src=\"javascript:alert(1)\">",
                    "<img src=\"https://evil.example/track.png\">",
                    "<img src=\"//evil.example/track.png\" onerror=\"alert(1)\">",
                    "<td background=\"https://evil.example/track.png\">",
                    "<iframe src=\"https://evil.example\"></iframe>",
                    "<svg onload=\"alert(1)\">",
                })
        void clean_shouldRemoveTheMarkupOfAPlayersTitle(String title) {
            final String html = "<table><tr><td>Leader " + title + "</td></tr></table>"
                    + "<button value=\"Join\" action=\"bypass -h 1\"><img src=\"L2UI.SquareGray\">";

            final String actual = L2Html.clean(L2Html.parse(html).withClickIds());

            assertThat(actual)
                    .doesNotContainIgnoringCase(
                            "script", "alert", "evil", "style", "onclick", "onerror", "onload", "href", "svg")
                    .contains(
                            "Leader",
                            "<button value=\"Join\" data-click=\"0\"></button>",
                            "<img src=\"L2UI.SquareGray\">");
        }
    }

    private static String label(Element element) {
        return element.hasAttr("value") ? element.attr("value") : element.text();
    }

    private static String page(String name) {
        try (InputStream in = L2HtmlTest.class.getResourceAsStream(name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
