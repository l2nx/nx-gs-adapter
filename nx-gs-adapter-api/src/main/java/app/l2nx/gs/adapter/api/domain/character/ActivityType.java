package app.l2nx.gs.adapter.api.domain.character;

/**
 * Closed set of character activities; the wire value is the constant name and a host never invents a token. A new
 * activity ships in an api release first, then the platform, then the host.
 */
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
    AUTO_MACRO
}
