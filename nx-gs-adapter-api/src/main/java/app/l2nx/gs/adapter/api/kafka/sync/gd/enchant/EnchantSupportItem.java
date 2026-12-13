package app.l2nx.gs.adapter.api.kafka.sync.gd.enchant;

import app.l2nx.gs.adapter.api.domain.item.EtcItemType;
import app.l2nx.gs.adapter.api.domain.item.ItemGrade;
import app.l2nx.gs.adapter.api.domain.item.ItemType;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * An enchant support item of the server's enchant registry; a record exists exactly for the items the engine accepts
 * as one.
 *
 * <p>{@code targetItemType} is {@link ItemType#WEAPON} or {@link ItemType#ARMOR} (jewelry is armor).
 * {@code targetGrade} is a main grade and matches its whole family ({@code S} also takes {@code S80} and {@code S84});
 * {@link ItemGrade#NONE} means ungraded items only, never any grade. Both enchant levels are inclusive bounds of the
 * target's current level; {@code maxEnchantLevel} {@code null} means no cap. {@code targetItemTemplateIds} is
 * every item template the engine accepts for the support item, so empty means no target.</p>
 *
 * <p>{@code baseChanceBonusPercent} is a percent of the scroll's base success chance, not percentage points: the chance
 * grows by {@code base * baseChanceBonusPercent / 100}.</p>
 */
public final class EnchantSupportItem {

    private final int itemTemplateId;
    private final ItemType targetItemType;
    private final ItemGrade targetGrade;
    private final int minEnchantLevel;
    private final @Nullable Integer maxEnchantLevel;
    private final double baseChanceBonusPercent;
    private final List<Integer> targetItemTemplateIds;

    public EnchantSupportItem(
            int itemTemplateId,
            ItemType targetItemType,
            ItemGrade targetGrade,
            int minEnchantLevel,
            @Nullable Integer maxEnchantLevel,
            double baseChanceBonusPercent,
            List<Integer> targetItemTemplateIds) {
        EnchantTargets.enchantLevels(minEnchantLevel, maxEnchantLevel);
        if (!(baseChanceBonusPercent > 0.0 && baseChanceBonusPercent < Double.POSITIVE_INFINITY)) {
            throw new IllegalArgumentException(
                    "baseChanceBonusPercent must be a positive finite number, got " + baseChanceBonusPercent);
        }
        this.itemTemplateId = EnchantTargets.itemTemplateId(itemTemplateId);
        this.targetItemType = EnchantTargets.targetItemType(targetItemType);
        this.targetGrade = EnchantTargets.targetGrade(targetGrade);
        this.minEnchantLevel = minEnchantLevel;
        this.maxEnchantLevel = maxEnchantLevel;
        this.baseChanceBonusPercent = baseChanceBonusPercent;
        this.targetItemTemplateIds = EnchantTargets.targetItemTemplateIds(targetItemTemplateIds);
    }

    public int getItemTemplateId() {
        return itemTemplateId;
    }

    public ItemType getTargetItemType() {
        return targetItemType;
    }

    public ItemGrade getTargetGrade() {
        return targetGrade;
    }

    public int getMinEnchantLevel() {
        return minEnchantLevel;
    }

    public @Nullable Integer getMaxEnchantLevel() {
        return maxEnchantLevel;
    }

    public double getBaseChanceBonusPercent() {
        return baseChanceBonusPercent;
    }

    public List<Integer> getTargetItemTemplateIds() {
        return targetItemTemplateIds;
    }

    /**
     * The item subtype of this support item's item template; the host's item-template provider sends exactly this
     * value and never computes an enchant subtype itself. Derived, not a wire field.
     */
    public EtcItemType etcItemType() {
        return targetItemType == ItemType.WEAPON
                ? EtcItemType.ENCHANT_SUPPORT_ITEM_WEAPON
                : EtcItemType.ENCHANT_SUPPORT_ITEM_ARMOR;
    }

    public Builder toBuilder() {
        return new Builder()
                .itemTemplateId(itemTemplateId)
                .targetItemType(targetItemType)
                .targetGrade(targetGrade)
                .minEnchantLevel(minEnchantLevel)
                .maxEnchantLevel(maxEnchantLevel)
                .baseChanceBonusPercent(baseChanceBonusPercent)
                .targetItemTemplateIds(targetItemTemplateIds);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EnchantSupportItem)) return false;
        EnchantSupportItem that = (EnchantSupportItem) o;
        return itemTemplateId == that.itemTemplateId
                && targetItemType == that.targetItemType
                && targetGrade == that.targetGrade
                && minEnchantLevel == that.minEnchantLevel
                && Objects.equals(maxEnchantLevel, that.maxEnchantLevel)
                && Double.compare(baseChanceBonusPercent, that.baseChanceBonusPercent) == 0
                && targetItemTemplateIds.equals(that.targetItemTemplateIds);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                itemTemplateId,
                targetItemType,
                targetGrade,
                minEnchantLevel,
                maxEnchantLevel,
                baseChanceBonusPercent,
                targetItemTemplateIds);
    }

    @Override
    public String toString() {
        return "EnchantSupportItem[itemTemplateId=" + itemTemplateId + ", targetItemType=" + targetItemType
                + ", targetGrade=" + targetGrade + ", minEnchantLevel=" + minEnchantLevel + ", maxEnchantLevel="
                + maxEnchantLevel + ", baseChanceBonusPercent=" + baseChanceBonusPercent + ", targetItemTemplateIds="
                + targetItemTemplateIds.size() + "]";
    }

    public static final class Builder {
        private int itemTemplateId;
        private @Nullable ItemType targetItemType;
        private @Nullable ItemGrade targetGrade;
        private int minEnchantLevel;
        private @Nullable Integer maxEnchantLevel;
        private double baseChanceBonusPercent;
        private @Nullable List<Integer> targetItemTemplateIds = Collections.emptyList();

        public Builder itemTemplateId(int itemTemplateId) {
            this.itemTemplateId = itemTemplateId;
            return this;
        }

        public Builder targetItemType(@Nullable ItemType targetItemType) {
            this.targetItemType = targetItemType;
            return this;
        }

        public Builder targetGrade(@Nullable ItemGrade targetGrade) {
            this.targetGrade = targetGrade;
            return this;
        }

        public Builder minEnchantLevel(int minEnchantLevel) {
            this.minEnchantLevel = minEnchantLevel;
            return this;
        }

        public Builder maxEnchantLevel(@Nullable Integer maxEnchantLevel) {
            this.maxEnchantLevel = maxEnchantLevel;
            return this;
        }

        public Builder baseChanceBonusPercent(double baseChanceBonusPercent) {
            this.baseChanceBonusPercent = baseChanceBonusPercent;
            return this;
        }

        public Builder targetItemTemplateIds(@Nullable List<Integer> targetItemTemplateIds) {
            this.targetItemTemplateIds = targetItemTemplateIds;
            return this;
        }

        public EnchantSupportItem build() {
            return new EnchantSupportItem(
                    itemTemplateId,
                    targetItemType,
                    targetGrade,
                    minEnchantLevel,
                    maxEnchantLevel,
                    baseChanceBonusPercent,
                    targetItemTemplateIds);
        }
    }
}
