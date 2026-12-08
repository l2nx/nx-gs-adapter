package app.l2nx.gs.adapter.api.domain.clan.division;

import java.util.Objects;
import java.util.regex.Pattern;

/** A clan division code: UPPER_SNAKE, chosen by the host, the identifier in the snapshot and in commands. */
public final class ClanDivisionCode {

    private static final Pattern CODE = Pattern.compile("[A-Z][A-Z0-9_]*");

    private ClanDivisionCode() {}

    /** Returns {@code code} when valid; {@code owner} names the field in the message. */
    public static String require(String owner, String code) {
        Objects.requireNonNull(code, owner + " is required");
        if (!CODE.matcher(code).matches()) {
            throw new IllegalArgumentException(owner + " must be UPPER_SNAKE, got '" + code + "'");
        }
        return code;
    }
}
