package app.l2nx.gs.adapter.api.kafka.events.character.model;

/** Who killed a character; closed, the wire value is the constant name. */
public enum KillerType {

    /** Another character; a kill by its pet or summon counts for the owner. */
    CHARACTER,

    /** Any NPC; whether it is a raid or epic boss a consumer resolves from the NPC template of {@code killerNpcId}. */
    NPC,

    /** The character itself: its own skill, a fall, the environment. */
    SELF
}
