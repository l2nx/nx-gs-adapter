package app.l2nx.gs.adapter.api.domain.shop;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Exactly one of {@code itemTemplateId} and {@code pointsType}. Gson bypasses the constructor, so a consumer
 * re-checks a received ingredient.
 */
public final class ShopIngredient {

    private final @Nullable Integer itemTemplateId;
    private final @Nullable PointsType pointsType;
    private final long count;
    private final @Nullable Integer enchantLevel;
    private final boolean consumed;

    public ShopIngredient(
            @Nullable Integer itemTemplateId,
            @Nullable PointsType pointsType,
            long count,
            @Nullable Integer enchantLevel,
            boolean consumed) {
        requireItemOrPoints(itemTemplateId, pointsType, count);
        requireEnchantLevel(enchantLevel);
        this.itemTemplateId = itemTemplateId;
        this.pointsType = pointsType;
        this.count = count;
        this.enchantLevel = enchantLevel;
        this.consumed = consumed;
    }

    public static void requireItemOrPoints(
            @Nullable Integer itemTemplateId, @Nullable PointsType pointsType, long count) {
        if ((itemTemplateId == null) == (pointsType == null)) {
            throw new IllegalArgumentException("exactly one of itemTemplateId and pointsType is set (itemTemplateId="
                    + itemTemplateId + ", pointsType=" + pointsType + ")");
        }
        if (itemTemplateId != null && itemTemplateId <= 0) {
            throw new IllegalArgumentException("itemTemplateId must be positive (got " + itemTemplateId + ")");
        }
        if (count <= 0L) {
            throw new IllegalArgumentException("count must be positive (got " + count + ")");
        }
    }

    public static void requireEnchantLevel(@Nullable Integer enchantLevel) {
        if (enchantLevel != null && enchantLevel < 0) {
            throw new IllegalArgumentException("enchantLevel must not be negative (got " + enchantLevel + ")");
        }
    }

    public @Nullable Integer getItemTemplateId() {
        return itemTemplateId;
    }

    public @Nullable PointsType getPointsType() {
        return pointsType;
    }

    public long getCount() {
        return count;
    }

    /** The enchant level the paid item must have; {@code null} = any. */
    public @Nullable Integer getEnchantLevel() {
        return enchantLevel;
    }

    /** {@code false}: the item must be held but is not taken. */
    public boolean isConsumed() {
        return consumed;
    }

    public Builder toBuilder() {
        return new Builder()
                .itemTemplateId(itemTemplateId)
                .pointsType(pointsType)
                .count(count)
                .enchantLevel(enchantLevel)
                .consumed(consumed);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ShopIngredient)) return false;
        ShopIngredient that = (ShopIngredient) o;
        return count == that.count
                && consumed == that.consumed
                && Objects.equals(itemTemplateId, that.itemTemplateId)
                && pointsType == that.pointsType
                && Objects.equals(enchantLevel, that.enchantLevel);
    }

    @Override
    public int hashCode() {
        return Objects.hash(itemTemplateId, pointsType, count, enchantLevel, consumed);
    }

    @Override
    public String toString() {
        return "ShopIngredient[itemTemplateId=" + itemTemplateId
                + ", pointsType=" + pointsType
                + ", count=" + count
                + ", enchantLevel=" + enchantLevel
                + ", consumed=" + consumed + "]";
    }

    public static final class Builder {
        private @Nullable Integer itemTemplateId;
        private @Nullable PointsType pointsType;
        private long count;
        private @Nullable Integer enchantLevel;
        private boolean consumed;

        public Builder itemTemplateId(@Nullable Integer itemTemplateId) {
            this.itemTemplateId = itemTemplateId;
            return this;
        }

        public Builder pointsType(@Nullable PointsType pointsType) {
            this.pointsType = pointsType;
            return this;
        }

        public Builder count(long count) {
            this.count = count;
            return this;
        }

        public Builder enchantLevel(@Nullable Integer enchantLevel) {
            this.enchantLevel = enchantLevel;
            return this;
        }

        public Builder consumed(boolean consumed) {
            this.consumed = consumed;
            return this;
        }

        public ShopIngredient build() {
            return new ShopIngredient(itemTemplateId, pointsType, count, enchantLevel, consumed);
        }
    }
}
