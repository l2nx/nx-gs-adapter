package app.l2nx.gs.adapter.api.kafka.commands.item.enchant.model;

/** What a failed enchant attempt does to the item, as the engine decides it; the client's own wording. */
public enum EnchantFailureOutcome {
    /** The item is destroyed; its crystals, if it gives any, are among the items received. */
    DESTROY,

    /** The level drops to the reset level: {@code 0}, or a level the server's configuration saves. */
    RESET,

    /** The level drops by the engine's step. */
    DECREASE,

    RETAIN
}
