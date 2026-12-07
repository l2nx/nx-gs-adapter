package app.l2nx.gs.mobius.essence.client;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

final class ClientText {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\$s(\\d+)");
    private static final Pattern PERCENT_RUN = Pattern.compile("%{2,}");

    private ClientText() {}

    /**
     * The client escapes a line break as the two characters {@code \n} and a percent sign as {@code %%}; stray
     * {@code %%%} occurs too, so any run collapses to one. Blank text and an explicit {@code none} are no text.
     */
    static @Nullable String render(@Nullable String raw) {
        if (raw == null || raw.isBlank() || isNone(raw)) {
            return null;
        }
        final String text =
                PERCENT_RUN.matcher(raw.replace("\\n", "\n")).replaceAll("%").strip();
        final String lines = text.indexOf('\n') < 0
                ? text
                : Arrays.stream(text.split("\n")).map(String::strip).collect(Collectors.joining("\n"));
        return lines.isBlank() ? null : lines;
    }

    static boolean isNone(String raw) {
        return "none".equalsIgnoreCase(raw.strip());
    }

    /**
     * A placeholder without a param stays verbatim: the data has typos such as {@code $s29} for {@code $s2}, and
     * guessing would invent text the client never shows.
     */
    static String substitute(String template, @Nullable String rawParams) {
        final List<String> params = rawParams == null || rawParams.isEmpty()
                ? List.of()
                : Arrays.stream(rawParams.split(";", -1)).map(String::strip).toList();
        final Matcher matcher = PLACEHOLDER.matcher(template);
        final StringBuilder out = new StringBuilder(template.length());
        while (matcher.find()) {
            final int index = Integer.parseInt(matcher.group(1)) - 1;
            final String value = index >= 0 && index < params.size() ? params.get(index) : matcher.group();
            matcher.appendReplacement(out, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(out);
        return out.toString();
    }
}
