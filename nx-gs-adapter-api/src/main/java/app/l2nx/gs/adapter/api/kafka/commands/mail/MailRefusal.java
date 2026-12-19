package app.l2nx.gs.adapter.api.kafka.commands.mail;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.kafka.events.mail.model.MailDeletionSide;

/**
 * Keys of a player mail command refusal in {@code CommandProblem.extensions}; {@link #REASON} is a
 * {@code MailRefusalReason} name. The others are present only when the host knows the value.
 */
public final class MailRefusal {

    private MailRefusal() {}

    public static final String REASON = "reason";

    /** With {@code ITEM_NOT_MAILABLE}: the item instance the game refused. */
    public static final String ITEM_ID = "itemId";

    /** With {@code MAILBOX_FULL}: whose mailbox is full, a {@link MailDeletionSide} name. */
    public static final String SIDE = "side";

    /** With {@code NOT_ENOUGH_ADENA}: everything the action costs in adena, the game's fee included. */
    public static final String REQUIRED_ADENA = "requiredAdena";

    public static final String AVAILABLE_ADENA = "availableAdena";

    public static final String REQUIRED_SLOTS = "requiredSlots";

    public static final String FREE_SLOTS = "freeSlots";

    /** With {@code GAME_FEE_REQUIRED}: the game's fee the host computed, a {@link Fee} object. */
    public static final String GAME_FEE = "gameFee";

    /** With {@code INSUFFICIENT_FEE}: the app's fee of the command, a {@link Fee} object. */
    public static final String APP_FEE = "appFee";

    /** With {@code COD_CHANGED}: the live cash on delivery, absent when the mail asks none. */
    public static final String COD_ADENA = "codAdena";
}
