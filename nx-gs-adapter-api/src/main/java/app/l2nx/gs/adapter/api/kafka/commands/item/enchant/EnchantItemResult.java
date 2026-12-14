package app.l2nx.gs.adapter.api.kafka.commands.item.enchant;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.domain.item.EnchantFailureOutcome;
import app.l2nx.gs.adapter.api.domain.item.ReceivedItem;
import app.l2nx.gs.adapter.api.kafka.sync.db.item.ItemDbDto;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * {@code failureOutcome} is {@code null} iff {@code success}; {@code enchantLevel} is {@code null} iff the item was
 * destroyed. A success may leave the level unchanged at an engine cap. {@code observedAt} (host time) orders these rows
 * against the CDC rows of the same items; the newest wins.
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
    private final @Nullable Fee appFee;

    public EnchantItemResult(
            boolean success,
            @Nullable EnchantFailureOutcome failureOutcome,
            int previousEnchantLevel,
            @Nullable Integer enchantLevel,
            List<ReceivedItem> received,
            List<ItemDbDto> items,
            List<Long> deletedItemIds,
            Instant observedAt,
            @Nullable Fee appFee) {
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
        this.appFee = appFee;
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

    public List<ReceivedItem> getReceived() {
        return received;
    }

    /** Post-attempt rows of every item changed or created, the same rows db-sync publishes. */
    public List<ItemDbDto> getItems() {
        return items;
    }

    public List<Long> getDeletedItemIds() {
        return deletedItemIds;
    }

    public Instant getObservedAt() {
        return observedAt;
    }

    /** The app's fee of this attempt; {@code null} when none was taken. */
    public @Nullable Fee getAppFee() {
        return appFee;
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
                .observedAt(observedAt)
                .appFee(appFee);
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
                && Objects.equals(observedAt, that.observedAt)
                && Objects.equals(appFee, that.appFee);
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
                observedAt,
                appFee);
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
                + ", observedAt=" + observedAt
                + ", appFee=" + appFee + "]";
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
        private @Nullable Fee appFee;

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

        public Builder appFee(@Nullable Fee appFee) {
            this.appFee = appFee;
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
                    observedAt,
                    appFee);
        }
    }
}
