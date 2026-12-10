package app.l2nx.gs.adapter.api.kafka.commands.item.enchant;

/** Keys of an enchant refusal in {@code CommandProblem.extensions}; {@link #REASON} is an {@code EnchantItemRefusalReason} name. */
public final class EnchantItemRefusal {

    private EnchantItemRefusal() {}

    public static final String REASON = "reason";
}
