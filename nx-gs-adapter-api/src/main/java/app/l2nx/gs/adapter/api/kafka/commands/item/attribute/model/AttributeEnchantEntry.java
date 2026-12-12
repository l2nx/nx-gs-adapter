package app.l2nx.gs.adapter.api.kafka.commands.item.attribute.model;

import app.l2nx.gs.adapter.api.domain.Attribute;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * An item and stone pair of the character that fits now: the engine's own pre-attempt check passed for it. A pair at
 * its cap is no entry, so {@code power < nextPower <= maxPower} always holds.
 */
public final class AttributeEnchantEntry {

    private final long itemId;
    private final long itemTemplateId;
    private final long stoneItemId;
    private final long stoneItemTemplateId;
    private final Attribute attribute;
    private final int power;
    private final int nextPower;
    private final int maxPower;
    private final @Nullable Double successChancePercent;

    public AttributeEnchantEntry(
            long itemId,
            long itemTemplateId,
            long stoneItemId,
            long stoneItemTemplateId,
            Attribute attribute,
            int power,
            int nextPower,
            int maxPower,
            @Nullable Double successChancePercent) {
        requirePositive(itemId, "itemId");
        requirePositive(itemTemplateId, "itemTemplateId");
        requirePositive(stoneItemId, "stoneItemId");
        requirePositive(stoneItemTemplateId, "stoneItemTemplateId");
        if (power < 0) {
            throw new IllegalArgumentException("power must not be negative (got " + power + ")");
        }
        if (nextPower <= power || nextPower > maxPower) {
            throw new IllegalArgumentException("nextPower must be above power and at most maxPower (power=" + power
                    + ", nextPower=" + nextPower + ", maxPower=" + maxPower + ")");
        }
        if (successChancePercent != null && !(successChancePercent >= 0 && successChancePercent <= 100)) {
            throw new IllegalArgumentException(
                    "successChancePercent must be in 0..100 (got " + successChancePercent + ")");
        }
        this.itemId = itemId;
        this.itemTemplateId = itemTemplateId;
        this.stoneItemId = stoneItemId;
        this.stoneItemTemplateId = stoneItemTemplateId;
        this.attribute = Objects.requireNonNull(attribute, "attribute");
        this.power = power;
        this.nextPower = nextPower;
        this.maxPower = maxPower;
        this.successChancePercent = successChancePercent;
    }

    private static void requirePositive(long value, String field) {
        if (value <= 0) {
            throw new IllegalArgumentException(field + " must be positive (got " + value + ")");
        }
    }

    public long getItemId() {
        return itemId;
    }

    public long getItemTemplateId() {
        return itemTemplateId;
    }

    public long getStoneItemId() {
        return stoneItemId;
    }

    public long getStoneItemTemplateId() {
        return stoneItemTemplateId;
    }

    /** The attribute that lands on the item: the stone's own on a weapon, its opposite on an armor, as the engine says. */
    public Attribute getAttribute() {
        return attribute;
    }

    /** The item's current power of {@link #getAttribute()}; {@code 0} when the item does not carry it. */
    public int getPower() {
        return power;
    }

    /** The power after one successful attempt with this stone: the engine's step for this item and power. */
    public int getNextPower() {
        return nextPower;
    }

    /** The cap this stone can raise the power to on this item, with the server's configuration applied. */
    public int getMaxPower() {
        return maxPower;
    }

    /**
     * The chance one attempt succeeds for this character, every engine bonus included; {@code null} when the host
     * cannot disclose it before an attempt.
     */
    public @Nullable Double getSuccessChancePercent() {
        return successChancePercent;
    }

    public Builder toBuilder() {
        return new Builder()
                .itemId(itemId)
                .itemTemplateId(itemTemplateId)
                .stoneItemId(stoneItemId)
                .stoneItemTemplateId(stoneItemTemplateId)
                .attribute(attribute)
                .power(power)
                .nextPower(nextPower)
                .maxPower(maxPower)
                .successChancePercent(successChancePercent);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AttributeEnchantEntry)) return false;
        AttributeEnchantEntry that = (AttributeEnchantEntry) o;
        return itemId == that.itemId
                && itemTemplateId == that.itemTemplateId
                && stoneItemId == that.stoneItemId
                && stoneItemTemplateId == that.stoneItemTemplateId
                && attribute == that.attribute
                && power == that.power
                && nextPower == that.nextPower
                && maxPower == that.maxPower
                && Objects.equals(successChancePercent, that.successChancePercent);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                itemId,
                itemTemplateId,
                stoneItemId,
                stoneItemTemplateId,
                attribute,
                power,
                nextPower,
                maxPower,
                successChancePercent);
    }

    @Override
    public String toString() {
        return "AttributeEnchantEntry[itemId=" + itemId
                + ", itemTemplateId=" + itemTemplateId
                + ", stoneItemId=" + stoneItemId
                + ", stoneItemTemplateId=" + stoneItemTemplateId
                + ", attribute=" + attribute
                + ", power=" + power
                + ", nextPower=" + nextPower
                + ", maxPower=" + maxPower
                + ", successChancePercent=" + successChancePercent + "]";
    }

    public static final class Builder {
        private long itemId;
        private long itemTemplateId;
        private long stoneItemId;
        private long stoneItemTemplateId;
        private @Nullable Attribute attribute;
        private int power;
        private int nextPower;
        private int maxPower;
        private @Nullable Double successChancePercent;

        public Builder itemId(long itemId) {
            this.itemId = itemId;
            return this;
        }

        public Builder itemTemplateId(long itemTemplateId) {
            this.itemTemplateId = itemTemplateId;
            return this;
        }

        public Builder stoneItemId(long stoneItemId) {
            this.stoneItemId = stoneItemId;
            return this;
        }

        public Builder stoneItemTemplateId(long stoneItemTemplateId) {
            this.stoneItemTemplateId = stoneItemTemplateId;
            return this;
        }

        public Builder attribute(@Nullable Attribute attribute) {
            this.attribute = attribute;
            return this;
        }

        public Builder power(int power) {
            this.power = power;
            return this;
        }

        public Builder nextPower(int nextPower) {
            this.nextPower = nextPower;
            return this;
        }

        public Builder maxPower(int maxPower) {
            this.maxPower = maxPower;
            return this;
        }

        public Builder successChancePercent(@Nullable Double successChancePercent) {
            this.successChancePercent = successChancePercent;
            return this;
        }

        public AttributeEnchantEntry build() {
            return new AttributeEnchantEntry(
                    itemId,
                    itemTemplateId,
                    stoneItemId,
                    stoneItemTemplateId,
                    attribute,
                    power,
                    nextPower,
                    maxPower,
                    successChancePercent);
        }
    }
}
