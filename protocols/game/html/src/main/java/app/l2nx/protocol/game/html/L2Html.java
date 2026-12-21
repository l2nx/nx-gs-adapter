/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.html;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.nodes.Attribute;
import org.jsoup.nodes.Comment;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.parser.Parser;
import org.jsoup.parser.Tag;
import org.jsoup.parser.TagSet;
import org.jsoup.safety.Cleaner;
import org.jsoup.safety.Safelist;

/** Read a game dialog only through this class, so that a click has the same number for every reader. */
public final class L2Html {
    /**
     * Strips bypass actions, so run {@link #withClickIds()} first. Apply only through {@link #clean(String)}: a parser
     * without the client's void tags puts everything after a button inside it.
     */
    public static final Safelist SAFELIST = new DialogSafelist();

    private static final String BUTTON = "button";
    private static final List<String> CLIENT_VOID_TAGS = List.of(BUTTON, "edit", "multiedit", "combobox", "br1");
    private static final String ACTION = "action";
    private static final String CLICK_ID = "data-click";

    /**
     * Tags that turn the rest of a page into plain text: one in a player's title would hide every button after it.
     * A closed {@code <title>} is the client's own and stays.
     */
    private static final Pattern RAW_TEXT_TAG = Pattern.compile(
            "<(?=(?:script|style|textarea|plaintext|iframe|xmp|noframes|noembed|title(?![^<]*</title[\\s/>]))\\b|!\\[CDATA\\[)",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern BUTTON_TAG = Pattern.compile("<(/?)button\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern BYPASS =
            Pattern.compile("\\s*bypass\\s+(?:-h(?:\\s+|$))?+(\\S.*)", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern VARIABLE = Pattern.compile("\\$(\\w+)");
    private static final Pattern NUMBER = Pattern.compile("[0-9]+");
    private static final Pattern LENGTH = Pattern.compile("[0-9]{1,9}");

    private final Document document;
    private final List<Clickable> clickables;

    private L2Html(Document document) {
        this.document = document;
        final List<Element> elements = clickableElements(document);
        final List<Clickable> found = new ArrayList<>(elements.size());
        for (int i = 0; i < elements.size(); i++) {
            found.add(clickable(i, elements.get(i)));
        }
        this.clickables = List.copyOf(found);
    }

    public static L2Html parse(String page) {
        final String html = closeComments(RAW_TEXT_TAG.matcher(page).replaceAll("<unknown-"));
        final Document document =
                Parser.htmlParser().tagSet(clientTags()).setTrackPosition(true).parseInput(html, "");
        document.outputSettings().prettyPrint(false);
        takeCaptions(document, html);
        return new L2Html(document);
    }

    /**
     * The content of the page's body with nothing but {@link #SAFELIST} in it. The client's void tags get an end tag here:
     * any other html parser would put the rest of the page inside them.
     */
    public static String clean(String html) {
        final Element body = new Cleaner(SAFELIST).clean(parse(html).document).body();
        CLIENT_VOID_TAGS.forEach(name -> body.select(name).forEach(element -> element.tag(new Tag(name))));
        return body.html();
    }

    public List<Clickable> clickables() {
        return clickables;
    }

    /**
     * @param clickable one of {@link #clickables()}
     * @param values input values keyed by variable name, without the {@code $}
     */
    public BypassResult bypassOf(Clickable clickable, Map<String, String> values) {
        if (clickable.bypass() == null) {
            return BypassResult.Refusal.NOT_A_BYPASS;
        }
        for (String variable : clickable.variables()) {
            final String value = values.get(variable);
            if ((value == null) || value.isBlank()) {
                return BypassResult.Refusal.INPUT_REQUIRED;
            }
            if (!accepts(variable, value)) {
                return BypassResult.Refusal.INPUT_INVALID;
            }
        }
        return new BypassResult.Filled(VARIABLE.matcher(clickable.bypass())
                .replaceAll(variable -> Matcher.quoteReplacement(values.get(variable.group(1)))));
    }

    /**
     * For a reader outside the server: clickables carry their number in {@code data-click}; actions are removed, and
     * comments too, as they may hold commented out actions.
     */
    public String withClickIds() {
        final Document page = document.clone();
        // A page shows texts of other players: an id already in it would send the reader's click elsewhere.
        page.select("[" + CLICK_ID + "]").removeAttr(CLICK_ID);
        final List<Element> elements = clickableElements(page);
        for (int i = 0; i < elements.size(); i++) {
            elements.get(i).attr(CLICK_ID, String.valueOf(i));
        }
        page.select("[" + ACTION + "]").removeAttr(ACTION);
        page.nodeStream(Comment.class).toList().forEach(Node::remove);
        return page.outerHtml();
    }

    /** A comment without an end hides the rest of the page. */
    private static String closeComments(String html) {
        final int lastEnd = html.lastIndexOf("-->") + 1;
        return html.substring(0, lastEnd) + html.substring(lastEnd).replace("<!--", "");
    }

    private static TagSet clientTags() {
        final TagSet tags = TagSet.Html();
        for (String name : CLIENT_VOID_TAGS) {
            tags.add(new Tag(name).set(Tag.Void));
        }
        return tags.add(new Tag("fstring"));
    }

    /**
     * The client has {@code <button value="Buy">}, never closed, and {@code <button>Buy</button>} in NPC dialogs. Both
     * are parsed as void, so the second form gets its caption back here.
     */
    private static void takeCaptions(Document document, String html) {
        final Matcher buttonTag = BUTTON_TAG.matcher(html);
        for (Element button : document.select("button:not([value])")) {
            final int captionStart = button.sourceRange().endPos();
            if (!buttonTag.find(captionStart) || buttonTag.group(1).isEmpty()) {
                continue;
            }
            final int captionEnd = buttonTag.start();
            button.tag(new Tag(BUTTON));
            Node next = button.nextSibling();
            while ((next != null) && isBetween(next, captionStart, captionEnd)) {
                button.appendChild(next);
                next = button.nextSibling();
            }
        }
    }

    private static boolean isBetween(Node node, int start, int end) {
        final int position = node.sourceRange().startPos();
        return (position >= start) && (position < end);
    }

    private static List<Element> clickableElements(Document document) {
        return document.select("a[action], button[action]").stream()
                .filter(element -> !element.attr(ACTION).isBlank())
                .toList();
    }

    private static Clickable clickable(int number, Element element) {
        final String value = element.attr("value");
        final String label = (value.isBlank() ? element.text() : value).strip();
        final Matcher matcher = BYPASS.matcher(element.attr(ACTION));
        final String bypass = matcher.matches() ? matcher.group(1) : null;
        final List<String> variables = (bypass == null)
                ? List.of()
                : VARIABLE.matcher(bypass)
                        .results()
                        .map(variable -> variable.group(1))
                        .distinct()
                        .toList();
        return new Clickable(number, label.isEmpty() ? null : label, bypass, variables);
    }

    private boolean accepts(String variable, String value) {
        if (value.chars().anyMatch(Character::isISOControl)) {
            return false;
        }
        final Element input = document.select("edit, multiedit, combobox").stream()
                .filter(element -> element.attr("var").equals(variable))
                .findFirst()
                .orElse(null);
        if (input == null) {
            return true;
        }
        if (input.nameIs("combobox")) {
            return Arrays.asList(input.attr("list").split(";")).contains(value);
        }
        if (input.attr("type").equalsIgnoreCase("number")
                && !NUMBER.matcher(value).matches()) {
            return false;
        }
        final String length = input.attr("length");
        return !LENGTH.matcher(length).matches() || (value.length() <= Integer.parseInt(length));
    }

    private static final class DialogSafelist extends Safelist {
        private static final Set<String> TEXTURES = Set.of("src", "back", "fore", "background");
        /**
         * A client texture name, never a URL an app would load. The trailing slash is for
         * {@code <img src=L2UI.SquareGray/>}, where the unquoted value takes it in.
         */
        private static final Pattern TEXTURE = Pattern.compile("[\\w.-]*/?");

        private DialogSafelist() {
            addTags("center", "table", "tr", "td", "font", "br", "br1", "img", "a", BUTTON, "edit", "multiedit");
            addTags("combobox", "fstring", "b", "i", "u");
            addAttributes(":all", "width", "height", "align", "valign", "color", "bgcolor", "background");
            addAttributes("table", "border", "cellpadding", "cellspacing");
            addAttributes("td", "colspan", "rowspan", "fixwidth", "fixheight");
            addAttributes("font", "name", "size");
            addAttributes("img", "src");
            addAttributes("a", CLICK_ID, "msg");
            addAttributes(BUTTON, CLICK_ID, "msg", "value", "icon", "back", "fore");
            addAttributes("edit", "var", "type", "length", "value");
            addAttributes("multiedit", "var", "length", "value");
            addAttributes("combobox", "var", "list");
        }

        @Override
        public boolean isSafeAttribute(String tagName, Element element, Attribute attribute) {
            return super.isSafeAttribute(tagName, element, attribute)
                    && (!TEXTURES.contains(attribute.getKey())
                            || TEXTURE.matcher(attribute.getValue()).matches());
        }
    }
}
