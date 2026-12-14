package app.l2nx.gs.adapter.api.kafka.sync.gd.shop;

import app.l2nx.gs.adapter.api.domain.shop.ShopOpenerType;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * A way a player opens the shop in the game. {@code npcTemplateId} is set exactly for {@code NPC},
 * {@code itemTemplateId} exactly for {@code ITEM}.
 */
public final class ShopOpener {

    private final ShopOpenerType type;
    private final @Nullable Integer npcTemplateId;
    private final @Nullable Integer itemTemplateId;

    public ShopOpener(ShopOpenerType type, @Nullable Integer npcTemplateId, @Nullable Integer itemTemplateId) {
        if (type == null) {
            throw new IllegalArgumentException("type is required");
        }
        if ((type == ShopOpenerType.NPC) != (npcTemplateId != null)) {
            throw new IllegalArgumentException(
                    "npcTemplateId is set exactly for NPC (type=" + type + ", npcTemplateId=" + npcTemplateId + ")");
        }
        if ((type == ShopOpenerType.ITEM) != (itemTemplateId != null)) {
            throw new IllegalArgumentException("itemTemplateId is set exactly for ITEM (type=" + type
                    + ", itemTemplateId=" + itemTemplateId + ")");
        }
        if (npcTemplateId != null && npcTemplateId <= 0) {
            throw new IllegalArgumentException("npcTemplateId must be positive (got " + npcTemplateId + ")");
        }
        if (itemTemplateId != null && itemTemplateId <= 0) {
            throw new IllegalArgumentException("itemTemplateId must be positive (got " + itemTemplateId + ")");
        }
        this.type = type;
        this.npcTemplateId = npcTemplateId;
        this.itemTemplateId = itemTemplateId;
    }

    public ShopOpenerType getType() {
        return type;
    }

    public @Nullable Integer getNpcTemplateId() {
        return npcTemplateId;
    }

    public @Nullable Integer getItemTemplateId() {
        return itemTemplateId;
    }

    public Builder toBuilder() {
        return new Builder().type(type).npcTemplateId(npcTemplateId).itemTemplateId(itemTemplateId);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ShopOpener)) return false;
        ShopOpener that = (ShopOpener) o;
        return type == that.type
                && Objects.equals(npcTemplateId, that.npcTemplateId)
                && Objects.equals(itemTemplateId, that.itemTemplateId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, npcTemplateId, itemTemplateId);
    }

    @Override
    public String toString() {
        return "ShopOpener[type=" + type + ", npcTemplateId=" + npcTemplateId + ", itemTemplateId=" + itemTemplateId
                + "]";
    }

    public static final class Builder {
        private @Nullable ShopOpenerType type;
        private @Nullable Integer npcTemplateId;
        private @Nullable Integer itemTemplateId;

        public Builder type(@Nullable ShopOpenerType type) {
            this.type = type;
            return this;
        }

        public Builder npcTemplateId(@Nullable Integer npcTemplateId) {
            this.npcTemplateId = npcTemplateId;
            return this;
        }

        public Builder itemTemplateId(@Nullable Integer itemTemplateId) {
            this.itemTemplateId = itemTemplateId;
            return this;
        }

        public ShopOpener build() {
            return new ShopOpener(type, npcTemplateId, itemTemplateId);
        }
    }
}
