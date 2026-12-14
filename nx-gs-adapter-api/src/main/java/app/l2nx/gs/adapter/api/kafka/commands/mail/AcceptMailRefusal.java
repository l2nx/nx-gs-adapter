package app.l2nx.gs.adapter.api.kafka.commands.mail;

import app.l2nx.gs.adapter.api.domain.fee.Fee;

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

    /** With {@code RECEIVE_FEE_REQUIRED}: the game's receive fee the host computed, a {@link Fee} object. */
    public static final String GAME_FEE = "gameFee";

    /** With {@code INSUFFICIENT_FEE}: the app's accept fee the command asked for, a {@link Fee} object. */
    public static final String APP_FEE = "appFee";
}
