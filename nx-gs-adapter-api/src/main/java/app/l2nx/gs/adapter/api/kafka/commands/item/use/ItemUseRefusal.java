package app.l2nx.gs.adapter.api.kafka.commands.item.use;

/**
 * Keys of a refusal of {@link SetItemEquippedCommand} and {@link UseItemCommand} in {@code CommandProblem.extensions};
 * {@link #REASON} is an {@code ItemUseRefusalReason} name.
 */
public final class ItemUseRefusal {

    private ItemUseRefusal() {}

    public static final String REASON = "reason";

    /** With {@code REUSE_DELAY}: milliseconds until the item can be used; absent when the host does not know. */
    public static final String REUSE_REMAINING_MS = "reuseRemainingMs";
}
