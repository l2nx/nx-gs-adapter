package app.l2nx.gs.adapter.api.kafka.commands.item.augmentation;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.domain.item.ItemAugmentation;
import app.l2nx.gs.adapter.api.domain.item.ReceivedItem;
import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.model.AugmentationRollOutcome;
import app.l2nx.gs.adapter.api.kafka.sync.db.item.ItemDbDto;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * A draw with no option is refused before the spend, so {@code augmentation} is always set.
 * {@code observedAt} (host time) orders the rows against CDC rows of the same items; the newest wins.
 */
public final class RollItemAugmentationResult {

    private final AugmentationRollOutcome outcome;
    private final @Nullable ItemAugmentation previousAugmentation;
    private final ItemAugmentation augmentation;
    private final @Nullable Fee appFee;
    private final @Nullable Fee gameFee;
    private final List<ItemDbDto> items;
    private final List<Long> deletedItemIds;
    private final List<ReceivedItem> received;
    private final Instant observedAt;
    private final @Nullable Instant candidateExpiresAt;

    public RollItemAugmentationResult(
            AugmentationRollOutcome outcome,
            @Nullable ItemAugmentation previousAugmentation,
            ItemAugmentation augmentation,
            @Nullable Fee appFee,
            @Nullable Fee gameFee,
            List<ItemDbDto> items,
            List<Long> deletedItemIds,
            List<ReceivedItem> received,
            Instant observedAt,
            @Nullable Instant candidateExpiresAt) {
        this.outcome = Objects.requireNonNull(outcome, "outcome");
        this.previousAugmentation = previousAugmentation;
        this.augmentation = Objects.requireNonNull(augmentation, "augmentation");
        this.appFee = appFee;
        this.gameFee = gameFee;
        this.items = AugmentationArguments.freeze(items, "items");
        this.deletedItemIds = AugmentationArguments.freeze(deletedItemIds, "deletedItemIds");
        this.received = AugmentationArguments.freeze(received, "received");
        this.observedAt = Objects.requireNonNull(observedAt, "observedAt");
        if ((outcome == AugmentationRollOutcome.CANDIDATE) != (candidateExpiresAt != null)) {
            throw new IllegalArgumentException(
                    "candidateExpiresAt is set exactly with outcome CANDIDATE (outcome " + outcome + ")");
        }
        this.candidateExpiresAt = candidateExpiresAt;
    }

    public AugmentationRollOutcome getOutcome() {
        return outcome;
    }

    /** The item's augmentation before the roll; {@code null} when it had none. */
    public @Nullable ItemAugmentation getPreviousAugmentation() {
        return previousAugmentation;
    }

    /** What the roll drew: on the item with {@code APPLIED}, the pending candidate with {@code CANDIDATE}. */
    public ItemAugmentation getAugmentation() {
        return augmentation;
    }

    /** The app's fee taken for the roll; {@code null} when none. */
    public @Nullable Fee getAppFee() {
        return appFee;
    }

    /** The engine's fee taken for the roll; {@code null} when none. */
    public @Nullable Fee getGameFee() {
        return gameFee;
    }

    /**
     * Post-roll rows of every item the roll changed or created, remainders included; the same rows db-sync publishes.
     */
    public List<ItemDbDto> getItems() {
        return items;
    }

    /** Stacks the roll exhausted, the last life stone included. */
    public List<Long> getDeletedItemIds() {
        return deletedItemIds;
    }

    public List<ReceivedItem> getReceived() {
        return received;
    }

    public Instant getObservedAt() {
        return observedAt;
    }

    /**
     * Roll time plus the candidate lifetime, by the host's clock; set exactly with {@code CANDIDATE}.
     */
    public @Nullable Instant getCandidateExpiresAt() {
        return candidateExpiresAt;
    }

    public Builder toBuilder() {
        return new Builder()
                .outcome(outcome)
                .previousAugmentation(previousAugmentation)
                .augmentation(augmentation)
                .appFee(appFee)
                .gameFee(gameFee)
                .items(items)
                .deletedItemIds(deletedItemIds)
                .received(received)
                .observedAt(observedAt)
                .candidateExpiresAt(candidateExpiresAt);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RollItemAugmentationResult)) return false;
        RollItemAugmentationResult that = (RollItemAugmentationResult) o;
        return outcome == that.outcome
                && Objects.equals(previousAugmentation, that.previousAugmentation)
                && Objects.equals(augmentation, that.augmentation)
                && Objects.equals(appFee, that.appFee)
                && Objects.equals(gameFee, that.gameFee)
                && Objects.equals(items, that.items)
                && Objects.equals(deletedItemIds, that.deletedItemIds)
                && Objects.equals(received, that.received)
                && Objects.equals(observedAt, that.observedAt)
                && Objects.equals(candidateExpiresAt, that.candidateExpiresAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                outcome,
                previousAugmentation,
                augmentation,
                appFee,
                gameFee,
                items,
                deletedItemIds,
                received,
                observedAt,
                candidateExpiresAt);
    }

    @Override
    public String toString() {
        return "RollItemAugmentationResult[outcome=" + outcome
                + ", previousAugmentation=" + previousAugmentation
                + ", augmentation=" + augmentation
                + ", appFee=" + appFee
                + ", gameFee=" + gameFee
                + ", items=" + items
                + ", deletedItemIds=" + deletedItemIds
                + ", received=" + received
                + ", observedAt=" + observedAt
                + ", candidateExpiresAt=" + candidateExpiresAt + "]";
    }

    public static final class Builder {
        private @Nullable AugmentationRollOutcome outcome;
        private @Nullable ItemAugmentation previousAugmentation;
        private @Nullable ItemAugmentation augmentation;
        private @Nullable Fee appFee;
        private @Nullable Fee gameFee;
        private @Nullable List<ItemDbDto> items;
        private @Nullable List<Long> deletedItemIds;
        private @Nullable List<ReceivedItem> received;
        private @Nullable Instant observedAt;
        private @Nullable Instant candidateExpiresAt;

        public Builder outcome(@Nullable AugmentationRollOutcome outcome) {
            this.outcome = outcome;
            return this;
        }

        public Builder previousAugmentation(@Nullable ItemAugmentation previousAugmentation) {
            this.previousAugmentation = previousAugmentation;
            return this;
        }

        public Builder augmentation(@Nullable ItemAugmentation augmentation) {
            this.augmentation = augmentation;
            return this;
        }

        public Builder appFee(@Nullable Fee appFee) {
            this.appFee = appFee;
            return this;
        }

        public Builder gameFee(@Nullable Fee gameFee) {
            this.gameFee = gameFee;
            return this;
        }

        public Builder items(@Nullable List<ItemDbDto> items) {
            this.items = items;
            return this;
        }

        public Builder deletedItemIds(@Nullable List<Long> deletedItemIds) {
            this.deletedItemIds = deletedItemIds;
            return this;
        }

        public Builder received(@Nullable List<ReceivedItem> received) {
            this.received = received;
            return this;
        }

        public Builder observedAt(@Nullable Instant observedAt) {
            this.observedAt = observedAt;
            return this;
        }

        public Builder candidateExpiresAt(@Nullable Instant candidateExpiresAt) {
            this.candidateExpiresAt = candidateExpiresAt;
            return this;
        }

        public RollItemAugmentationResult build() {
            return new RollItemAugmentationResult(
                    outcome,
                    previousAugmentation,
                    augmentation,
                    appFee,
                    gameFee,
                    items,
                    deletedItemIds,
                    received,
                    observedAt,
                    candidateExpiresAt);
        }
    }
}
