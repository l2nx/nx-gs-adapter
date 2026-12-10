package app.l2nx.gs.adapter.api.spi.model.appsettings;

/** Enchanting an item of a character out of the game, with an enchant scroll and optionally an enchant support item. */
public final class ItemEnchantRules {

    private final boolean enabled;

    private ItemEnchantRules(Builder b) {
        this.enabled = b.enabled;
    }

    public boolean enabled() {
        return enabled;
    }

    Builder toBuilder() {
        return new Builder().enabled(enabled);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ItemEnchantRules)) return false;
        return enabled == ((ItemEnchantRules) o).enabled;
    }

    @Override
    public int hashCode() {
        return Boolean.hashCode(enabled);
    }

    @Override
    public String toString() {
        return "ItemEnchantRules[enabled=" + enabled + "]";
    }

    public static final class Builder {
        private boolean enabled;

        Builder() {}

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        ItemEnchantRules build() {
            return new ItemEnchantRules(this);
        }
    }
}
