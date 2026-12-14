package app.l2nx.gs.adapter.api.kafka.sync.gd.shop;

import app.l2nx.gs.adapter.api.domain.shop.PointsType;
import app.l2nx.gs.adapter.api.domain.shop.ShopIngredient;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** What one purchase of a shop entry gives: an item or points, exactly one of {@code itemTemplateId} and {@code pointsType}. */
public final class ShopProduct {

    private final @Nullable Integer itemTemplateId;
    private final @Nullable PointsType pointsType;
    private final long count;
    private final @Nullable Integer enchantLevel;
    private final @Nullable Double chancePercent;

    public ShopProduct(
            @Nullable Integer itemTemplateId,
            @Nullable PointsType pointsType,
            long count,
            @Nullable Integer enchantLevel,
            @Nullable Double chancePercent) {
        ShopIngredient.requireItemOrPoints(itemTemplateId, pointsType, count);
        ShopIngredient.requireEnchantLevel(enchantLevel);
        // Written as a positive range check so NaN fails it too.
        if (chancePercent != null && !(chancePercent > 0.0 && chancePercent <= 100.0)) {
            throw new IllegalArgumentException("chancePercent must be in (0, 100] (got " + chancePercent + ")");
        }
        this.itemTemplateId = itemTemplateId;
        this.pointsType = pointsType;
        this.count = count;
        this.enchantLevel = enchantLevel;
        this.chancePercent = chancePercent;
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

    /** {@code null}: as the engine creates the item. */
    public @Nullable Integer getEnchantLevel() {
        return enchantLevel;
    }

    /** {@code null}: always received. The products of an entry that carry a chance are alternatives of one roll. */
    public @Nullable Double getChancePercent() {
        return chancePercent;
    }

    public Builder toBuilder() {
        return new Builder()
                .itemTemplateId(itemTemplateId)
                .pointsType(pointsType)
                .count(count)
                .enchantLevel(enchantLevel)
                .chancePercent(chancePercent);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ShopProduct)) return false;
        ShopProduct that = (ShopProduct) o;
        return count == that.count
                && Objects.equals(itemTemplateId, that.itemTemplateId)
                && pointsType == that.pointsType
                && Objects.equals(enchantLevel, that.enchantLevel)
                && Objects.equals(chancePercent, that.chancePercent);
    }

    @Override
    public int hashCode() {
        return Objects.hash(itemTemplateId, pointsType, count, enchantLevel, chancePercent);
    }

    @Override
    public String toString() {
        return "ShopProduct[itemTemplateId=" + itemTemplateId
                + ", pointsType=" + pointsType
                + ", count=" + count
                + ", enchantLevel=" + enchantLevel
                + ", chancePercent=" + chancePercent + "]";
    }

    public static final class Builder {
        private @Nullable Integer itemTemplateId;
        private @Nullable PointsType pointsType;
        private long count;
        private @Nullable Integer enchantLevel;
        private @Nullable Double chancePercent;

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

        public Builder chancePercent(@Nullable Double chancePercent) {
            this.chancePercent = chancePercent;
            return this;
        }

        public ShopProduct build() {
            return new ShopProduct(itemTemplateId, pointsType, count, enchantLevel, chancePercent);
        }
    }
}
