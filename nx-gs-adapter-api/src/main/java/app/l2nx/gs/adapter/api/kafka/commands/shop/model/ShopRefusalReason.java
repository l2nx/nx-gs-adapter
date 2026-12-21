package app.l2nx.gs.adapter.api.kafka.commands.shop.model;

/**
 * Every reason but {@link #OUTCOME_UNKNOWN} means that nothing was spent. Status: {@code NOT_FOUND} for
 * {@link #NPC_NOT_FOUND}; {@code FORBIDDEN} for {@link #NPC_NOT_ALLOWED}, {@link #CHARACTER_BANNED},
 * {@link #ACTION_NOT_ALLOWED}; {@code VALIDATION_FAILED} for {@link #INPUT_REQUIRED}, {@link #INPUT_INVALID};
 * {@code INTERNAL_ERROR} for {@link #OUTCOME_UNKNOWN}; {@code INVALID_STATE} for the rest.
 */
public enum ShopRefusalReason {
    /** Shops from the app are off, or the Community Board opener is. */
    FEATURE_DISABLED,

    NPC_NOT_ALLOWED,

    NPC_NOT_FOUND,

    /** The character is in the game and not next to the NPC. */
    TOO_FAR,

    /** In the game with a client whose packets the host cannot play. */
    CHARACTER_ONLINE,

    /** A store, a trade, fishing or another command. */
    CHARACTER_BUSY,

    /** The character cannot act: dead, stunned. */
    ACTIONS_DISABLED,

    CHARACTER_BANNED,

    /** The host does not allow that click from the app. */
    ACTION_NOT_ALLOWED,

    /** The path no longer matches the dialogs of the server, or a click opened nothing. */
    WINDOW_CHANGED,

    INPUT_REQUIRED,

    INPUT_INVALID,

    /** The shop or the entry differs from what the player saw. */
    PRICE_CHANGED,

    NOT_ENOUGH_ITEMS,

    /** The price and the app fee together are not there. */
    INSUFFICIENT_FEE,

    STOCK_EXHAUSTED,

    LIMIT_REACHED,

    INVENTORY_FULL,

    /** Final: the purchase may have happened and no outcome is known, so the command is never sent or run again. */
    OUTCOME_UNKNOWN
}
