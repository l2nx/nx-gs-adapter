package app.l2nx.gs.adapter.api.kafka.commands.mail;

import app.l2nx.gs.adapter.api.domain.fee.Fee;

/**
 * Keys a {@link SendPlayerMailCommand} refusal puts in {@code CommandProblem.extensions}; {@link #REASON} holds a
 * {@code SendPlayerMailRefusalReason} name.
 */
public final class SendPlayerMailRefusal {

    private SendPlayerMailRefusal() {}

    public static final String REASON = "reason";

    /** With {@code ITEM_NOT_TRANSFERABLE}: the item the sender cannot send. */
    public static final String ITEM_ID = "itemId";

    /** With {@code INSUFFICIENT_FEE}: the app's send fee the command asked for, a {@link Fee} object. */
    public static final String APP_FEE = "appFee";
}
