package app.l2nx.gs.adapter.api.kafka.commands.mail;

/**
 * Keys a {@link SendPlayerMailCommand} refusal puts in {@code CommandProblem.extensions}; {@link #REASON} holds a
 * {@code SendPlayerMailRefusalReason} name.
 */
public final class SendPlayerMailRefusal {

    private SendPlayerMailRefusal() {}

    public static final String REASON = "reason";

    /** With {@code ITEM_NOT_TRANSFERABLE}: the item the sender cannot send. */
    public static final String ITEM_ID = "itemId";

    /** With {@code INSUFFICIENT_FEE}: the item of the send fee the command asked for. */
    public static final String ITEM_TEMPLATE_ID = "itemTemplateId";

    /** With {@code INSUFFICIENT_FEE}: how many of that item the send fee is. */
    public static final String ITEM_TEMPLATE_COUNT = "itemTemplateCount";
}
