package app.l2nx.gs.adapter.api.kafka.commands.mail.model;

import app.l2nx.gs.adapter.api.kafka.commands.mail.SendPlayerMailCommand;
import app.l2nx.gs.adapter.api.kafka.commands.mail.SendPlayerMailRefusal;

/**
 * Wire value of {@link SendPlayerMailRefusal#REASON} on refusals of {@link SendPlayerMailCommand} is the constant name;
 * a consumer tolerates a token it does not know (an older api against a newer host). Malformed commands carry
 * {@code field} instead, {@code COMMAND_EXPIRED} neither.
 *
 * <table>
 *   <caption>Status per reason</caption>
 *   <tr><th>CommandStatus</th><th>Reasons</th></tr>
 *   <tr><td>{@code NOT_FOUND}</td><td>{@link #RECIPIENT_NOT_FOUND}</td></tr>
 *   <tr><td>{@code FORBIDDEN}</td><td>{@link #CHARACTER_BANNED}, {@link #RECIPIENT_BANNED}, {@link #CHARACTER_JAILED},
 *   {@link #TRANSACTIONS_FORBIDDEN}, {@link #ITEM_LOCKED}, {@link #RECIPIENT_BLOCKED_SENDER},
 *   {@link #RECIPIENT_GM_ONLY}</td></tr>
 *   <tr><td>{@code VALIDATION_FAILED}</td><td>{@link #SELF_SEND}, {@link #TOO_MANY_ATTACHMENTS},
 *   {@link #TOO_MANY_LINES}, {@link #ADENA_OVERFLOW}, {@link #COD_REQUIRES_ITEMS}, {@link #ITEM_NOT_TRANSFERABLE}</td></tr>
 *   <tr><td>{@code INTERNAL_ERROR}</td><td>{@link #MAIL_DELIVERY_FAILED}, {@link #OUTCOME_UNKNOWN}</td></tr>
 *   <tr><td>{@code INVALID_STATE}</td><td>every other reason</td></tr>
 * </table>
 */
public enum SendPlayerMailRefusalReason {

    /** Also a recipient pending deletion. */
    RECIPIENT_NOT_FOUND,

    CHARACTER_BANNED,

    RECIPIENT_BANNED,

    CHARACTER_JAILED,

    /** The sender's access level forbids transactions. */
    TRANSACTIONS_FORBIDDEN,

    ITEM_LOCKED,

    RECIPIENT_BLOCKED_SENDER,

    RECIPIENT_GM_ONLY,

    SELF_SEND,

    TOO_MANY_ATTACHMENTS,

    TOO_MANY_LINES,

    ADENA_OVERFLOW,

    COD_REQUIRES_ITEMS,

    /** The item is under {@link SendPlayerMailRefusal#ITEM_ID}. */
    ITEM_NOT_TRANSFERABLE,

    /** The sender cannot cover the attached adena plus the game's own mail fee. */
    NOT_ENOUGH_ADENA,

    /**
     * The sender covers the mail but not the app's send fee on top; the fee asked for is under
     * {@link SendPlayerMailRefusal#ITEM_TEMPLATE_ID} and {@link SendPlayerMailRefusal#ITEM_TEMPLATE_COUNT}.
     */
    INSUFFICIENT_FEE,

    /** The host cannot charge the configured send fee: its item is unknown to the host or not stackable. */
    FEATURE_DISABLED,

    RECIPIENT_INBOX_FULL,

    OUTBOX_FULL,

    CHARACTER_BUSY,

    /** Attachments while the sender, online or by its last known position, is outside a peace zone. */
    NOT_IN_PEACE_ZONE,

    MAIL_DISABLED,

    ATTACHMENTS_DISABLED,

    LEVEL_TOO_LOW,

    RESTORE_IN_PROGRESS,

    /** A dirty rollback or a persist failure, never a business refusal. */
    MAIL_DELIVERY_FAILED,

    /** A replay that finds the first attempt still in flight; not retry-safe. */
    OUTCOME_UNKNOWN
}
