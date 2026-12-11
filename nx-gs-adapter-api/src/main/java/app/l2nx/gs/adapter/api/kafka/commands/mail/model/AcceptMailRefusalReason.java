package app.l2nx.gs.adapter.api.kafka.commands.mail.model;

import app.l2nx.gs.adapter.api.kafka.commands.mail.AcceptMailCommand;
import app.l2nx.gs.adapter.api.kafka.commands.mail.AcceptMailRefusal;

/**
 * Wire value of {@link AcceptMailRefusal#REASON} on refusals of {@link AcceptMailCommand} is the constant name; a
 * consumer tolerates a token it does not know (an older api against a newer host). Malformed commands carry
 * {@code field} instead.
 *
 * <table>
 *   <caption>Status per reason</caption>
 *   <tr><th>CommandStatus</th><th>Reasons</th></tr>
 *   <tr><td>{@code NOT_FOUND}</td><td>{@link #MAIL_NOT_FOUND}</td></tr>
 *   <tr><td>{@code FORBIDDEN}</td><td>{@link #CHARACTER_BANNED}, {@link #TRANSACTIONS_FORBIDDEN}, {@link #ITEM_LOCKED},
 *   {@link #RECEIVE_FORBIDDEN}</td></tr>
 *   <tr><td>{@code COMMAND_EXPIRED}</td><td>{@link #COMMAND_EXPIRED}</td></tr>
 *   <tr><td>{@code INTERNAL_ERROR}</td><td>{@link #OUTCOME_UNKNOWN}</td></tr>
 *   <tr><td>{@code INVALID_STATE}</td><td>every other reason</td></tr>
 * </table>
 */
public enum AcceptMailRefusalReason {

    /** Also a different recipient, sender or cash on delivery than the command expects. */
    MAIL_NOT_FOUND,

    CHARACTER_BANNED,

    /** The receiver's access level forbids transactions. */
    TRANSACTIONS_FORBIDDEN,

    /** The receiver's items are locked and the command is not owner-verified. */
    ITEM_LOCKED,

    /** Receiving is not allowed in the receiver's current state (host-defined). */
    RECEIVE_FORBIDDEN,

    NO_ATTACHMENTS,

    /** {@link AcceptMailRefusal#REQUIRED_SLOTS} / {@link AcceptMailRefusal#FREE_SLOTS}. */
    INVENTORY_FULL,

    /** {@link AcceptMailRefusal#REQUIRED_WEIGHT} / {@link AcceptMailRefusal#FREE_WEIGHT}. */
    OVERWEIGHT,

    /**
     * The receiver cannot cover the cash on delivery plus the receive fee; {@link AcceptMailRefusal#REQUIRED_ADENA} /
     * {@link AcceptMailRefusal#AVAILABLE_ADENA}.
     */
    NOT_ENOUGH_ADENA,

    /**
     * The receiver covers the cash on delivery and the receive fee but not the app's accept fee on top; the fee asked
     * for is under {@link AcceptMailRefusal#ITEM_TEMPLATE_ID} and {@link AcceptMailRefusal#ITEM_TEMPLATE_COUNT}.
     */
    INSUFFICIENT_FEE,

    /** The host cannot charge the configured accept fee: its item is unknown to the host or not stackable. */
    FEATURE_DISABLED,

    ADENA_OVERFLOW,

    /** Consent to the receive fee is missing or too low; the fee is under {@link AcceptMailRefusal#FEE_ADENA}. */
    RECEIVE_FEE_REQUIRED,

    /** The offline receiver's capacity is unknown, so the mail cannot be proven to fit. */
    RECEIVER_DATA_UNAVAILABLE,

    CHARACTER_BUSY,

    STORE_OPEN,

    RESTORE_IN_PROGRESS,

    /** Mirrors the dedicated status for consumers that key on reasons. */
    COMMAND_EXPIRED,

    OUTCOME_UNKNOWN
}
