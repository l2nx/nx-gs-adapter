package app.l2nx.gs.adapter.api.kafka.sync.gd.shop;

import app.l2nx.gs.adapter.api.domain.shop.ShopIngredient;
import app.l2nx.gs.adapter.api.domain.shop.ShopLimitScope;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

public final class ShopEntry {

    private final long entryId;
    private final List<ShopIngredient> ingredients;
    private final List<ShopProduct> products;
    private final @Nullable Long stockCount;
    private final @Nullable Integer restockDelaySec;
    private final List<ShopEntryLimit> limits;

    public ShopEntry(
            long entryId,
            List<ShopIngredient> ingredients,
            List<ShopProduct> products,
            @Nullable Long stockCount,
            @Nullable Integer restockDelaySec,
            List<ShopEntryLimit> limits) {
        if (entryId < 0L) {
            throw new IllegalArgumentException("entryId must not be negative (got " + entryId + ")");
        }
        if (stockCount != null && stockCount < 0L) {
            throw new IllegalArgumentException("stockCount must not be negative (got " + stockCount + ")");
        }
        if (restockDelaySec != null && restockDelaySec <= 0) {
            throw new IllegalArgumentException("restockDelaySec must be positive (got " + restockDelaySec + ")");
        }
        if (restockDelaySec != null && stockCount == null) {
            throw new IllegalArgumentException(
                    "restockDelaySec needs stockCount (restockDelaySec=" + restockDelaySec + ")");
        }
        this.entryId = entryId;
        this.ingredients = ShopLists.freezeNonEmpty(ingredients, "ingredients");
        this.products = ShopLists.freezeNonEmpty(products, "products");
        this.stockCount = stockCount;
        this.restockDelaySec = restockDelaySec;
        this.limits = ShopLists.freeze(limits, "limits");
        Set<ShopLimitScope> scopes = EnumSet.noneOf(ShopLimitScope.class);
        for (ShopEntryLimit limit : this.limits) {
            if (!scopes.add(limit.getScope())) {
                throw new IllegalArgumentException("limits repeat scope " + limit.getScope());
            }
        }
    }

    /**
     * The id the game protocol buys the entry by, unique in the shop: the entry id of a multisell list, the product's
     * item template id in a buy list, the product id of a limit shop. Not negative: a build may number entries from 0.
     */
    public long getEntryId() {
        return entryId;
    }

    /**
     * In the order the engine lists them. A buy-list price is the single ingredient "adena × price", already resolved
     * the way the engine charges it.
     */
    public List<ShopIngredient> getIngredients() {
        return ingredients;
    }

    public List<ShopProduct> getProducts() {
        return products;
    }

    /** Server-wide stock the entry starts with and refills to; {@code null} = no stock. */
    public @Nullable Long getStockCount() {
        return stockCount;
    }

    /** Refill period of {@code stockCount}; set only with it. */
    public @Nullable Integer getRestockDelaySec() {
        return restockDelaySec;
    }

    /** At most one per scope. */
    public List<ShopEntryLimit> getLimits() {
        return limits;
    }

    public Builder toBuilder() {
        return new Builder()
                .entryId(entryId)
                .ingredients(ingredients)
                .products(products)
                .stockCount(stockCount)
                .restockDelaySec(restockDelaySec)
                .limits(limits);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ShopEntry)) return false;
        ShopEntry that = (ShopEntry) o;
        return entryId == that.entryId
                && Objects.equals(ingredients, that.ingredients)
                && Objects.equals(products, that.products)
                && Objects.equals(stockCount, that.stockCount)
                && Objects.equals(restockDelaySec, that.restockDelaySec)
                && Objects.equals(limits, that.limits);
    }

    @Override
    public int hashCode() {
        return Objects.hash(entryId, ingredients, products, stockCount, restockDelaySec, limits);
    }

    @Override
    public String toString() {
        return "ShopEntry[entryId=" + entryId
                + ", ingredients=" + ingredients
                + ", products=" + products
                + ", stockCount=" + stockCount
                + ", restockDelaySec=" + restockDelaySec
                + ", limits=" + limits + "]";
    }

    public static final class Builder {
        private long entryId;
        private @Nullable List<ShopIngredient> ingredients;
        private @Nullable List<ShopProduct> products;
        private @Nullable Long stockCount;
        private @Nullable Integer restockDelaySec;
        private @Nullable List<ShopEntryLimit> limits;

        public Builder entryId(long entryId) {
            this.entryId = entryId;
            return this;
        }

        public Builder ingredients(@Nullable List<ShopIngredient> ingredients) {
            this.ingredients = ingredients;
            return this;
        }

        public Builder products(@Nullable List<ShopProduct> products) {
            this.products = products;
            return this;
        }

        public Builder stockCount(@Nullable Long stockCount) {
            this.stockCount = stockCount;
            return this;
        }

        public Builder restockDelaySec(@Nullable Integer restockDelaySec) {
            this.restockDelaySec = restockDelaySec;
            return this;
        }

        public Builder limits(@Nullable List<ShopEntryLimit> limits) {
            this.limits = limits;
            return this;
        }

        public ShopEntry build() {
            return new ShopEntry(entryId, ingredients, products, stockCount, restockDelaySec, limits);
        }
    }
}
