package app.l2nx.gs.adapter.api.kafka.commands.shop.model;

import app.l2nx.gs.adapter.api.domain.item.ItemSnapshot;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

public final class ReceivedLine {

    private final ItemSnapshot item;
    private final long count;

    public ReceivedLine(ItemSnapshot item, long count) {
        if (item == null) {
            throw new IllegalArgumentException("item is required");
        }
        if (count <= 0L) {
            throw new IllegalArgumentException("count must be positive (got " + count + ")");
        }
        this.item = item;
        this.count = count;
    }

    public ItemSnapshot getItem() {
        return item;
    }

    public long getCount() {
        return count;
    }

    public Builder toBuilder() {
        return new Builder().item(item).count(count);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ReceivedLine)) return false;
        ReceivedLine that = (ReceivedLine) o;
        return count == that.count && Objects.equals(item, that.item);
    }

    @Override
    public int hashCode() {
        return Objects.hash(item, count);
    }

    @Override
    public String toString() {
        return "ReceivedLine[item=" + item + ", count=" + count + "]";
    }

    public static final class Builder {
        private @Nullable ItemSnapshot item;
        private long count;

        public Builder item(@Nullable ItemSnapshot item) {
            this.item = item;
            return this;
        }

        public Builder count(long count) {
            this.count = count;
            return this;
        }

        public ReceivedLine build() {
            return new ReceivedLine(item, count);
        }
    }
}
