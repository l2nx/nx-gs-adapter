package app.l2nx.gs.adapter.api.kafka.commands.mail.model;

import app.l2nx.gs.adapter.api.Vocabularies;
import app.l2nx.gs.adapter.api.kafka.commands.mail.MailRefusal;
import org.jspecify.annotations.Nullable;

/**
 * The constant name is the wire value of {@link MailRefusal#REASON}. Every reason but {@link #OUTCOME_UNKNOWN} means
 * nothing was spent or moved; on a spending command a consumer reads an unknown token as an unknown outcome, not a
 * refusal. A malformed command carries {@code field} instead, a passed deadline is {@code COMMAND_EXPIRED} with no
 * reason, and a restoring host may reject with {@code INVALID_STATE} and the retryable {@code RESTORE_IN_PROGRESS}.
 *
 * <table>
 *   <caption>Status per reason</caption>
 *   <tr><th>CommandStatus</th><th>Reasons</th></tr>
 *   <tr><td>{@code NOT_FOUND}</td><td>{@link #MAIL_NOT_FOUND}, {@link #RECEIVER_NOT_FOUND}</td></tr>
 *   <tr><td>{@code FORBIDDEN}</td><td>{@link #CHARACTER_BANNED}, {@link #CHARACTER_JAILED}, {@link #ITEM_LOCKED},
 *   {@link #TRANSACTIONS_FORBIDDEN}, {@link #RECEIVER_BLOCKED_SENDER}, {@link #RECEIVER_GM_ONLY}</td></tr>
 *   <tr><td>{@code VALIDATION_FAILED}</td><td>{@link #SELF_SEND}, {@link #COD_REQUIRES_ITEMS},
 *   {@link #TOO_MANY_ATTACHMENTS}, {@link #TEXT_TOO_LONG}, {@link #ITEM_NOT_MAILABLE}</td></tr>
 *   <tr><td>{@code RATE_LIMITED}</td><td>{@link #MAIL_SEND_TOO_SOON}</td></tr>
 *   <tr><td>{@code INTERNAL_ERROR}</td><td>{@link #OUTCOME_UNKNOWN}</td></tr>
 *   <tr><td>{@code INVALID_STATE}</td><td>every other reason</td></tr>
 * </table>
 */
public enum MailRefusalReason {

    /** Also a mail of another character, and an id that now belongs to a mail with another expiry. */
    MAIL_NOT_FOUND,

    /** No such name, or it belongs to another character than {@code receiverCharacterId}. */
    RECEIVER_NOT_FOUND,

    CHARACTER_BANNED,

    CHARACTER_JAILED,

    /** A device-bound item lock, and the command is not owner-verified. */
    ITEM_LOCKED,

    TRANSACTIONS_FORBIDDEN,

    RECEIVER_BLOCKED_SENDER,

    RECEIVER_GM_ONLY,

    SELF_SEND,

    COD_REQUIRES_ITEMS,

    TOO_MANY_ATTACHMENTS,

    TEXT_TOO_LONG,

    /** Equipped, not transferable, in use or listed in a store; the item is under {@link MailRefusal#ITEM_ID}. */
    ITEM_NOT_MAILABLE,

    NO_ATTACHMENTS,

    /** The receiver already took the attachments. */
    MAIL_ALREADY_ACCEPTED,

    /** A delete while the mail still holds attachments. */
    MAIL_HAS_ATTACHMENTS,

    /** A system mail, or one without attachments. */
    MAIL_NOT_RETURNABLE,

    /** The mail asks another cash on delivery than the command; the live one is under {@link MailRefusal#COD_ADENA}. */
    COD_CHANGED,

    /** {@link MailRefusal#SIDE} names the mailbox, absent when the host cannot tell. */
    MAILBOX_FULL,

    /** {@link MailRefusal#REQUIRED_ADENA} / {@link MailRefusal#AVAILABLE_ADENA}. */
    NOT_ENOUGH_ADENA,

    ADENA_OVERFLOW,

    /**
     * {@link MailRefusal#REQUIRED_SLOTS} / {@link MailRefusal#FREE_SLOTS}; also a weight limit the game does not tell
     * apart.
     */
    INVENTORY_FULL,

    /** The character covers the action but not the app's fee on top; the fee is under {@link MailRefusal#APP_FEE}. */
    INSUFFICIENT_FEE,

    /** Consent to the game's fee is missing or too low; the fee is under {@link MailRefusal#GAME_FEE}. */
    GAME_FEE_REQUIRED,

    NOT_IN_PEACE_ZONE,

    LEVEL_TOO_LOW,

    STORE_OPEN,

    TRADE_OPEN,

    ACTIONS_DISABLED,

    /** Another command holds the character, it is enchanting an item, or the server dropped the packet. */
    CHARACTER_BUSY,

    /** Receiving is not allowed in the character's current state (host-defined). */
    RECEIVE_FORBIDDEN,

    MAIL_DISABLED,

    /** The host cannot charge the configured app fee: its item is unknown to the host or not stackable. */
    FEATURE_DISABLED,

    /** The game's own pause between two mails. */
    MAIL_SEND_TOO_SOON,

    /** A problem only, final: something moved or the outcome cannot be proven, so the command is never sent again. */
    OUTCOME_UNKNOWN;

    /** @return {@code null} for a token of a newer vocabulary */
    public static @Nullable MailRefusalReason fromToken(@Nullable String token) {
        return Vocabularies.fromToken(MailRefusalReason.class, token);
    }
}
