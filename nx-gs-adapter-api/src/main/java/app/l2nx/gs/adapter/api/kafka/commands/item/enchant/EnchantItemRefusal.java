package app.l2nx.gs.adapter.api.kafka.commands.item.enchant;

/** Keys of an enchant refusal in {@code CommandProblem.extensions}; {@link #REASON} is an {@code EnchantItemRefusalReason} name. */
public final class EnchantItemRefusal {

    private EnchantItemRefusal() {}

    public static final String REASON = "reason";

    /** With {@code INSUFFICIENT_FEE}: the item of the attempt fee the command asked for. */
    public static final String ITEM_TEMPLATE_ID = "itemTemplateId";

    /** With {@code INSUFFICIENT_FEE}: how many of that item the attempt fee is. */
    public static final String ITEM_TEMPLATE_COUNT = "itemTemplateCount";
}
