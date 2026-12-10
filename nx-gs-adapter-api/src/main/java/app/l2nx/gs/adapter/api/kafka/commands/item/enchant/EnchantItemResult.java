package app.l2nx.gs.adapter.api.kafka.commands.item.enchant;

import app.l2nx.gs.adapter.api.kafka.commands.item.enchant.model.EnchantFailureOutcome;
import app.l2nx.gs.adapter.api.kafka.commands.item.enchant.model.ReceivedItem;
import app.l2nx.gs.adapter.api.kafka.sync.db.item.ItemDbDto;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Outcome of one enchant attempt, exactly as the engine decided it. {@code failureOutcome} is {@code null} iff
 * {@code success}; {@code enchantLevel} is {@code null} iff the item was destroyed. A success may leave the level
 * unchanged when the engine clamps it at a cap. {@code observedAt} (host time) orders the rows against the CDC rows of
 * the same items; the newest observation wins.
 */
public final class EnchantItemResult {

    private final boolean success;
    private final @Nullable EnchantFailureOutcome failureOutcome;
    private final int previousEnchantLevel;
    private final @Nullable Integer enchantLevel;
    private final List<ReceivedItem> received;
    private final List<ItemDbDto> items;
    private final List<Long> deletedItemIds;
    private final Instant observedAt;

    public EnchantItemResult(
            boolean success,
            @Nullable EnchantFailureOutcome failureOutcome,
            int previousEnchantLevel,
            @Nullable Integer enchantLevel,
            List<ReceivedItem> received,
            List<ItemDbDto> items,
            List<Long> deletedItemIds,
            Instant observedAt) {
        if (success == (failureOutcome != null)) {
            throw new IllegalArgumentException("failureOutcome must be null iff success (success=" + success
                    + ", failureOutcome=" + failureOutcome + ")");
        }
        if ((failureOutcome == EnchantFailureOutcome.DESTROY) != (enchantLevel == null)) {
            throw new IllegalArgumentException(
                    "enchantLevel must be null iff failureOutcome is DESTROY (failureOutcome=" + failureOutcome
                            + ", enchantLevel=" + enchantLevel + ")");
        }
        this.success = success;
        this.failureOutcome = failureOutcome;
        this.previousEnchantLevel = previousEnchantLevel;
        this.enchantLevel = enchantLevel;
        this.received = EnchantArguments.freeze(received, "received");
        this.items = EnchantArguments.freeze(items, "items");
        this.deletedItemIds = EnchantArguments.freeze(deletedItemIds, "deletedItemIds");
        this.observedAt = Objects.requireNonNull(observedAt, "observedAt");
    }

    public boolean isSuccess() {
        return success;
    }

    public @Nullable EnchantFailureOutcome getFailureOutcome() {
        return failureOutcome;
    }

    public int getPreviousEnchantLevel() {
        return previousEnchantLevel;
    }

    public @Nullable Integer getEnchantLevel() {
        return enchantLevel;
    }

    /** Empty when the attempt gave nothing. */
    public List<ReceivedItem> getReceived() {
        return received;
    }

    /**
     * The rows after the attempt of every item it changed or created (the item, the scroll and support remainders, the
     * crystal stack): the same rows db-sync publishes for them.
     */
    public List<ItemDbDto> getItems() {
        return items;
    }

    /** Instances the attempt deleted: the destroyed item, exhausted scroll or support stacks. */
    public List<Long> getDeletedItemIds() {
        return deletedItemIds;
    }

    public Instant getObservedAt() {
        return observedAt;
    }

    public Builder toBuilder() {
        return new Builder()
                .success(success)
                .failureOutcome(failureOutcome)
                .previousEnchantLevel(previousEnchantLevel)
                .enchantLevel(enchantLevel)
                .received(received)
                .items(items)
                .deletedItemIds(deletedItemIds)
                .observedAt(observedAt);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EnchantItemResult)) return false;
        EnchantItemResult that = (EnchantItemResult) o;
        return success == that.success
                && previousEnchantLevel == that.previousEnchantLevel
                && failureOutcome == that.failureOutcome
                && Objects.equals(enchantLevel, that.enchantLevel)
                && Objects.equals(received, that.received)
                && Objects.equals(items, that.items)
                && Objects.equals(deletedItemIds, that.deletedItemIds)
                && Objects.equals(observedAt, that.observedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                success,
                failureOutcome,
                previousEnchantLevel,
                enchantLevel,
                received,
                items,
                deletedItemIds,
                observedAt);
    }

    @Override
    public String toString() {
        return "EnchantItemResult[success=" + success
                + ", failureOutcome=" + failureOutcome
                + ", previousEnchantLevel=" + previousEnchantLevel
                + ", enchantLevel=" + enchantLevel
                + ", received=" + received
                + ", items=" + items
                + ", deletedItemIds=" + deletedItemIds
                + ", observedAt=" + observedAt + "]";
    }

    public static final class Builder {
        private boolean success;
        private @Nullable EnchantFailureOutcome failureOutcome;
        private int previousEnchantLevel;
        private @Nullable Integer enchantLevel;
        private @Nullable List<ReceivedItem> received;
        private @Nullable List<ItemDbDto> items;
        private @Nullable List<Long> deletedItemIds;
        private @Nullable Instant observedAt;

        public Builder success(boolean success) {
            this.success = success;
            return this;
        }

        public Builder failureOutcome(@Nullable EnchantFailureOutcome failureOutcome) {
            this.failureOutcome = failureOutcome;
            return this;
        }

        public Builder previousEnchantLevel(int previousEnchantLevel) {
            this.previousEnchantLevel = previousEnchantLevel;
            return this;
        }

        public Builder enchantLevel(@Nullable Integer enchantLevel) {
            this.enchantLevel = enchantLevel;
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

        public EnchantItemResult build() {
            return new EnchantItemResult(
                    success,
                    failureOutcome,
                    previousEnchantLevel,
                    enchantLevel,
                    received,
                    items,
                    deletedItemIds,
                    observedAt);
        }
    }
}
