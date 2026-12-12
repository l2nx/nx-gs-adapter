package app.l2nx.gs.adapter.api.kafka.commands.item.attribute;

/**
 * Keys of an attribute enchant refusal in {@code CommandProblem.extensions}; {@link #REASON} is an
 * {@code EnchantItemAttributeRefusalReason} name.
 */
public final class EnchantItemAttributeRefusal {

    private EnchantItemAttributeRefusal() {}

    public static final String REASON = "reason";

    /** With {@code INSUFFICIENT_FEE}: the item of the attempt fee. */
    public static final String ITEM_TEMPLATE_ID = "itemTemplateId";

    /** With {@code INSUFFICIENT_FEE}: how many of that item one attempt costs. */
    public static final String ITEM_TEMPLATE_COUNT = "itemTemplateCount";
}
