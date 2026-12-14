package app.l2nx.gs.adapter.api.kafka.commands.item.enchant;

import app.l2nx.gs.adapter.api.domain.fee.Fee;

/** Keys of an enchant refusal in {@code CommandProblem.extensions}; {@link #REASON} is an {@code EnchantItemRefusalReason} name. */
public final class EnchantItemRefusal {

    private EnchantItemRefusal() {}

    public static final String REASON = "reason";

    /** With {@code INSUFFICIENT_FEE}: the app's attempt fee the command asked for, a {@link Fee} object. */
    public static final String APP_FEE = "appFee";
}
