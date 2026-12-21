package app.l2nx.gs.adapter.api.kafka.commands.shop.model;

import app.l2nx.gs.adapter.api.domain.shop.ShopIngredient;
import app.l2nx.gs.adapter.api.kafka.commands.shop.ShopArguments;
import app.l2nx.gs.adapter.api.kafka.sync.gd.shop.ShopProduct;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

public final class ShopEntrySnapshot {

    private final long entryId;
    private final List<ShopIngredient> ingredients;
    private final List<ShopProduct> products;
    private final @Nullable Long stockCount;

    public ShopEntrySnapshot(
            long entryId, List<ShopIngredient> ingredients, List<ShopProduct> products, @Nullable Long stockCount) {
        ShopArguments.requireEntryId(entryId);
        if (stockCount != null && stockCount < 0L) {
            throw new IllegalArgumentException("stockCount must not be negative (got " + stockCount + ")");
        }
        this.entryId = entryId;
        this.ingredients = ShopArguments.freezeNonEmpty(ingredients, "ingredients");
        this.products = ShopArguments.freezeNonEmpty(products, "products");
        this.stockCount = stockCount;
    }

    /** In a buy list the product's item template id. */
    public long getEntryId() {
        return entryId;
    }

    /** Of one purchase; in a buy list the single ingredient is adena at the price with the tax. */
    public List<ShopIngredient> getIngredients() {
        return ingredients;
    }

    public List<ShopProduct> getProducts() {
        return products;
    }

    /** {@code null}: unlimited. */
    public @Nullable Long getStockCount() {
        return stockCount;
    }

    public Builder toBuilder() {
        return new Builder()
                .entryId(entryId)
                .ingredients(ingredients)
                .products(products)
                .stockCount(stockCount);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ShopEntrySnapshot)) return false;
        ShopEntrySnapshot that = (ShopEntrySnapshot) o;
        return entryId == that.entryId
                && Objects.equals(ingredients, that.ingredients)
                && Objects.equals(products, that.products)
                && Objects.equals(stockCount, that.stockCount);
    }

    @Override
    public int hashCode() {
        return Objects.hash(entryId, ingredients, products, stockCount);
    }

    @Override
    public String toString() {
        return "ShopEntrySnapshot[entryId=" + entryId + ", ingredients=" + ingredients + ", products=" + products
                + ", stockCount=" + stockCount + "]";
    }

    public static final class Builder {
        private long entryId;
        private @Nullable List<ShopIngredient> ingredients;
        private @Nullable List<ShopProduct> products;
        private @Nullable Long stockCount;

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

        public ShopEntrySnapshot build() {
            return new ShopEntrySnapshot(entryId, ingredients, products, stockCount);
        }
    }
}
