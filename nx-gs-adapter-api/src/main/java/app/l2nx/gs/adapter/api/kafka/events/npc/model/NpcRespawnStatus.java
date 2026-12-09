package app.l2nx.gs.adapter.api.kafka.events.npc.model;

/** Respawn state of a tracked NPC; closed, the wire value is the constant name. */
public enum NpcRespawnStatus {
    ALIVE,

    /** A consumer that does not model combat reads it as {@link #ALIVE}. */
    IN_COMBAT,

    DEAD
}
