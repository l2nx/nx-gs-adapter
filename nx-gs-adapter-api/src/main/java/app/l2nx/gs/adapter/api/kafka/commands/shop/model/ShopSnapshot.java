package app.l2nx.gs.adapter.api.kafka.commands.shop.model;

import app.l2nx.gs.adapter.api.domain.shop.ShopType;
import app.l2nx.gs.adapter.api.kafka.commands.shop.ShopArguments;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

public final class ShopSnapshot {

    private final ShopType shopType;
    private final int shopId;
    private final int taxRate;
    private final List<ShopEntrySnapshot> entries;

    public ShopSnapshot(ShopType shopType, int shopId, int taxRate, List<ShopEntrySnapshot> entries) {
        ShopArguments.requirePositive(shopId, "shopId");
        if (taxRate < 0) {
            throw new IllegalArgumentException("taxRate must not be negative (got " + taxRate + ")");
        }
        this.shopType = Objects.requireNonNull(shopType, "shopType");
        this.shopId = shopId;
        this.taxRate = taxRate;
        this.entries = ShopArguments.freeze(entries, "entries");
    }

    public ShopType getShopType() {
        return shopType;
    }

    public int getShopId() {
        return shopId;
    }

    /** In percent. */
    public int getTaxRate() {
        return taxRate;
    }

    public List<ShopEntrySnapshot> getEntries() {
        return entries;
    }

    public Builder toBuilder() {
        return new Builder().shopType(shopType).shopId(shopId).taxRate(taxRate).entries(entries);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ShopSnapshot)) return false;
        ShopSnapshot that = (ShopSnapshot) o;
        return shopId == that.shopId
                && taxRate == that.taxRate
                && shopType == that.shopType
                && Objects.equals(entries, that.entries);
    }

    @Override
    public int hashCode() {
        return Objects.hash(shopType, shopId, taxRate, entries);
    }

    @Override
    public String toString() {
        return "ShopSnapshot[shopType=" + shopType + ", shopId=" + shopId + ", taxRate=" + taxRate + ", entries="
                + entries + "]";
    }

    public static final class Builder {
        private @Nullable ShopType shopType;
        private int shopId;
        private int taxRate;
        private @Nullable List<ShopEntrySnapshot> entries;

        public Builder shopType(@Nullable ShopType shopType) {
            this.shopType = shopType;
            return this;
        }

        public Builder shopId(int shopId) {
            this.shopId = shopId;
            return this;
        }

        public Builder taxRate(int taxRate) {
            this.taxRate = taxRate;
            return this;
        }

        public Builder entries(@Nullable List<ShopEntrySnapshot> entries) {
            this.entries = entries;
            return this;
        }

        public ShopSnapshot build() {
            return new ShopSnapshot(shopType, shopId, taxRate, entries);
        }
    }
}
