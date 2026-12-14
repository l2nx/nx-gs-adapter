package app.l2nx.gs.adapter.api.kafka.commands.shop.model;

import app.l2nx.gs.adapter.api.kafka.commands.shop.BuyFromShopRefusal;

/**
 * Wire value of {@link BuyFromShopRefusal#REASON} is the constant name. Every refusal comes before anything is spent.
 *
 * <table>
 *   <caption>Status per reason</caption>
 *   <tr><th>CommandStatus</th><th>Reasons</th></tr>
 *   <tr><td>{@code NOT_FOUND}</td><td>{@link #SHOP_NOT_FOUND}, {@link #ENTRY_NOT_FOUND}</td></tr>
 *   <tr><td>{@code VALIDATION_FAILED}</td><td>{@link #COUNT_TOO_LARGE}</td></tr>
 *   <tr><td>{@code FORBIDDEN}</td><td>{@link #CHARACTER_BANNED}, {@link #CHARACTER_JAILED},
 *       {@link #NEGATIVE_REPUTATION}, {@link #TRANSACTIONS_FORBIDDEN}, {@link #ITEM_LOCKED}</td></tr>
 *   <tr><td>{@code INVALID_STATE}</td><td>every other reason</td></tr>
 * </table>
 */
public enum ShopPurchaseRefusalReason {
    /** Embedded host only. */
    CHARACTER_ONLINE,

    /** Embedded host only. */
    RECENTLY_LOGGED_OUT,

    /** Embedded host only. */
    LOGIN_IN_PROGRESS,

    /** Embedded host only. */
    CHARACTER_IN_APP_SESSION,

    /** Headless host only. */
    NO_HEADLESS_SESSION,

    /** Headless host: a trade or a store of the character is open, so the client cannot open the shop. */
    STORE_OR_TRADE_OPEN,

    /** Headless host only. */
    ACTIONS_DISABLED,

    /** No such shop on the host; on a headless host also a shop no opener the client can reach. */
    SHOP_NOT_FOUND,

    ENTRY_NOT_FOUND,

    /** The live ingredients of the entry differ from {@code expectedIngredients}. */
    PRICE_CHANGED,

    /** The required fee exceeds {@code acceptedAppFee}; a {@code null} accepts no fee. */
    INSUFFICIENT_FEE,

    /** Consent to the game's tax is missing or below it; the tax is under {@link BuyFromShopRefusal#GAME_FEE}. */
    GAME_FEE_REQUIRED,

    NOT_ENOUGH_ADENA,

    NOT_ENOUGH_ITEMS,

    STOCK_EXHAUSTED,

    /** A per-character, per-clan or per-account limit of the entry. */
    LIMIT_REACHED,

    /** The products do not fit; weight is not checked. */
    INVENTORY_FULL,

    STACK_LIMIT,

    /** The total overflows the engine's arithmetic. */
    COUNT_TOO_LARGE,

    CHARACTER_BANNED,

    CHARACTER_JAILED,

    NEGATIVE_REPUTATION,

    TRANSACTIONS_FORBIDDEN,

    /** A paid item is locked; relaxed only by {@code ownerVerified} as the rail allows. */
    ITEM_LOCKED
}
