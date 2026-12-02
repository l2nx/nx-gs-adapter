package app.l2nx.gs.adapter.api.kafka.events.character.model;

/**
 * Why a presence session ended; required on every {@code online=false} event. The event's {@code source} and
 * {@code activity} say which session ended.
 */
public enum LogoutReason {
    LOGOUT,

    /** Involuntary connection loss: network drop, client crash. */
    DISCONNECT,

    /**
     * The client left while the character stays in the world in an offline activity: the game session ends and a new
     * session opens with that activity under a new id ({@code source = CLIENT}).
     */
    OFFLINE,

    /** Sent for every character still in the world at server shutdown. */
    SERVER_STOP,

    /** A client session reports a ban as this, not as {@link #DISCONNECT}. */
    BANNED,

    /** A client session reports a kick as this, not as {@link #DISCONNECT}. */
    KICKED,

    /** The player stopped a session placed without a client. */
    STOPPED,

    /** The plan of a session ran out, or a store's paid offline time did (reported by the host). */
    TIME_UP,

    /** The player logged in with a client, which ends the session before the live character loads. */
    CLIENT_LOGIN,

    /** The game stopped the placed character's action (moved off its spot, store closed by the game, could not resume). */
    INTERRUPTED,

    /** Stopped after a host restart before the restore reached the character. */
    STOPPED_BEFORE_RESTORE,

    RESTORE_FAILED,

    /** An offline store sold or bought everything, native or app alike. */
    SOLD_OUT,

    DAILY_LIMIT,

    INVENTORY_FULL,

    OVERWEIGHT,

    OUT_OF_BAIT,

    /** The chosen bait left the hand because the character's level left its range. */
    BAIT_LEVEL_MISMATCH,

    /** The rod left the hands: its conditions failed or it is gone. */
    NO_ROD
}
