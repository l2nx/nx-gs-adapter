package app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.model;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.domain.item.ItemAugmentation;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * A pair the engine's pre-roll check accepts now, filtered by applicability and never by affordability:
 * {@code materials} and {@code gameFee} are the cost of one roll. No entry carries an outcome chance.
 */
public final class AugmentationRollEntry {

    private final long itemId;
    private final long itemTemplateId;
    private final long lifeStoneItemId;
    private final long lifeStoneItemTemplateId;
    private final List<AugmentationMaterial> materials;
    private final @Nullable Fee gameFee;
    private final AugmentationRollOutcome outcome;
    private final @Nullable ItemAugmentation augmentation;

    public AugmentationRollEntry(
            long itemId,
            long itemTemplateId,
            long lifeStoneItemId,
            long lifeStoneItemTemplateId,
            List<AugmentationMaterial> materials,
            @Nullable Fee gameFee,
            AugmentationRollOutcome outcome,
            @Nullable ItemAugmentation augmentation) {
        requirePositive(itemId, "itemId");
        requirePositive(itemTemplateId, "itemTemplateId");
        requirePositive(lifeStoneItemId, "lifeStoneItemId");
        requirePositive(lifeStoneItemTemplateId, "lifeStoneItemTemplateId");
        Objects.requireNonNull(materials, "materials");
        // contains(null) throws on immutable lists, so scan by hand.
        for (AugmentationMaterial material : materials) {
            Objects.requireNonNull(material, "materials must not hold null");
        }
        this.itemId = itemId;
        this.itemTemplateId = itemTemplateId;
        this.lifeStoneItemId = lifeStoneItemId;
        this.lifeStoneItemTemplateId = lifeStoneItemTemplateId;
        this.materials = Collections.unmodifiableList(new ArrayList<AugmentationMaterial>(materials));
        this.gameFee = gameFee;
        this.outcome = Objects.requireNonNull(outcome, "outcome");
        this.augmentation = augmentation;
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

    public long getLifeStoneItemId() {
        return lifeStoneItemId;
    }

    public long getLifeStoneItemTemplateId() {
        return lifeStoneItemTemplateId;
    }

    public List<AugmentationMaterial> getMaterials() {
        return materials;
    }

    /** The engine's own charge for one roll; {@code null} when it takes none. Never an {@code appFee}. */
    public @Nullable Fee getGameFee() {
        return gameFee;
    }

    public AugmentationRollOutcome getOutcome() {
        return outcome;
    }

    /** The item's augmentation now; {@code null} when it has none. */
    public @Nullable ItemAugmentation getAugmentation() {
        return augmentation;
    }

    public Builder toBuilder() {
        return new Builder()
                .itemId(itemId)
                .itemTemplateId(itemTemplateId)
                .lifeStoneItemId(lifeStoneItemId)
                .lifeStoneItemTemplateId(lifeStoneItemTemplateId)
                .materials(materials)
                .gameFee(gameFee)
                .outcome(outcome)
                .augmentation(augmentation);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AugmentationRollEntry)) return false;
        AugmentationRollEntry that = (AugmentationRollEntry) o;
        return itemId == that.itemId
                && itemTemplateId == that.itemTemplateId
                && lifeStoneItemId == that.lifeStoneItemId
                && lifeStoneItemTemplateId == that.lifeStoneItemTemplateId
                && Objects.equals(materials, that.materials)
                && Objects.equals(gameFee, that.gameFee)
                && outcome == that.outcome
                && Objects.equals(augmentation, that.augmentation);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                itemId,
                itemTemplateId,
                lifeStoneItemId,
                lifeStoneItemTemplateId,
                materials,
                gameFee,
                outcome,
                augmentation);
    }

    @Override
    public String toString() {
        return "AugmentationRollEntry[itemId=" + itemId
                + ", itemTemplateId=" + itemTemplateId
                + ", lifeStoneItemId=" + lifeStoneItemId
                + ", lifeStoneItemTemplateId=" + lifeStoneItemTemplateId
                + ", materials=" + materials
                + ", gameFee=" + gameFee
                + ", outcome=" + outcome
                + ", augmentation=" + augmentation + "]";
    }

    public static final class Builder {
        private long itemId;
        private long itemTemplateId;
        private long lifeStoneItemId;
        private long lifeStoneItemTemplateId;
        private @Nullable List<AugmentationMaterial> materials;
        private @Nullable Fee gameFee;
        private @Nullable AugmentationRollOutcome outcome;
        private @Nullable ItemAugmentation augmentation;

        public Builder itemId(long itemId) {
            this.itemId = itemId;
            return this;
        }

        public Builder itemTemplateId(long itemTemplateId) {
            this.itemTemplateId = itemTemplateId;
            return this;
        }

        public Builder lifeStoneItemId(long lifeStoneItemId) {
            this.lifeStoneItemId = lifeStoneItemId;
            return this;
        }

        public Builder lifeStoneItemTemplateId(long lifeStoneItemTemplateId) {
            this.lifeStoneItemTemplateId = lifeStoneItemTemplateId;
            return this;
        }

        public Builder materials(@Nullable List<AugmentationMaterial> materials) {
            this.materials = materials;
            return this;
        }

        public Builder gameFee(@Nullable Fee gameFee) {
            this.gameFee = gameFee;
            return this;
        }

        public Builder outcome(@Nullable AugmentationRollOutcome outcome) {
            this.outcome = outcome;
            return this;
        }

        public Builder augmentation(@Nullable ItemAugmentation augmentation) {
            this.augmentation = augmentation;
            return this;
        }

        public AugmentationRollEntry build() {
            return new AugmentationRollEntry(
                    itemId,
                    itemTemplateId,
                    lifeStoneItemId,
                    lifeStoneItemTemplateId,
                    materials,
                    gameFee,
                    outcome,
                    augmentation);
        }
    }
}
