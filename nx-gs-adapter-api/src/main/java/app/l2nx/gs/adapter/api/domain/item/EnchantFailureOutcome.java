package app.l2nx.gs.adapter.api.domain.item;

/** What a failed enchant attempt does to the item, as the engine decides it. */
public enum EnchantFailureOutcome {
    /** The item is destroyed; its crystals, if it gives any, are among the items received. */
    DESTROY,

    /** The level drops to the reset level: {@code 0}, or a level the server's configuration saves. */
    RESET,

    DECREASE,

    RETAIN
}
