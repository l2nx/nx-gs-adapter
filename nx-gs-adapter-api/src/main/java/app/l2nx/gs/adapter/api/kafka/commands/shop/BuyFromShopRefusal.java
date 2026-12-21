package app.l2nx.gs.adapter.api.kafka.commands.shop;

import app.l2nx.gs.adapter.api.domain.fee.Fee;

/**
 * Keys of a refusal of both shop commands in {@code CommandProblem.extensions}; {@link #REASON} is a
 * {@code ShopRefusalReason} name.
 */
public final class BuyFromShopRefusal {

    private BuyFromShopRefusal() {}

    public static final String REASON = "reason";

    /** With {@code INSUFFICIENT_FEE}: the fee the purchase requires, a list of {@link Fee}. */
    public static final String APP_FEE = "appFee";
}
