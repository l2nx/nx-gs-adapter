package app.l2nx.gs.adapter.api.domain.world;

public enum KillerType {

    /** A character; a kill by its pet or summon counts for the owner. */
    CHARACTER,

    /** Any NPC; raid or epic boss status comes from the NPC template the event names. */
    NPC,

    /** The victim itself: its own skill (a self-destruct), a fall, the environment. */
    SELF
}
