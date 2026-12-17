package app.l2nx.gs.adapter.api.kafka.commands.item.augmentation;

import app.l2nx.gs.adapter.api.domain.fee.Fee;

/**
 * Keys of an item augmentation refusal in {@code CommandProblem.extensions}; {@link #REASON} is an
 * {@code ItemAugmentationRefusalReason} name.
 */
public final class ItemAugmentationRefusal {

    private ItemAugmentationRefusal() {}

    public static final String REASON = "reason";

    /** With {@code INSUFFICIENT_FEE}: the app's fee of one roll, a {@link Fee} object. */
    public static final String APP_FEE = "appFee";

    /** With {@code GAME_FEE_REQUIRED} or {@code INSUFFICIENT_FEE}: the engine's fee of the roll, a {@link Fee} object. */
    public static final String GAME_FEE = "gameFee";
}
