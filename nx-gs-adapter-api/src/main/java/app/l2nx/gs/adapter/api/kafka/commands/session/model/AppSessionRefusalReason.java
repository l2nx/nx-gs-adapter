package app.l2nx.gs.adapter.api.kafka.commands.session.model;

import app.l2nx.gs.adapter.api.kafka.commands.session.AppSessionRefusal;

/**
 * Stable {@code extensions.reason} of a refused app-session command; the wire value is the constant name. Extras travel
 * under the keys of {@link AppSessionRefusal}.
 *
 * <p>{@code CommandStatus} per reason: {@code VALIDATION_FAILED} for {@link #INVALID_ROD}, {@link #INVALID_BAIT},
 * {@link #BAIT_LEVEL_MISMATCH}, {@link #INVALID_DURATION}, {@link #INVALID_FISHING_SHOT},
 * {@link #FISHING_SHOT_GRADE_MISMATCH}, {@link #INVALID_SEALED_CREDENTIAL}; {@code FORBIDDEN} for
 * {@link #CHARACTER_BANNED}, {@link #CHARACTER_JAILED}, {@link #INVALID_CREDENTIALS}, {@link #ACCOUNT_OWNED_BY_OTHER};
 * {@code INVALID_STATE} for every other reason.</p>
 */
public enum AppSessionRefusalReason {

    /** Carries {@code retryAt}. */
    RECENTLY_LOGGED_OUT,

    /** Carries {@code retryAt}. */
    COOLDOWN,

    CHARACTER_ONLINE,

    DEAD,

    NEGATIVE_REPUTATION,

    CHARACTER_JAILED,

    CHARACTER_BANNED,

    /** The character logged out where a session may not start (olympiad, event, instance, siege). */
    UNSAFE_LOGOUT_LOCATION,

    /** The character runs a private store. */
    IN_TRADE,

    NO_ROD,

    /** The chosen bait is missing or its count is zero. */
    NO_BAIT,

    INVALID_ROD,

    INVALID_BAIT,

    BAIT_LEVEL_MISMATCH,

    NO_FISHING_EXPERTISE,

    /** The chosen fishing shot is missing or its count is zero. */
    NO_FISHING_SHOT,

    INVALID_FISHING_SHOT,

    FISHING_SHOT_GRADE_MISMATCH,

    /** May carry {@code retryAt}: the moment the daily allowance resets; absent when the host does not know it. */
    DAILY_LIMIT,

    RESTART_SOON,

    INVALID_DURATION,

    FEATURE_DISABLED,

    NO_FREE_SPOT,

    /** Carries {@code scope}. */
    ALREADY_ACTIVE,

    /** No free slot for the first result of the action. Carries {@code requiredSlots} and {@code freeSlots}. */
    INVENTORY_FULL,

    /** Carries {@code requiredWeight} and {@code freeWeight}. */
    OVERWEIGHT,

    /** The game account refused the password; the app drops the stored credential. */
    INVALID_CREDENTIALS,

    INVALID_SEALED_CREDENTIAL,

    ACCOUNT_IN_GAME,

    /** The game server refused the logout; the session goes on. */
    IN_COMBAT,

    /** The password is right, but the platform holds the game account as another user's. */
    ACCOUNT_OWNED_BY_OTHER
}
