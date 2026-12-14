package app.l2nx.gs.adapter.api.kafka.commands.item.attribute;

import app.l2nx.gs.adapter.api.domain.Attribute;
import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.domain.item.ReceivedItem;
import app.l2nx.gs.adapter.api.kafka.commands.item.attribute.model.AttributeEnchantStopReason;
import app.l2nx.gs.adapter.api.kafka.sync.db.item.ItemDbDto;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * One batch outcome: {@code power >= previousPower} and {@code successCount + failCount} is in {@code 1..count}.
 * {@code observedAt} (host time) orders it against CDC rows of the same items; the newest wins.
 */
public final class EnchantItemAttributeResult {

    private final Attribute attribute;
    private final int previousPower;
    private final int power;
    private final int successCount;
    private final int failCount;
    private final AttributeEnchantStopReason stopReason;
    private final List<ReceivedItem> received;
    private final List<ItemDbDto> items;
    private final List<Long> deletedItemIds;
    private final Instant observedAt;
    private final @Nullable Fee appFee;

    public EnchantItemAttributeResult(
            Attribute attribute,
            int previousPower,
            int power,
            int successCount,
            int failCount,
            AttributeEnchantStopReason stopReason,
            List<ReceivedItem> received,
            List<ItemDbDto> items,
            List<Long> deletedItemIds,
            Instant observedAt,
            @Nullable Fee appFee) {
        if (previousPower < 0) {
            throw new IllegalArgumentException("previousPower must not be negative (got " + previousPower + ")");
        }
        if (power < previousPower) {
            throw new IllegalArgumentException(
                    "power must not be below previousPower (previousPower=" + previousPower + ", power=" + power + ")");
        }
        if (successCount < 0 || failCount < 0) {
            throw new IllegalArgumentException("successCount and failCount must not be negative (successCount="
                    + successCount + ", failCount=" + failCount + ")");
        }
        if (successCount + failCount == 0) {
            throw new IllegalArgumentException("a batch runs at least one attempt");
        }
        this.attribute = Objects.requireNonNull(attribute, "attribute");
        this.previousPower = previousPower;
        this.power = power;
        this.successCount = successCount;
        this.failCount = failCount;
        this.stopReason = Objects.requireNonNull(stopReason, "stopReason");
        this.received = AttributeArguments.freeze(received, "received");
        this.items = AttributeArguments.freeze(items, "items");
        this.deletedItemIds = AttributeArguments.freeze(deletedItemIds, "deletedItemIds");
        this.observedAt = Objects.requireNonNull(observedAt, "observedAt");
        this.appFee = appFee;
    }

    /** The attribute the batch raised: on an armor the stone's opposite, as the engine decides. */
    public Attribute getAttribute() {
        return attribute;
    }

    /** {@code 0}: the item did not carry the attribute before the batch. */
    public int getPreviousPower() {
        return previousPower;
    }

    public int getPower() {
        return power;
    }

    public int getSuccessCount() {
        return successCount;
    }

    public int getFailCount() {
        return failCount;
    }

    public AttributeEnchantStopReason getStopReason() {
        return stopReason;
    }

    public List<ReceivedItem> getReceived() {
        return received;
    }

    /** Post-batch rows of every item changed or created, the same rows db-sync publishes. */
    public List<ItemDbDto> getItems() {
        return items;
    }

    public List<Long> getDeletedItemIds() {
        return deletedItemIds;
    }

    public Instant getObservedAt() {
        return observedAt;
    }

    /** The app's fee summed over every attempt of the batch; {@code null} when none was taken. */
    public @Nullable Fee getAppFee() {
        return appFee;
    }

    public Builder toBuilder() {
        return new Builder()
                .attribute(attribute)
                .previousPower(previousPower)
                .power(power)
                .successCount(successCount)
                .failCount(failCount)
                .stopReason(stopReason)
                .received(received)
                .items(items)
                .deletedItemIds(deletedItemIds)
                .observedAt(observedAt)
                .appFee(appFee);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EnchantItemAttributeResult)) return false;
        EnchantItemAttributeResult that = (EnchantItemAttributeResult) o;
        return previousPower == that.previousPower
                && power == that.power
                && successCount == that.successCount
                && failCount == that.failCount
                && attribute == that.attribute
                && stopReason == that.stopReason
                && Objects.equals(received, that.received)
                && Objects.equals(items, that.items)
                && Objects.equals(deletedItemIds, that.deletedItemIds)
                && Objects.equals(observedAt, that.observedAt)
                && Objects.equals(appFee, that.appFee);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                attribute,
                previousPower,
                power,
                successCount,
                failCount,
                stopReason,
                received,
                items,
                deletedItemIds,
                observedAt,
                appFee);
    }

    @Override
    public String toString() {
        return "EnchantItemAttributeResult[attribute=" + attribute
                + ", previousPower=" + previousPower
                + ", power=" + power
                + ", successCount=" + successCount
                + ", failCount=" + failCount
                + ", stopReason=" + stopReason
                + ", received=" + received
                + ", items=" + items
                + ", deletedItemIds=" + deletedItemIds
                + ", observedAt=" + observedAt
                + ", appFee=" + appFee + "]";
    }

    public static final class Builder {
        private @Nullable Attribute attribute;
        private int previousPower;
        private int power;
        private int successCount;
        private int failCount;
        private @Nullable AttributeEnchantStopReason stopReason;
        private @Nullable List<ReceivedItem> received;
        private @Nullable List<ItemDbDto> items;
        private @Nullable List<Long> deletedItemIds;
        private @Nullable Instant observedAt;
        private @Nullable Fee appFee;

        public Builder attribute(@Nullable Attribute attribute) {
            this.attribute = attribute;
            return this;
        }

        public Builder previousPower(int previousPower) {
            this.previousPower = previousPower;
            return this;
        }

        public Builder power(int power) {
            this.power = power;
            return this;
        }

        public Builder successCount(int successCount) {
            this.successCount = successCount;
            return this;
        }

        public Builder failCount(int failCount) {
            this.failCount = failCount;
            return this;
        }

        public Builder stopReason(@Nullable AttributeEnchantStopReason stopReason) {
            this.stopReason = stopReason;
            return this;
        }

        public Builder received(@Nullable List<ReceivedItem> received) {
            this.received = received;
            return this;
        }

        public Builder items(@Nullable List<ItemDbDto> items) {
            this.items = items;
            return this;
        }

        public Builder deletedItemIds(@Nullable List<Long> deletedItemIds) {
            this.deletedItemIds = deletedItemIds;
            return this;
        }

        public Builder observedAt(@Nullable Instant observedAt) {
            this.observedAt = observedAt;
            return this;
        }

        public Builder appFee(@Nullable Fee appFee) {
            this.appFee = appFee;
            return this;
        }

        public EnchantItemAttributeResult build() {
            return new EnchantItemAttributeResult(
                    attribute,
                    previousPower,
                    power,
                    successCount,
                    failCount,
                    stopReason,
                    received,
                    items,
                    deletedItemIds,
                    observedAt,
                    appFee);
        }
    }
}
