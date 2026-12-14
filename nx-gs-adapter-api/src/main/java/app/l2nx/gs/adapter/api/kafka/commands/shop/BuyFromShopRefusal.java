package app.l2nx.gs.adapter.api.kafka.commands.shop;

import app.l2nx.gs.adapter.api.domain.fee.Fee;

/** Keys of a shop purchase refusal in {@code CommandProblem.extensions}; {@link #REASON} is a {@code ShopPurchaseRefusalReason} name. */
public final class BuyFromShopRefusal {

    private BuyFromShopRefusal() {}

    public static final String REASON = "reason";

    /** With {@code INSUFFICIENT_FEE}: the fee the purchase requires, a {@link Fee} object. */
    public static final String APP_FEE = "appFee";

    /** With {@code GAME_FEE_REQUIRED}: the game tax the purchase requires, a {@link Fee} object. */
    public static final String GAME_FEE = "gameFee";
}
