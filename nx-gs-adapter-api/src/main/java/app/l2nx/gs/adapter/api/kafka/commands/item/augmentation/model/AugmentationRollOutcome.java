package app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.model;

/**
 * A build whose re-roll replaces the augmentation at once answers {@link #APPLIED} with the replaced one as
 * {@code previousAugmentation}. A consumer reading an unknown constant treats the answer as {@code OUTCOME_UNKNOWN}.
 */
public enum AugmentationRollOutcome {
    APPLIED,

    /** Browse mode: the item keeps its augmentation and the drawn one waits for {@code ApplyItemAugmentationCommand}. */
    CANDIDATE
}
