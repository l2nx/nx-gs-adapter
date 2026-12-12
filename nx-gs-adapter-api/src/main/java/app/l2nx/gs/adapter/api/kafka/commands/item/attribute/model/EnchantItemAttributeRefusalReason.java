package app.l2nx.gs.adapter.api.kafka.commands.item.attribute.model;

import app.l2nx.gs.adapter.api.kafka.commands.item.attribute.EnchantItemAttributeRefusal;

/**
 * Wire value of {@link EnchantItemAttributeRefusal#REASON} is the constant name. A missing character is
 * {@code NOT_FOUND} without a reason, a passed deadline {@code COMMAND_EXPIRED}; the check command answers a misfit
 * pair or a missing item with empty entries, never a refusal.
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
public enum EnchantItemAttributeRefusalReason {
    /** No item with that id, or its template is not the one the command names. */
    ITEM_NOT_FOUND,

    /** No stone with that id, a different template than named, or not an attribute stone. */
    MATERIAL_NOT_FOUND,

    /** The engine's pre-attempt check refuses the pair, the cap already reached included. */
    STONE_NOT_APPLICABLE,

    /** Embedded host: in the game, in an offline store or in an app session. */
    CHARACTER_ONLINE,

    /** Headless host: no headless session, or it ended before the attribute request reached the game. */
    NO_HEADLESS_SESSION,

    /** A trade or a store of the character is open. */
    STORE_OR_TRADE_OPEN,

    /** The character cannot act: it logged out dead or with a stun, sleep or paralysis restored with it. */
    ACTIONS_DISABLED,

    /**
     * A device-bound item lock, and the command is not owner-verified. Reserved: emitted only by a host whose engine
     * checks the item lock on the attribute path.
     */
    ITEM_LOCKED,

    /**
     * Embedded host: the character cannot pay even one attempt's fee on top of what the attempt spends of that item;
     * fee in {@link EnchantItemAttributeRefusal#ITEM_TEMPLATE_ID} and {@link EnchantItemAttributeRefusal#ITEM_TEMPLATE_COUNT}.
     * A fee covering fewer attempts than the batch is no refusal: see {@link AttributeEnchantStopReason#INSUFFICIENT_FEE}.
     */
    INSUFFICIENT_FEE,

    /**
     * Embedded host only: item attribute enchant is off, or {@code EnchantItemAttributeCommand} meets an attempt fee
     * whose item the host does not know or that is not stackable.
     */
    FEATURE_DISABLED,

    CHARACTER_BANNED,

    CHARACTER_JAILED,

    /** The character's lock is held by another command, or another operation is in flight in the headless session. */
    CHARACTER_BUSY,

    /** A problem only, final: the outcome cannot be determined, so the command is never sent again. */
    OUTCOME_UNKNOWN
}
