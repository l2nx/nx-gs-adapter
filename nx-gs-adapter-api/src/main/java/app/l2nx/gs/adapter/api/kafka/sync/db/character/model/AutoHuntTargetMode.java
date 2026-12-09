package app.l2nx.gs.adapter.api.kafka.sync.db.character.model;

public enum AutoHuntTargetMode {
    ANY,

    MONSTER,

    CHARACTER,

    NPC,

    /** Only who attacks the character. */
    COUNTERATTACK
}
