package app.l2nx.gs.adapter.api.kafka.commands.item.augmentation;

import app.l2nx.gs.adapter.api.domain.item.ItemAugmentation;
import app.l2nx.gs.adapter.api.kafka.sync.db.item.ItemDbDto;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * An applied candidate: the item carries {@code augmentation} and the candidate is gone. {@code observedAt} (host time)
 * orders the rows against CDC rows of the same items; the newest wins.
 */
public final class ApplyItemAugmentationResult {

    private final @Nullable ItemAugmentation previousAugmentation;
    private final ItemAugmentation augmentation;
    private final List<ItemDbDto> items;
    private final Instant observedAt;

    public ApplyItemAugmentationResult(
            @Nullable ItemAugmentation previousAugmentation,
            ItemAugmentation augmentation,
            List<ItemDbDto> items,
            Instant observedAt) {
        this.previousAugmentation = previousAugmentation;
        this.augmentation = Objects.requireNonNull(augmentation, "augmentation");
        this.items = AugmentationArguments.freeze(items, "items");
        this.observedAt = Objects.requireNonNull(observedAt, "observedAt");
    }

    /** The augmentation the apply replaced; {@code null} when the item had none. */
    public @Nullable ItemAugmentation getPreviousAugmentation() {
        return previousAugmentation;
    }

    /** Equal to the command's {@code candidate}. */
    public ItemAugmentation getAugmentation() {
        return augmentation;
    }

    /** Post-apply rows of the augmented item; the same rows db-sync publishes. */
    public List<ItemDbDto> getItems() {
        return items;
    }

    public Instant getObservedAt() {
        return observedAt;
    }

    public Builder toBuilder() {
        return new Builder()
                .previousAugmentation(previousAugmentation)
                .augmentation(augmentation)
                .items(items)
                .observedAt(observedAt);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ApplyItemAugmentationResult)) return false;
        ApplyItemAugmentationResult that = (ApplyItemAugmentationResult) o;
        return Objects.equals(previousAugmentation, that.previousAugmentation)
                && Objects.equals(augmentation, that.augmentation)
                && Objects.equals(items, that.items)
                && Objects.equals(observedAt, that.observedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(previousAugmentation, augmentation, items, observedAt);
    }

    @Override
    public String toString() {
        return "ApplyItemAugmentationResult[previousAugmentation=" + previousAugmentation
                + ", augmentation=" + augmentation
                + ", items=" + items
                + ", observedAt=" + observedAt + "]";
    }

    public static final class Builder {
        private @Nullable ItemAugmentation previousAugmentation;
        private @Nullable ItemAugmentation augmentation;
        private @Nullable List<ItemDbDto> items;
        private @Nullable Instant observedAt;

        public Builder previousAugmentation(@Nullable ItemAugmentation previousAugmentation) {
            this.previousAugmentation = previousAugmentation;
            return this;
        }

        public Builder augmentation(@Nullable ItemAugmentation augmentation) {
            this.augmentation = augmentation;
            return this;
        }

        public Builder items(@Nullable List<ItemDbDto> items) {
            this.items = items;
            return this;
        }

        public Builder observedAt(@Nullable Instant observedAt) {
            this.observedAt = observedAt;
            return this;
        }

        public ApplyItemAugmentationResult build() {
            return new ApplyItemAugmentationResult(previousAugmentation, augmentation, items, observedAt);
        }
    }
}
