package app.l2nx.gs.adapter.api.kafka.sync.gd.shop;

import app.l2nx.gs.adapter.api.domain.shop.ShopType;
import app.l2nx.gs.adapter.api.localization.LocalizedText;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Identified by {@code type} and {@code id} together: a multisell list and a buy list may share a number. Gson
 * bypasses the constructor checks, so a consumer re-checks.
 */
public final class Shop {

    private final ShopType type;
    private final int id;
    private final @Nullable LocalizedText name;
    private final boolean taxed;
    private final boolean keepEnchantLevel;
    private final List<ShopEntry> entries;
    private final List<ShopOpener> openers;

    public Shop(
            ShopType type,
            int id,
            @Nullable LocalizedText name,
            boolean taxed,
            boolean keepEnchantLevel,
            List<ShopEntry> entries,
            List<ShopOpener> openers) {
        if (type == null) {
            throw new IllegalArgumentException("type is required");
        }
        if (id <= 0) {
            throw new IllegalArgumentException("id must be positive (got " + id + ")");
        }
        this.type = type;
        this.id = id;
        this.name = name;
        this.taxed = taxed;
        this.keepEnchantLevel = keepEnchantLevel;
        this.entries = ShopLists.freeze(entries, "entries");
        this.openers = ShopLists.freeze(openers, "openers");
        Set<Long> entryIds = new HashSet<Long>();
        for (ShopEntry entry : this.entries) {
            if (!entryIds.add(entry.getEntryId())) {
                throw new IllegalArgumentException("entries repeat entryId " + entry.getEntryId());
            }
        }
    }

    public ShopType getType() {
        return type;
    }

    /** The engine's id of the list within its type; for {@code LIMIT_SHOP} the shop code of the client protocol. */
    public int getId() {
        return id;
    }

    /** What the game shows for the shop (a button or window caption); {@code null} when it has none. */
    public @Nullable LocalizedText getName() {
        return name;
    }

    /** An in-game purchase pays the castle tax. */
    public boolean isTaxed() {
        return taxed;
    }

    /** A product takes the enchant level of the matching ingredient. */
    public boolean isKeepEnchantLevel() {
        return keepEnchantLevel;
    }

    public List<ShopEntry> getEntries() {
        return entries;
    }

    /** Empty: the shop exists in the engine but no player can open it. */
    public List<ShopOpener> getOpeners() {
        return openers;
    }

    public Builder toBuilder() {
        return new Builder()
                .type(type)
                .id(id)
                .name(name)
                .taxed(taxed)
                .keepEnchantLevel(keepEnchantLevel)
                .entries(entries)
                .openers(openers);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Shop)) return false;
        Shop that = (Shop) o;
        return id == that.id
                && taxed == that.taxed
                && keepEnchantLevel == that.keepEnchantLevel
                && type == that.type
                && Objects.equals(name, that.name)
                && Objects.equals(entries, that.entries)
                && Objects.equals(openers, that.openers);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, id, name, taxed, keepEnchantLevel, entries, openers);
    }

    @Override
    public String toString() {
        return "Shop[type=" + type
                + ", id=" + id
                + ", name=" + name
                + ", taxed=" + taxed
                + ", keepEnchantLevel=" + keepEnchantLevel
                + ", entries=" + entries
                + ", openers=" + openers + "]";
    }

    public static final class Builder {
        private @Nullable ShopType type;
        private int id;
        private @Nullable LocalizedText name;
        private boolean taxed;
        private boolean keepEnchantLevel;
        private @Nullable List<ShopEntry> entries;
        private @Nullable List<ShopOpener> openers;

        public Builder type(@Nullable ShopType type) {
            this.type = type;
            return this;
        }

        public Builder id(int id) {
            this.id = id;
            return this;
        }

        public Builder name(@Nullable LocalizedText name) {
            this.name = name;
            return this;
        }

        public Builder taxed(boolean taxed) {
            this.taxed = taxed;
            return this;
        }

        public Builder keepEnchantLevel(boolean keepEnchantLevel) {
            this.keepEnchantLevel = keepEnchantLevel;
            return this;
        }

        public Builder entries(@Nullable List<ShopEntry> entries) {
            this.entries = entries;
            return this;
        }

        public Builder openers(@Nullable List<ShopOpener> openers) {
            this.openers = openers;
            return this;
        }

        public Shop build() {
            return new Shop(type, id, name, taxed, keepEnchantLevel, entries, openers);
        }
    }
}
