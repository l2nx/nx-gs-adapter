package app.l2nx.gs.adapter.api.kafka.commands.item.use;

import app.l2nx.gs.adapter.api.kafka.sync.gd.itemtemplate.ItemTemplate;

/**
 * Every reason but {@link #OUTCOME_UNKNOWN} means that nothing was spent. Without a reason: a missing character is
 * {@code NOT_FOUND}, a passed deadline {@code COMMAND_EXPIRED}, and {@code UNAVAILABLE} means that nothing was sent, so
 * a retry is safe.
 *
 * <table>
 *   <caption>Status per reason</caption>
 *   <tr><th>CommandStatus</th><th>Reasons</th></tr>
 *   <tr><td>{@code NOT_FOUND}</td><td>{@link #ITEM_NOT_FOUND}</td></tr>
 *   <tr><td>{@code FORBIDDEN}</td><td>{@link #CHARACTER_BANNED}</td></tr>
 *   <tr><td>{@code INTERNAL_ERROR}</td><td>{@link #OUTCOME_UNKNOWN}</td></tr>
 *   <tr><td>{@code INVALID_STATE}</td><td>every other reason</td></tr>
 * </table>
 */
public enum ItemUseRefusalReason {
    ITEM_NOT_FOUND,

    ITEM_CHANGED,

    /** Not {@link ItemTemplate#getEquippable()} for equip, not {@link ItemTemplate#getUsable()} for use. */
    ITEM_NOT_APPLICABLE,

    /** Of the item or its reuse group; the rest is under {@link ItemUseRefusal#REUSE_REMAINING_MS}. */
    REUSE_DELAY,

    /** The game refused by a condition: level, class, zone, olympiad, an instance entry limit with nothing to reset. */
    CONDITIONS_NOT_MET,

    /** The character cannot act: dead, stunned, asleep, paralysed or in fear. */
    ACTIONS_DISABLED,

    /** The character is out of the game, and the effect would not last until it enters. */
    IN_GAME_ONLY,

    /** A store, an exchange, fishing, a cast, another command, or the item is in auto use. */
    CHARACTER_BUSY,

    /** Embedded host: in the game with a client of a protocol other than 557. */
    CHARACTER_ONLINE,

    /** Headless host: no headless session. */
    NO_HEADLESS_SESSION,

    CHARACTER_BANNED,

    /** Final: the item may be spent and no outcome is known, so the command is never sent or run again. */
    OUTCOME_UNKNOWN
}
