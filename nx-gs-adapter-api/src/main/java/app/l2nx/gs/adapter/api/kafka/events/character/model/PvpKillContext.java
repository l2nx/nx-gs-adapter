package app.l2nx.gs.adapter.api.kafka.events.character.model;

/**
 * Where a kill of a character by a character happened; closed, the wire value is the constant name. {@code null} on the
 * event: the source does not know.
 */
public enum PvpKillContext {
    OPEN_WORLD,

    SIEGE,

    OLYMPIAD,

    DUEL,

    PVP_ZONE,

    /** A server event: team vs team, capture the flag and the like. */
    EVENT
}
