package app.l2nx.gs.adapter.api.kafka.events.character.model;

/**
 * How the server counted a kill of a character by a character; closed, the wire value is the constant name. {@code null}
 * on the event: the kill was not counted (olympiad, duel, siege, PvP zone, cursed weapon, other rules) or is unknown.
 */
public enum PvpKillType {

    /** The victim was flagged, at clan war, or had negative reputation. */
    PVP,

    /** The victim had no flag and non-negative reputation. */
    PK
}
