package app.l2nx.gs.adapter.api.kafka.commands.mail;

/**
 * Keys an {@link AcceptMailCommand} refusal puts in {@code CommandProblem.extensions}; {@link #REASON} holds an
 * {@code AcceptMailRefusalReason} name.
 */
public final class AcceptMailRefusal {

    private AcceptMailRefusal() {}

    public static final String REASON = "reason";

    /** With {@code NOT_ENOUGH_ADENA}: the cash on delivery plus the receive fee. */
    public static final String REQUIRED_ADENA = "requiredAdena";

    public static final String AVAILABLE_ADENA = "availableAdena";

    public static final String REQUIRED_SLOTS = "requiredSlots";

    public static final String FREE_SLOTS = "freeSlots";

    public static final String REQUIRED_WEIGHT = "requiredWeight";

    public static final String FREE_WEIGHT = "freeWeight";

    /** With {@code RECEIVE_FEE_REQUIRED}: the receive fee the host computed. */
    public static final String FEE_ADENA = "feeAdena";

    /** With {@code INSUFFICIENT_FEE}: the item of the accept fee the command asked for. */
    public static final String ITEM_TEMPLATE_ID = "itemTemplateId";

    /** With {@code INSUFFICIENT_FEE}: how many of that item the accept fee is. */
    public static final String ITEM_TEMPLATE_COUNT = "itemTemplateCount";
}
