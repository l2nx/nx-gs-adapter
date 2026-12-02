package app.l2nx.gs.adapter.api.kafka.sync.runtime.character.model;

/**
 * What a character's AI is doing now: the engine AI intention, the same set on both game lines. Independent of the
 * activity: a fishing character is typically {@link #IDLE}.
 */
public enum Intention {
    IDLE,

    /** Passive ready state, reacting to events. */
    ACTIVE,

    SIT,

    ATTACK,

    CAST,

    MOVE_TO,

    FOLLOW,

    PICK_UP,

    INTERACT
}
