package app.l2nx.gs.adapter.api.kafka.commands.item.enchant.model;

/**
 * Family of an enchant scroll. A chance bonus or a random step is not a type; a scroll family outside these three is
 * a new constant (api, platform, host order).
 */
public enum EnchantScrollType {
    REGULAR,

    /** The scrolls the game names blessed, including one that decreases instead of resetting on failure. */
    BLESSED,

    /** The scrolls that keep the level on failure. */
    SAFE
}
