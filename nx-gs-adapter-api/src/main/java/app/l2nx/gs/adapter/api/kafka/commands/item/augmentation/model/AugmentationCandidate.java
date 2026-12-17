package app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.model;

import app.l2nx.gs.adapter.api.domain.item.ItemAugmentation;
import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** The character's pending augmentation of the browse mode: the latest roll's, still valid on its item. */
public final class AugmentationCandidate {

    private final long itemId;
    private final long itemTemplateId;
    private final @Nullable ItemAugmentation previousAugmentation;
    private final ItemAugmentation augmentation;
    private final Instant expiresAt;

    public AugmentationCandidate(
            long itemId,
            long itemTemplateId,
            @Nullable ItemAugmentation previousAugmentation,
            ItemAugmentation augmentation,
            Instant expiresAt) {
        requirePositive(itemId, "itemId");
        requirePositive(itemTemplateId, "itemTemplateId");
        this.itemId = itemId;
        this.itemTemplateId = itemTemplateId;
        this.previousAugmentation = previousAugmentation;
        this.augmentation = Objects.requireNonNull(augmentation, "augmentation");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
    }

    private static void requirePositive(long value, String field) {
        if (value <= 0) {
            throw new IllegalArgumentException(field + " must be positive (got " + value + ")");
        }
    }

    public long getItemId() {
        return itemId;
    }

    public long getItemTemplateId() {
        return itemTemplateId;
    }

    /** The item's augmentation now, which the apply replaces; {@code null} when the item has none. */
    public @Nullable ItemAugmentation getPreviousAugmentation() {
        return previousAugmentation;
    }

    /** The pending augmentation, the one {@code ApplyItemAugmentationCommand.candidate} must equal. */
    public ItemAugmentation getAugmentation() {
        return augmentation;
    }

    /**
     * Roll time plus the candidate lifetime, by the host's clock.
     */
    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Builder toBuilder() {
        return new Builder()
                .itemId(itemId)
                .itemTemplateId(itemTemplateId)
                .previousAugmentation(previousAugmentation)
                .augmentation(augmentation)
                .expiresAt(expiresAt);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AugmentationCandidate)) return false;
        AugmentationCandidate that = (AugmentationCandidate) o;
        return itemId == that.itemId
                && itemTemplateId == that.itemTemplateId
                && Objects.equals(previousAugmentation, that.previousAugmentation)
                && Objects.equals(augmentation, that.augmentation)
                && Objects.equals(expiresAt, that.expiresAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(itemId, itemTemplateId, previousAugmentation, augmentation, expiresAt);
    }

    @Override
    public String toString() {
        return "AugmentationCandidate[itemId=" + itemId
                + ", itemTemplateId=" + itemTemplateId
                + ", previousAugmentation=" + previousAugmentation
                + ", augmentation=" + augmentation
                + ", expiresAt=" + expiresAt + "]";
    }

    public static final class Builder {
        private long itemId;
        private long itemTemplateId;
        private @Nullable ItemAugmentation previousAugmentation;
        private @Nullable ItemAugmentation augmentation;
        private @Nullable Instant expiresAt;

        public Builder itemId(long itemId) {
            this.itemId = itemId;
            return this;
        }

        public Builder itemTemplateId(long itemTemplateId) {
            this.itemTemplateId = itemTemplateId;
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

        public Builder expiresAt(@Nullable Instant expiresAt) {
            this.expiresAt = expiresAt;
            return this;
        }

        public AugmentationCandidate build() {
            return new AugmentationCandidate(itemId, itemTemplateId, previousAugmentation, augmentation, expiresAt);
        }
    }
}
