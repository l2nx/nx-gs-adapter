package app.l2nx.gs.adapter.api.kafka.commands.character.autohunt.model;

import app.l2nx.gs.adapter.api.kafka.commands.character.autohunt.AutoHuntRefusal;

/**
 * Wire value of {@link AutoHuntRefusal#REASON} is the constant name. A game refusal a host recognises gets a constant
 * of its own; {@link #REFUSED_BY_GAME} is only the fallback.
 *
 * <table>
 *   <caption>Status per reason</caption>
 *   <tr><th>CommandStatus</th><th>Reasons</th></tr>
 *   <tr><td>{@code VALIDATION_FAILED}</td><td>{@link #SETTING_UNSUPPORTED}, {@link #SETTING_OUT_OF_RANGE}</td></tr>
 *   <tr><td>{@code INVALID_STATE}</td><td>every other reason</td></tr>
 * </table>
 */
public enum AutoHuntRefusalReason {
    /** No headless session (not in the world), or it ended before the game answered. */
    NO_HEADLESS_SESSION,

    CHARACTER_DEAD,

    /** {@link AutoHuntRefusal#FIELD} names the concept. */
    SETTING_UNSUPPORTED,

    /** {@link AutoHuntRefusal#FIELD} names the radius or limit. */
    SETTING_OUT_OF_RANGE,

    /** The game refused with a message the host maps to no reason; its text goes to {@code detail}. */
    REFUSED_BY_GAME
}
