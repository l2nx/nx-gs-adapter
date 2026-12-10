package app.l2nx.gs.adapter.api.kafka.commands.item.enchant;

/**
 * Keys an enchant refusal puts in {@code CommandProblem.extensions}; {@link #REASON} holds an
 * {@code EnchantItemRefusalReason} name.
 */
public final class EnchantItemRefusal {

    private EnchantItemRefusal() {}

    public static final String REASON = "reason";
}
