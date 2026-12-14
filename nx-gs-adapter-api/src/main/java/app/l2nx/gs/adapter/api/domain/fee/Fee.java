package app.l2nx.gs.adapter.api.domain.fee;

/**
 * An item and its count, never a bare adena number: the fee item is a setting. A zero fee is a {@code null} field,
 * never count {@code 0}. Gson bypasses the constructor, so a consumer re-checks a received fee.
 */
public final class Fee {

    private final int itemTemplateId;
    private final long itemTemplateCount;

    public Fee(int itemTemplateId, long itemTemplateCount) {
        if (itemTemplateId <= 0) {
            throw new IllegalArgumentException("itemTemplateId must be positive (got " + itemTemplateId + ")");
        }
        if (itemTemplateCount <= 0) {
            throw new IllegalArgumentException("itemTemplateCount must be positive (got " + itemTemplateCount + ")");
        }
        this.itemTemplateId = itemTemplateId;
        this.itemTemplateCount = itemTemplateCount;
    }

    public static Fee of(int itemTemplateId, long itemTemplateCount) {
        return new Fee(itemTemplateId, itemTemplateCount);
    }

    public int getItemTemplateId() {
        return itemTemplateId;
    }

    public long getItemTemplateCount() {
        return itemTemplateCount;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Fee)) return false;
        Fee that = (Fee) o;
        return itemTemplateId == that.itemTemplateId && itemTemplateCount == that.itemTemplateCount;
    }

    @Override
    public int hashCode() {
        return 31 * itemTemplateId + Long.hashCode(itemTemplateCount);
    }

    @Override
    public String toString() {
        return "Fee[itemTemplateId=" + itemTemplateId + ", itemTemplateCount=" + itemTemplateCount + "]";
    }
}
