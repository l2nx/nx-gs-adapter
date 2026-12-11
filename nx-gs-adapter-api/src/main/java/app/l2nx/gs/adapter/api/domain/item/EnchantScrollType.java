package app.l2nx.gs.adapter.api.domain.item;

/**
 * A chance bonus or a random step is not a type; a scroll family outside these is a new constant.
 */
public enum EnchantScrollType {
    REGULAR,

    /** The scrolls the game names blessed, including one that decreases instead of resetting on failure. */
    BLESSED,

    /** The scrolls that keep the level on failure. */
    SAFE,

    /** The scrolls whose success lowers the enchant level by one. */
    CURSED
}
