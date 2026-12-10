package app.l2nx.gs.adapter.api.kafka.commands.character.teleport.model;

import app.l2nx.gs.adapter.api.kafka.commands.character.teleport.TeleportRefusal;

/**
 * Wire value of {@link TeleportRefusal#REASON} is the constant name; no player-facing text. A missing character is
 * {@code NOT_FOUND} without a reason, a passed deadline {@code COMMAND_EXPIRED}.
 *
 * <table>
 *   <caption>Status per reason</caption>
 *   <tr><th>CommandStatus</th><th>Reasons</th></tr>
 *   <tr><td>{@code VALIDATION_FAILED}</td><td>{@link #DESTINATION_UNSUPPORTED}</td></tr>
 *   <tr><td>{@code FORBIDDEN}</td><td>{@link #CHARACTER_BANNED}, {@link #CHARACTER_JAILED}</td></tr>
 *   <tr><td>{@code INVALID_STATE}</td><td>every other reason</td></tr>
 * </table>
 */
public enum TeleportRefusalReason {
    CHARACTER_BANNED,

    CHARACTER_JAILED,

    /** No headless session (not in the world), or it ended before the teleport finished (disconnect, drain, fence). */
    NO_HEADLESS_SESSION,

    /** The host does not support {@code destination.type}, an unknown token included. */
    DESTINATION_UNSUPPORTED,

    /** No destination with that identity (e.g. a point deleted in the game); the character exists. */
    DESTINATION_NOT_FOUND,

    NO_TELEPORT_ITEM,

    IN_COMBAT,

    CHARACTER_DEAD,

    /** A state of the character forbids it: siege, duel, olympiad, flying, paralysed, in water. */
    RESTRICTED_STATE,

    /** The place forbids it: a zone without teleports, a timed hunting zone, a vehicle. */
    RESTRICTED_ZONE,

    /** Another teleport of this character is still pending; that one goes on. */
    TELEPORT_IN_PROGRESS,

    CAST_CANCELLED,

    /** The cast broke without a cancel command: the game interrupted it, or the player's own action did. */
    CAST_INTERRUPTED
}
