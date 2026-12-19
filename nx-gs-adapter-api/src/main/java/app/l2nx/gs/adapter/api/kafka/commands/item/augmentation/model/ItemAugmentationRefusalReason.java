package app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.model;

import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.ItemAugmentationRefusal;

/**
 * Every refusal comes before anything is spent. A missing character is {@code NOT_FOUND} without a reason, a passed
 * deadline {@code COMMAND_EXPIRED}; a restoring host may reject with {@code INVALID_STATE} and a code outside this enum
 * ({@code RESTORE_IN_PROGRESS}), retryable. The check command answers a misfit pair with empty entries, never a refusal.
 *
 * <table>
 *   <caption>Status per reason</caption>
 *   <tr><th>CommandStatus</th><th>Reasons</th></tr>
 *   <tr><td>{@code NOT_FOUND}</td><td>{@link #ITEM_NOT_FOUND}, {@link #MATERIAL_NOT_FOUND}</td></tr>
 *   <tr><td>{@code FORBIDDEN}</td><td>{@link #ITEM_LOCKED}, {@link #CHARACTER_BANNED}, {@link #CHARACTER_JAILED}</td></tr>
 *   <tr><td>{@code INTERNAL_ERROR}</td><td>{@link #OUTCOME_UNKNOWN}</td></tr>
 *   <tr><td>{@code INVALID_STATE}</td><td>every other reason</td></tr>
 * </table>
 */
public enum ItemAugmentationRefusalReason {
    /** No item with that id, or its template is not the one the command names. */
    ITEM_NOT_FOUND,

    /** The life stone: no stack with that id, a different template than named, or not a life stone. */
    MATERIAL_NOT_FOUND,

    NOT_ENOUGH_MATERIALS,

    /**
     * The engine's pre-roll check refuses the pair (grade, item kind, character level, shadow or time-limited item), or
     * its draw yields no option.
     */
    LIFE_STONE_NOT_APPLICABLE,

    /** A build without the browse mode refuses a roll on an augmented item. */
    ALREADY_AUGMENTED,

    /**
     * The engine charges a {@code gameFee} for the roll and {@code acceptedGameFee} is absent, names another item
     * template or a lower count; the required fee rides under {@link ItemAugmentationRefusal#GAME_FEE}.
     */
    GAME_FEE_REQUIRED,

    /**
     * The character cannot pay the roll's {@code appFee} (under {@link ItemAugmentationRefusal#APP_FEE}) or
     * {@code gameFee} (under {@link ItemAugmentationRefusal#GAME_FEE}) on top of what the roll spends of that item.
     */
    INSUFFICIENT_FEE,

    /** The apply: no valid candidate of the character, or one other than the command's {@code candidate}. */
    CANDIDATE_CHANGED,

    /** Embedded host: in the game with a client of a protocol other than 557. */
    CHARACTER_ONLINE,

    /** Headless host: no headless session, or it ended before the request reached the game. */
    NO_HEADLESS_SESSION,

    /** Not emitted on protocol 557, where a store or a trade is {@link #CHARACTER_BUSY}. */
    STORE_OR_TRADE_OPEN,

    /** The character cannot act: it sits, or logged out dead or with a stun, sleep or paralysis restored with it. */
    ACTIONS_DISABLED,

    /** A device-bound item lock, and the command is not owner-verified. */
    ITEM_LOCKED,

    /**
     * Embedded host only: item augmentation is off, or a roll meets a roll fee whose item the host does not know or
     * that is not stackable.
     */
    FEATURE_DISABLED,

    CHARACTER_BANNED,

    CHARACTER_JAILED,

    /**
     * The character trades (a store or an exchange, in the game or offline) or fishes (in the game or
     * in an app session), its own augmentation window holds a candidate, or another command holds it.
     */
    CHARACTER_BUSY,

    /** A problem only, final: the outcome cannot be determined, so the command is never sent again. */
    OUTCOME_UNKNOWN
}
