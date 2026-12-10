package app.l2nx.gs.adapter.api.kafka.commands.item.enchant.model;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** An item of the character the chosen scroll (and support item) can enchant now: the engine's own check passed. */
public final class EnchantTarget {

    private final long itemId;
    private final long itemTemplateId;
    private final int enchantLevel;
    private final @Nullable Double successChancePercent;

    public EnchantTarget(long itemId, long itemTemplateId, int enchantLevel, @Nullable Double successChancePercent) {
        if (itemId <= 0) {
            throw new IllegalArgumentException("itemId must be positive (got " + itemId + ")");
        }
        if (itemTemplateId <= 0) {
            throw new IllegalArgumentException("itemTemplateId must be positive (got " + itemTemplateId + ")");
        }
        if (enchantLevel < 0) {
            throw new IllegalArgumentException("enchantLevel must not be negative (got " + enchantLevel + ")");
        }
        if (successChancePercent != null && !(successChancePercent >= 0 && successChancePercent <= 100)) {
            throw new IllegalArgumentException(
                    "successChancePercent must be in 0..100 (got " + successChancePercent + ")");
        }
        this.itemId = itemId;
        this.itemTemplateId = itemTemplateId;
        this.enchantLevel = enchantLevel;
        this.successChancePercent = successChancePercent;
    }

    public long getItemId() {
        return itemId;
    }

    public long getItemTemplateId() {
        return itemTemplateId;
    }

    public int getEnchantLevel() {
        return enchantLevel;
    }

    /**
     * The chance the engine would use for this item with these materials and this character; {@code null} when the
     * host cannot tell it before an attempt (a headless protocol that does not disclose it).
     */
    public @Nullable Double getSuccessChancePercent() {
        return successChancePercent;
    }

    public Builder toBuilder() {
        return new Builder()
                .itemId(itemId)
                .itemTemplateId(itemTemplateId)
                .enchantLevel(enchantLevel)
                .successChancePercent(successChancePercent);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EnchantTarget)) return false;
        EnchantTarget that = (EnchantTarget) o;
        return itemId == that.itemId
                && itemTemplateId == that.itemTemplateId
                && enchantLevel == that.enchantLevel
                && Objects.equals(successChancePercent, that.successChancePercent);
    }

    @Override
    public int hashCode() {
        return Objects.hash(itemId, itemTemplateId, enchantLevel, successChancePercent);
    }

    @Override
    public String toString() {
        return "EnchantTarget[itemId=" + itemId
                + ", itemTemplateId=" + itemTemplateId
                + ", enchantLevel=" + enchantLevel
                + ", successChancePercent=" + successChancePercent + "]";
    }

    public static final class Builder {
        private long itemId;
        private long itemTemplateId;
        private int enchantLevel;
        private @Nullable Double successChancePercent;

        public Builder itemId(long itemId) {
            this.itemId = itemId;
            return this;
        }

        public Builder itemTemplateId(long itemTemplateId) {
            this.itemTemplateId = itemTemplateId;
            return this;
        }

        public Builder enchantLevel(int enchantLevel) {
            this.enchantLevel = enchantLevel;
            return this;
        }

        public Builder successChancePercent(@Nullable Double successChancePercent) {
            this.successChancePercent = successChancePercent;
            return this;
        }

        public EnchantTarget build() {
            return new EnchantTarget(itemId, itemTemplateId, enchantLevel, successChancePercent);
        }
    }
}
