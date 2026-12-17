package app.l2nx.gs.adapter.api.spi.model;

import app.l2nx.gs.adapter.api.domain.item.ItemAugmentation;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * The one pending augmentation candidate of a character. It binds the item's and the life stone's templates, since
 * object ids are reused after an item is destroyed.
 */
public final class AugmentationCandidateRow {

    private final long characterId;
    private final long itemId;
    private final long itemTemplateId;
    private final long lifeStoneItemTemplateId;
    private final @Nullable ItemAugmentation previousAugmentation;
    private final ItemAugmentation augmentation;
    private final String rollKey;
    private final Instant rolledAt;

    private AugmentationCandidateRow(Builder b) {
        this.characterId = requirePositive(b.characterId, "characterId");
        this.itemId = requirePositive(b.itemId, "itemId");
        this.itemTemplateId = requirePositive(b.itemTemplateId, "itemTemplateId");
        this.lifeStoneItemTemplateId = requirePositive(b.lifeStoneItemTemplateId, "lifeStoneItemTemplateId");
        this.previousAugmentation = b.previousAugmentation;
        this.augmentation = Objects.requireNonNull(b.augmentation, "augmentation");
        this.rollKey = Objects.requireNonNull(b.rollKey, "rollKey");
        if (rollKey.trim().isEmpty()) {
            throw new IllegalArgumentException("rollKey must not be blank");
        }
        this.rolledAt = Objects.requireNonNull(b.rolledAt, "rolledAt").truncatedTo(ChronoUnit.SECONDS);
    }

    private static long requirePositive(long value, String field) {
        if (value <= 0) {
            throw new IllegalArgumentException(field + " must be positive (got " + value + ")");
        }
        return value;
    }

    public static Builder builder() {
        return new Builder();
    }

    public long getCharacterId() {
        return characterId;
    }

    public long getItemId() {
        return itemId;
    }

    public long getItemTemplateId() {
        return itemTemplateId;
    }

    public long getLifeStoneItemTemplateId() {
        return lifeStoneItemTemplateId;
    }

    public @Nullable ItemAugmentation getPreviousAugmentation() {
        return previousAugmentation;
    }

    public ItemAugmentation getAugmentation() {
        return augmentation;
    }

    /** The key the roll's receipt is claimed under in {@code NxCommandReceipts}; at most 36 characters. */
    public String getRollKey() {
        return rollKey;
    }

    /**
     * The host's clock at the roll, truncated to whole seconds: the MySQL family column keeps no fraction, and
     * {@code find} must return what was written.
     */
    public Instant getRolledAt() {
        return rolledAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AugmentationCandidateRow)) return false;
        AugmentationCandidateRow that = (AugmentationCandidateRow) o;
        return characterId == that.characterId
                && itemId == that.itemId
                && itemTemplateId == that.itemTemplateId
                && lifeStoneItemTemplateId == that.lifeStoneItemTemplateId
                && Objects.equals(previousAugmentation, that.previousAugmentation)
                && augmentation.equals(that.augmentation)
                && rollKey.equals(that.rollKey)
                && rolledAt.equals(that.rolledAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                characterId,
                itemId,
                itemTemplateId,
                lifeStoneItemTemplateId,
                previousAugmentation,
                augmentation,
                rollKey,
                rolledAt);
    }

    @Override
    public String toString() {
        return "AugmentationCandidateRow[characterId=" + characterId
                + ", itemId=" + itemId
                + ", itemTemplateId=" + itemTemplateId
                + ", lifeStoneItemTemplateId=" + lifeStoneItemTemplateId
                + ", previousAugmentation=" + previousAugmentation
                + ", augmentation=" + augmentation
                + ", rollKey=" + rollKey
                + ", rolledAt=" + rolledAt + "]";
    }

    public static final class Builder {
        private long characterId;
        private long itemId;
        private long itemTemplateId;
        private long lifeStoneItemTemplateId;
        private @Nullable ItemAugmentation previousAugmentation;
        private @Nullable ItemAugmentation augmentation;
        private @Nullable String rollKey;
        private @Nullable Instant rolledAt;

        private Builder() {}

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder itemId(long itemId) {
            this.itemId = itemId;
            return this;
        }

        public Builder itemTemplateId(long itemTemplateId) {
            this.itemTemplateId = itemTemplateId;
            return this;
        }

        public Builder lifeStoneItemTemplateId(long lifeStoneItemTemplateId) {
            this.lifeStoneItemTemplateId = lifeStoneItemTemplateId;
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

        public Builder rollKey(@Nullable String rollKey) {
            this.rollKey = rollKey;
            return this;
        }

        public Builder rolledAt(@Nullable Instant rolledAt) {
            this.rolledAt = rolledAt;
            return this;
        }

        public AugmentationCandidateRow build() {
            return new AugmentationCandidateRow(this);
        }
    }
}
