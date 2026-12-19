package app.l2nx.gs.adapter.api.kafka.events.mail.model;

import app.l2nx.gs.adapter.api.domain.item.ItemSnapshot;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * {@code item.itemId} to {@code newItemId} is the object-id transition: none for SENT and RETURNED (both equal the
 * attachment row id); a stack merge collapses {@code newItemId} onto the existing stack id.
 */
public final class MailItemMovement {

    private final ItemSnapshot item;
    private final @Nullable Long newItemId;
    private final long count;

    public MailItemMovement(ItemSnapshot item, @Nullable Long newItemId, long count) {
        if (newItemId != null && newItemId <= 0) {
            throw new IllegalArgumentException("newItemId must be positive when present (got " + newItemId + ")");
        }
        this.item = Objects.requireNonNull(item, "item");
        this.newItemId = newItemId;
        this.count = count;
    }

    /** Its {@code itemId} is {@code null} when the host does not see the instance. */
    public ItemSnapshot getItem() {
        return item;
    }

    /** {@code null} = the host did not learn the new id. */
    public @Nullable Long getNewItemId() {
        return newItemId;
    }

    public long getCount() {
        return count;
    }

    public Builder toBuilder() {
        return new Builder().item(item).newItemId(newItemId).count(count);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MailItemMovement)) return false;
        MailItemMovement that = (MailItemMovement) o;
        return count == that.count && Objects.equals(item, that.item) && Objects.equals(newItemId, that.newItemId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(item, newItemId, count);
    }

    @Override
    public String toString() {
        return "MailItemMovement[item=" + item + ", newItemId=" + newItemId + ", count=" + count + "]";
    }

    public static final class Builder {
        private @Nullable ItemSnapshot item;
        private @Nullable Long newItemId;
        private long count;

        public Builder item(@Nullable ItemSnapshot item) {
            this.item = item;
            return this;
        }

        public Builder newItemId(@Nullable Long newItemId) {
            this.newItemId = newItemId;
            return this;
        }

        public Builder count(long count) {
            this.count = count;
            return this;
        }

        public MailItemMovement build() {
            return new MailItemMovement(item, newItemId, count);
        }
    }
}
