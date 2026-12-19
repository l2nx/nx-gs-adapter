package app.l2nx.gs.adapter.api.kafka.commands.mail.model;

import app.l2nx.gs.adapter.api.kafka.commands.mail.SendPlayerMailCommand;
import java.util.Objects;

/**
 * One attachment line of a character-sent mail. Adena is never listed here, only via
 * {@link SendPlayerMailCommand#getAdena()}. Gson bypasses the constructor, so the handler must emit
 * {@code VALIDATION_FAILED} on missing or non-positive values.
 */
public final class PlayerMailItem {

    private final long itemId;
    private final long itemTemplateId;
    private final long count;

    public PlayerMailItem(long itemId, long itemTemplateId, long count) {
        if (itemId <= 0) {
            throw new IllegalArgumentException("itemId must be positive (got " + itemId + ")");
        }
        if (itemTemplateId <= 0) {
            throw new IllegalArgumentException("itemTemplateId must be positive (got " + itemTemplateId + ")");
        }
        if (count <= 0) {
            throw new IllegalArgumentException("count must be positive (got " + count + ")");
        }
        this.itemId = itemId;
        this.itemTemplateId = itemTemplateId;
        this.count = count;
    }

    /** The instance in the sender's inventory, not the template. */
    public long getItemId() {
        return itemId;
    }

    /** As the player saw it: the host refuses an instance that is now another template. */
    public long getItemTemplateId() {
        return itemTemplateId;
    }

    public long getCount() {
        return count;
    }

    public Builder toBuilder() {
        return new Builder().itemId(itemId).itemTemplateId(itemTemplateId).count(count);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PlayerMailItem)) return false;
        PlayerMailItem that = (PlayerMailItem) o;
        return itemId == that.itemId && itemTemplateId == that.itemTemplateId && count == that.count;
    }

    @Override
    public int hashCode() {
        return Objects.hash(itemId, itemTemplateId, count);
    }

    @Override
    public String toString() {
        return "PlayerMailItem[itemId=" + itemId + ", itemTemplateId=" + itemTemplateId + ", count=" + count + "]";
    }

    public static final class Builder {
        private long itemId;
        private long itemTemplateId;
        private long count;

        public Builder itemId(long itemId) {
            this.itemId = itemId;
            return this;
        }

        public Builder itemTemplateId(long itemTemplateId) {
            this.itemTemplateId = itemTemplateId;
            return this;
        }

        public Builder count(long count) {
            this.count = count;
            return this;
        }

        public PlayerMailItem build() {
            return new PlayerMailItem(itemId, itemTemplateId, count);
        }
    }
}
