package app.l2nx.gs.adapter.api.domain.character;

import java.util.Collection;
import org.jspecify.annotations.Nullable;

/** Closed set of character activities; the wire value is the constant name and a host never invents a token. */
public enum ActivityType {

    /** Fishing by a character with a client attached. */
    FISHING,

    /** Fishing as an app session, without a client. */
    OFFLINE_FISHING,

    /** A private store of a character with a client attached. */
    TRADE,

    /** A private store running without a client: left by a disconnected client, or opened as an app session. */
    OFFLINE_TRADE,

    /**
     * The character picks targets and attacks by itself: the official auto play, or a build's server-side autofarm.
     * Macros run inside the official auto play count here, not as {@link #AUTO_MACRO}.
     */
    AUTO_HUNT,

    /** {@link #AUTO_HUNT} kept running after the client left. */
    OFFLINE_AUTO_HUNT,

    /** A macro run in a cycle, without target picking of its own. */
    AUTO_MACRO;

    private static final ActivityType[] PRECEDENCE = {
        OFFLINE_TRADE, OFFLINE_FISHING, OFFLINE_AUTO_HUNT, AUTO_HUNT, FISHING, TRADE, AUTO_MACRO
    };

    /**
     * The one activity a character running several at once is attributed to: {@code OFFLINE_TRADE > OFFLINE_FISHING >
     * OFFLINE_AUTO_HUNT > AUTO_HUNT > FISHING > TRADE > AUTO_MACRO}; {@code null} for an empty set. A new constant must
     * join this precedence.
     */
    public static @Nullable ActivityType primaryOf(Collection<ActivityType> running) {
        for (ActivityType type : PRECEDENCE) {
            if (running.contains(type)) {
                return type;
            }
        }
        return null;
    }
}
