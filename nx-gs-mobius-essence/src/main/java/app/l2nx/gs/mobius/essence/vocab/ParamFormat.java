package app.l2nx.gs.mobius.essence.vocab;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * Canonical param value formatting: decimal integers, decimals with {@code .} and no trailing zeros, booleans
 * {@code true}/{@code false}, lists comma-separated. A blank or unparsable engine value never becomes a key.
 */
public final class ParamFormat {

    private ParamFormat() {}

    public static void copyNumber(Map<String, String> raw, String rawKey, Map<String, String> out, String key) {
        final Double value = parseNumber(raw.get(rawKey));
        if (value != null) {
            out.put(key, number(value));
        }
    }

    public static void copyBool(Map<String, String> raw, String rawKey, Map<String, String> out, String key) {
        final Boolean value = parseBool(raw.get(rawKey));
        if (value != null) {
            out.put(key, value.toString());
        }
    }

    public static void copyMsAsSec(Map<String, String> raw, String rawKey, Map<String, String> out, String key) {
        final Double value = parseNumber(raw.get(rawKey));
        if (value != null) {
            out.put(key, number(value / 1000d));
        }
    }

    /** Engine {@code a;b;c} or {@code a,b,c} (trailing separator tolerated) to {@code a,b,c}. */
    public static void copyList(Map<String, String> raw, String rawKey, Map<String, String> out, String key) {
        final List<String> parts = split(raw.get(rawKey));
        if (!parts.isEmpty()) {
            out.put(key, String.join(",", parts));
        }
    }

    public static List<String> split(@Nullable String value) {
        final List<String> parts = new ArrayList<>();
        if (value == null) {
            return parts;
        }
        for (String part : value.split("[;,]")) {
            if (!part.isBlank()) {
                parts.add(part.trim());
            }
        }
        return parts;
    }

    public static String number(double value) {
        if (value == Math.rint(value) && !Double.isInfinite(value) && Math.abs(value) < 1e15) {
            return Long.toString((long) value);
        }
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    public static @Nullable Double parseNumber(@Nullable String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Double.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static @Nullable Integer parseInt(@Nullable String value) {
        final Double number = parseNumber(value);
        return number == null || number != Math.rint(number) ? null : number.intValue();
    }

    public static @Nullable Boolean parseBool(@Nullable String value) {
        if (value == null) {
            return null;
        }
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "true", "1" -> Boolean.TRUE;
            case "false", "0" -> Boolean.FALSE;
            default -> null;
        };
    }
}
