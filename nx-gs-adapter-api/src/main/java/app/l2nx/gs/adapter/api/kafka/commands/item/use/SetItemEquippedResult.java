package app.l2nx.gs.adapter.api.kafka.commands.item.use;

import app.l2nx.gs.adapter.api.kafka.sync.db.item.ItemDbDto;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** {@code observedAt} (host time) orders these rows against the CDC rows of the same items; the newest wins. */
public final class SetItemEquippedResult {

    private final List<ItemDbDto> items;
    private final List<Long> deletedItemIds;
    private final Instant observedAt;

    public SetItemEquippedResult(List<ItemDbDto> items, List<Long> deletedItemIds, Instant observedAt) {
        this.items = ItemUseArguments.freeze(items, "items");
        this.deletedItemIds = ItemUseArguments.freeze(deletedItemIds, "deletedItemIds");
        this.observedAt = Objects.requireNonNull(observedAt, "observedAt");
    }

    /** Rows of every item changed, the ones it pushed out of their slots included. */
    public List<ItemDbDto> getItems() {
        return items;
    }

    public List<Long> getDeletedItemIds() {
        return deletedItemIds;
    }

    public Instant getObservedAt() {
        return observedAt;
    }

    public Builder toBuilder() {
        return new Builder().items(items).deletedItemIds(deletedItemIds).observedAt(observedAt);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SetItemEquippedResult)) return false;
        SetItemEquippedResult that = (SetItemEquippedResult) o;
        return Objects.equals(items, that.items)
                && Objects.equals(deletedItemIds, that.deletedItemIds)
                && Objects.equals(observedAt, that.observedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(items, deletedItemIds, observedAt);
    }

    @Override
    public String toString() {
        return "SetItemEquippedResult[items=" + items
                + ", deletedItemIds=" + deletedItemIds
                + ", observedAt=" + observedAt + "]";
    }

    public static final class Builder {
        private @Nullable List<ItemDbDto> items;
        private @Nullable List<Long> deletedItemIds;
        private @Nullable Instant observedAt;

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

        public SetItemEquippedResult build() {
            return new SetItemEquippedResult(items, deletedItemIds, observedAt);
        }
    }
}
