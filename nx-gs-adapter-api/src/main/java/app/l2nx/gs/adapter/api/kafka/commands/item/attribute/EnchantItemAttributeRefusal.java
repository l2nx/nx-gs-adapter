package app.l2nx.gs.adapter.api.kafka.commands.item.attribute;

import app.l2nx.gs.adapter.api.domain.fee.Fee;

/**
 * Keys of an attribute enchant refusal in {@code CommandProblem.extensions}; {@link #REASON} is an
 * {@code EnchantItemAttributeRefusalReason} name.
 */
public final class EnchantItemAttributeRefusal {

    private EnchantItemAttributeRefusal() {}

    public static final String REASON = "reason";

    /** With {@code INSUFFICIENT_FEE}: the app's fee of one attempt, a {@link Fee} object. */
    public static final String APP_FEE = "appFee";
}
