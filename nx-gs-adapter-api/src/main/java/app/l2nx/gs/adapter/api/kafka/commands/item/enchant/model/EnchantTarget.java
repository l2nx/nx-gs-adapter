package app.l2nx.gs.adapter.api.kafka.commands.item.enchant.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** An item of the character the chosen scroll can enchant now: the engine's own check passed. */
public final class EnchantTarget {

    private final long itemId;
    private final long itemTemplateId;
    private final int enchantLevel;
    private final @Nullable Double successChancePercent;
    private final @Nullable Boolean safe;
    private final @Nullable List<EnchantSupportOption> supportOptions;

    public EnchantTarget(
            long itemId,
            long itemTemplateId,
            int enchantLevel,
            @Nullable Double successChancePercent,
            @Nullable Boolean safe,
            @Nullable List<EnchantSupportOption> supportOptions) {
        if (itemId <= 0) {
            throw new IllegalArgumentException("itemId must be positive (got " + itemId + ")");
        }
        if (itemTemplateId <= 0) {
            throw new IllegalArgumentException("itemTemplateId must be positive (got " + itemTemplateId + ")");
        }
        if (enchantLevel < 0) {
            throw new IllegalArgumentException("enchantLevel must not be negative (got " + enchantLevel + ")");
        }
        requireChance(successChancePercent);
        this.itemId = itemId;
        this.itemTemplateId = itemTemplateId;
        this.enchantLevel = enchantLevel;
        this.successChancePercent = successChancePercent;
        this.safe = safe;
        if (supportOptions != null) {
            // contains(null) throws on immutable lists, so scan by hand.
            for (EnchantSupportOption option : supportOptions) {
                Objects.requireNonNull(option, "supportOptions must not hold null");
            }
        }
        this.supportOptions = supportOptions == null
                ? null
                : Collections.unmodifiableList(new ArrayList<EnchantSupportOption>(supportOptions));
    }

    static void requireChance(@Nullable Double successChancePercent) {
        if (successChancePercent != null && !(successChancePercent >= 0 && successChancePercent <= 100)) {
            throw new IllegalArgumentException(
                    "successChancePercent must be in 0..100 (got " + successChancePercent + ")");
        }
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
     * The chance the engine would use for this item with this scroll, without a support item, and this character;
     * {@code null} when the host cannot tell it before an attempt (a headless protocol that does not disclose it).
     */
    public @Nullable Double getSuccessChancePercent() {
        return successChancePercent;
    }

    /**
     * {@code true} when this attempt without a support item cannot fail (the engine's chance is 100), told even when
     * the chance itself is not disclosed; {@code null} when the host does not tell it (a headless protocol, or a host
     * that predates the field).
     */
    public @Nullable Boolean getSafe() {
        return safe;
    }

    /**
     * Every support item stack the engine accepts with this scroll on this item; empty when none fits, {@code null}
     * when the host does not disclose them (a headless protocol, or a host that predates the field).
     */
    public @Nullable List<EnchantSupportOption> getSupportOptions() {
        return supportOptions;
    }

    public Builder toBuilder() {
        return new Builder()
                .itemId(itemId)
                .itemTemplateId(itemTemplateId)
                .enchantLevel(enchantLevel)
                .successChancePercent(successChancePercent)
                .safe(safe)
                .supportOptions(supportOptions);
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
                && Objects.equals(successChancePercent, that.successChancePercent)
                && Objects.equals(safe, that.safe)
                && Objects.equals(supportOptions, that.supportOptions);
    }

    @Override
    public int hashCode() {
        return Objects.hash(itemId, itemTemplateId, enchantLevel, successChancePercent, safe, supportOptions);
    }

    @Override
    public String toString() {
        return "EnchantTarget[itemId=" + itemId
                + ", itemTemplateId=" + itemTemplateId
                + ", enchantLevel=" + enchantLevel
                + ", successChancePercent=" + successChancePercent
                + ", safe=" + safe
                + ", supportOptions=" + supportOptions + "]";
    }

    public static final class Builder {
        private long itemId;
        private long itemTemplateId;
        private int enchantLevel;
        private @Nullable Double successChancePercent;
        private @Nullable Boolean safe;
        private @Nullable List<EnchantSupportOption> supportOptions;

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

        public Builder safe(@Nullable Boolean safe) {
            this.safe = safe;
            return this;
        }

        public Builder supportOptions(@Nullable List<EnchantSupportOption> supportOptions) {
            this.supportOptions = supportOptions;
            return this;
        }

        public EnchantTarget build() {
            return new EnchantTarget(itemId, itemTemplateId, enchantLevel, successChancePercent, safe, supportOptions);
        }
    }
}
