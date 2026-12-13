package app.l2nx.gs.adapter.api.kafka.sync.gd.enchant;

import app.l2nx.gs.adapter.api.domain.item.EnchantFailureOutcome;
import app.l2nx.gs.adapter.api.domain.item.EnchantScrollType;
import app.l2nx.gs.adapter.api.domain.item.EtcItemType;
import app.l2nx.gs.adapter.api.domain.item.ItemGrade;
import app.l2nx.gs.adapter.api.domain.item.ItemType;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * An enchant scroll of the server's enchant registry; a record exists exactly for the items the engine accepts as one.
 *
 * <p>{@code targetItemType} is {@link ItemType#WEAPON} or {@link ItemType#ARMOR} (jewelry is armor).
 * {@code targetGrade} is a main grade and matches its whole family ({@code S} also takes {@code S80} and {@code S84});
 * {@link ItemGrade#NONE} means ungraded items only, never any grade. Both enchant levels are inclusive bounds of the
 * target's current level; {@code maxEnchantLevel} {@code null} means no cap. {@code decreaseSteps} is set exactly
 * when {@code failureOutcome} is {@link EnchantFailureOutcome#DECREASE}. A success adds {@code stepMin..stepMax}
 * levels. {@code targetItemTemplateIds} is every item template the engine accepts for the scroll, so empty means no
 * target; the enchant level is checked per item by the enchant commands.</p>
 *
 * <p>The base success chance and the level a {@code RESET} failure leaves depend on the item and the server, not on
 * the scroll, so they are not here: the enchant commands report them per item.</p>
 */
public final class EnchantScroll {

    private final int itemTemplateId;
    private final ItemType targetItemType;
    private final EnchantScrollType type;
    private final EnchantFailureOutcome failureOutcome;
    private final @Nullable Integer decreaseSteps;
    private final ItemGrade targetGrade;
    private final int minEnchantLevel;
    private final @Nullable Integer maxEnchantLevel;
    private final int stepMin;
    private final int stepMax;
    private final List<Integer> targetItemTemplateIds;

    public EnchantScroll(
            int itemTemplateId,
            ItemType targetItemType,
            EnchantScrollType type,
            EnchantFailureOutcome failureOutcome,
            @Nullable Integer decreaseSteps,
            ItemGrade targetGrade,
            int minEnchantLevel,
            @Nullable Integer maxEnchantLevel,
            int stepMin,
            int stepMax,
            List<Integer> targetItemTemplateIds) {
        if (type == null) {
            throw new IllegalArgumentException("type is required");
        }
        if (failureOutcome == null) {
            throw new IllegalArgumentException("failureOutcome is required");
        }
        if ((failureOutcome == EnchantFailureOutcome.DECREASE) != (decreaseSteps != null)) {
            throw new IllegalArgumentException("decreaseSteps must be set exactly with DECREASE, got failureOutcome="
                    + failureOutcome + ", decreaseSteps=" + decreaseSteps);
        }
        if (decreaseSteps != null && decreaseSteps <= 0) {
            throw new IllegalArgumentException("decreaseSteps must be positive, got " + decreaseSteps);
        }
        EnchantTargets.enchantLevels(minEnchantLevel, maxEnchantLevel);
        if (stepMin < 1) {
            throw new IllegalArgumentException("stepMin must be at least 1, got " + stepMin);
        }
        if (stepMax < stepMin) {
            throw new IllegalArgumentException("stepMax " + stepMax + " is below stepMin " + stepMin);
        }
        this.itemTemplateId = EnchantTargets.itemTemplateId(itemTemplateId);
        this.targetItemType = EnchantTargets.targetItemType(targetItemType);
        this.type = type;
        this.failureOutcome = failureOutcome;
        this.decreaseSteps = decreaseSteps;
        this.targetGrade = EnchantTargets.targetGrade(targetGrade);
        this.minEnchantLevel = minEnchantLevel;
        this.maxEnchantLevel = maxEnchantLevel;
        this.stepMin = stepMin;
        this.stepMax = stepMax;
        this.targetItemTemplateIds = EnchantTargets.targetItemTemplateIds(targetItemTemplateIds);
    }

    public int getItemTemplateId() {
        return itemTemplateId;
    }

    public ItemType getTargetItemType() {
        return targetItemType;
    }

    public EnchantScrollType getType() {
        return type;
    }

    public EnchantFailureOutcome getFailureOutcome() {
        return failureOutcome;
    }

    public @Nullable Integer getDecreaseSteps() {
        return decreaseSteps;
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

    public int getStepMin() {
        return stepMin;
    }

    public int getStepMax() {
        return stepMax;
    }

    public List<Integer> getTargetItemTemplateIds() {
        return targetItemTemplateIds;
    }

    /**
     * The item subtype of this scroll's item template; the host's item-template provider sends exactly this value and
     * never computes an enchant subtype itself. Derived, not a wire field.
     */
    public EtcItemType etcItemType() {
        return targetItemType == ItemType.WEAPON ? EtcItemType.ENCHANT_SCROLL_WEAPON : EtcItemType.ENCHANT_SCROLL_ARMOR;
    }

    public Builder toBuilder() {
        return new Builder()
                .itemTemplateId(itemTemplateId)
                .targetItemType(targetItemType)
                .type(type)
                .failureOutcome(failureOutcome)
                .decreaseSteps(decreaseSteps)
                .targetGrade(targetGrade)
                .minEnchantLevel(minEnchantLevel)
                .maxEnchantLevel(maxEnchantLevel)
                .stepMin(stepMin)
                .stepMax(stepMax)
                .targetItemTemplateIds(targetItemTemplateIds);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EnchantScroll)) return false;
        EnchantScroll that = (EnchantScroll) o;
        return itemTemplateId == that.itemTemplateId
                && targetItemType == that.targetItemType
                && type == that.type
                && failureOutcome == that.failureOutcome
                && Objects.equals(decreaseSteps, that.decreaseSteps)
                && targetGrade == that.targetGrade
                && minEnchantLevel == that.minEnchantLevel
                && Objects.equals(maxEnchantLevel, that.maxEnchantLevel)
                && stepMin == that.stepMin
                && stepMax == that.stepMax
                && targetItemTemplateIds.equals(that.targetItemTemplateIds);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                itemTemplateId,
                targetItemType,
                type,
                failureOutcome,
                decreaseSteps,
                targetGrade,
                minEnchantLevel,
                maxEnchantLevel,
                stepMin,
                stepMax,
                targetItemTemplateIds);
    }

    @Override
    public String toString() {
        return "EnchantScroll[itemTemplateId=" + itemTemplateId + ", targetItemType=" + targetItemType + ", type="
                + type + ", failureOutcome=" + failureOutcome + ", decreaseSteps=" + decreaseSteps + ", targetGrade="
                + targetGrade + ", minEnchantLevel=" + minEnchantLevel + ", maxEnchantLevel=" + maxEnchantLevel
                + ", stepMin=" + stepMin + ", stepMax=" + stepMax + ", targetItemTemplateIds="
                + targetItemTemplateIds.size() + "]";
    }

    public static final class Builder {
        private int itemTemplateId;
        private @Nullable ItemType targetItemType;
        private @Nullable EnchantScrollType type;
        private @Nullable EnchantFailureOutcome failureOutcome;
        private @Nullable Integer decreaseSteps;
        private @Nullable ItemGrade targetGrade;
        private int minEnchantLevel;
        private @Nullable Integer maxEnchantLevel;
        private int stepMin;
        private int stepMax;
        private @Nullable List<Integer> targetItemTemplateIds = Collections.emptyList();

        public Builder itemTemplateId(int itemTemplateId) {
            this.itemTemplateId = itemTemplateId;
            return this;
        }

        public Builder targetItemType(@Nullable ItemType targetItemType) {
            this.targetItemType = targetItemType;
            return this;
        }

        public Builder type(@Nullable EnchantScrollType type) {
            this.type = type;
            return this;
        }

        public Builder failureOutcome(@Nullable EnchantFailureOutcome failureOutcome) {
            this.failureOutcome = failureOutcome;
            return this;
        }

        public Builder decreaseSteps(@Nullable Integer decreaseSteps) {
            this.decreaseSteps = decreaseSteps;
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

        public Builder stepMin(int stepMin) {
            this.stepMin = stepMin;
            return this;
        }

        public Builder stepMax(int stepMax) {
            this.stepMax = stepMax;
            return this;
        }

        public Builder targetItemTemplateIds(@Nullable List<Integer> targetItemTemplateIds) {
            this.targetItemTemplateIds = targetItemTemplateIds;
            return this;
        }

        public EnchantScroll build() {
            return new EnchantScroll(
                    itemTemplateId,
                    targetItemType,
                    type,
                    failureOutcome,
                    decreaseSteps,
                    targetGrade,
                    minEnchantLevel,
                    maxEnchantLevel,
                    stepMin,
                    stepMax,
                    targetItemTemplateIds);
        }
    }
}
