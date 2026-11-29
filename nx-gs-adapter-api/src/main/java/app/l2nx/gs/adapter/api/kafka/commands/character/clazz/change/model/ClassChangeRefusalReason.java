package app.l2nx.gs.adapter.api.kafka.commands.character.clazz.change.model;

import app.l2nx.gs.adapter.api.kafka.commands.character.clazz.change.ClassChangeRefusal;

/**
 * Wire value of {@link ClassChangeRefusal#REASON} is the constant name; no player-facing text. A missing character is
 * {@code NOT_FOUND} without a reason, a passed deadline {@code COMMAND_EXPIRED}.
 *
 * <table>
 *   <caption>Status per reason</caption>
 *   <tr><th>CommandStatus</th><th>Reasons</th></tr>
 *   <tr><td>{@code VALIDATION_FAILED}</td><td>{@link #CLASS_NOT_OWNED}</td></tr>
 *   <tr><td>{@code FORBIDDEN}</td><td>{@link #CHARACTER_BANNED}, {@link #CHARACTER_JAILED}</td></tr>
 *   <tr><td>{@code INVALID_STATE}</td><td>every other reason</td></tr>
 * </table>
 */
public enum ClassChangeRefusalReason {
    FEATURE_DISABLED,

    /** In the world with a client, or in an app session (running or waiting for its restore). */
    CHARACTER_ONLINE,

    CHARACTER_BANNED,

    CHARACTER_JAILED,

    DEAD,

    /** Neither the character's base class nor one of its subclasses. */
    CLASS_NOT_OWNED,

    ALREADY_ACTIVE,

    /** Checked at the character's stored logout location. */
    NOT_IN_PEACE_ZONE
}
