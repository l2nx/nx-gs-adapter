package app.l2nx.gs.adapter.api.kafka.commands.item.enchant.model;

import java.util.Objects;

/** Items an enchant attempt gave the character: crystals of a destroyed item, a failure reward. */
public final class ReceivedItem {

    private final long itemTemplateId;
    private final long count;

    public ReceivedItem(long itemTemplateId, long count) {
        if (itemTemplateId <= 0) {
            throw new IllegalArgumentException("itemTemplateId must be positive (got " + itemTemplateId + ")");
        }
        if (count <= 0) {
            throw new IllegalArgumentException("count must be positive (got " + count + ")");
        }
        this.itemTemplateId = itemTemplateId;
        this.count = count;
    }

    public long getItemTemplateId() {
        return itemTemplateId;
    }

    public long getCount() {
        return count;
    }

    public Builder toBuilder() {
        return new Builder().itemTemplateId(itemTemplateId).count(count);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ReceivedItem)) return false;
        ReceivedItem that = (ReceivedItem) o;
        return itemTemplateId == that.itemTemplateId && count == that.count;
    }

    @Override
    public int hashCode() {
        return Objects.hash(itemTemplateId, count);
    }

    @Override
    public String toString() {
        return "ReceivedItem[itemTemplateId=" + itemTemplateId + ", count=" + count + "]";
    }

    public static final class Builder {
        private long itemTemplateId;
        private long count;

        public Builder itemTemplateId(long itemTemplateId) {
            this.itemTemplateId = itemTemplateId;
            return this;
        }

        public Builder count(long count) {
            this.count = count;
            return this;
        }

        public ReceivedItem build() {
            return new ReceivedItem(itemTemplateId, count);
        }
    }
}
