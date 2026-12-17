package app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.model;

/**
 * One item a roll spends besides the life stone (gemstones on High Five, the variation fee item on Essence). Not a
 * fee: fees travel as {@code Fee} under {@code appFee} / {@code gameFee}.
 */
public final class AugmentationMaterial {

    private final long itemTemplateId;
    private final long itemTemplateCount;

    public AugmentationMaterial(long itemTemplateId, long itemTemplateCount) {
        if (itemTemplateId <= 0) {
            throw new IllegalArgumentException("itemTemplateId must be positive (got " + itemTemplateId + ")");
        }
        if (itemTemplateCount <= 0) {
            throw new IllegalArgumentException("itemTemplateCount must be positive (got " + itemTemplateCount + ")");
        }
        this.itemTemplateId = itemTemplateId;
        this.itemTemplateCount = itemTemplateCount;
    }

    public long getItemTemplateId() {
        return itemTemplateId;
    }

    public long getItemTemplateCount() {
        return itemTemplateCount;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AugmentationMaterial)) return false;
        AugmentationMaterial that = (AugmentationMaterial) o;
        return itemTemplateId == that.itemTemplateId && itemTemplateCount == that.itemTemplateCount;
    }

    @Override
    public int hashCode() {
        return 31 * Long.hashCode(itemTemplateId) + Long.hashCode(itemTemplateCount);
    }

    @Override
    public String toString() {
        return "AugmentationMaterial[itemTemplateId=" + itemTemplateId + ", itemTemplateCount=" + itemTemplateCount
                + "]";
    }
}
