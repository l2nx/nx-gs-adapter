package app.l2nx.gs.adapter.api.kafka.commands.clan.division.model;

import app.l2nx.gs.adapter.api.kafka.commands.clan.division.ClanDivisionRefusal;

/**
 * Wire value of {@link ClanDivisionRefusal#REASON} is the constant name; no player-facing text. A missing clan is
 * {@code NOT_FOUND} without a reason, a passed deadline {@code COMMAND_EXPIRED}.
 *
 * <table>
 *   <caption>Status per reason</caption>
 *   <tr><th>CommandStatus</th><th>Reasons</th></tr>
 *   <tr><td>{@code VALIDATION_FAILED}</td><td>{@link #UNKNOWN_DIVISION}, {@link #UNKNOWN_PART}</td></tr>
 * </table>
 */
public enum ClanDivisionRefusalReason {
    /** A division code this server does not have. */
    UNKNOWN_DIVISION,

    /** The division has no part with that key on this server. */
    UNKNOWN_PART
}
