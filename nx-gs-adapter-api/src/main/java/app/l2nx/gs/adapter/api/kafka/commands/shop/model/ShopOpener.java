package app.l2nx.gs.adapter.api.kafka.commands.shop.model;

import app.l2nx.gs.adapter.api.domain.shop.ShopOpenerType;
import app.l2nx.gs.adapter.api.kafka.commands.shop.ShopArguments;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Where the path of a shop command starts: only {@link ShopOpenerType#NPC} and {@link ShopOpenerType#COMMUNITY_BOARD};
 * {@code npcTemplateId} is set exactly for the first.
 */
public final class ShopOpener {

    private final ShopOpenerType type;
    private final @Nullable Integer npcTemplateId;

    public ShopOpener(ShopOpenerType type, @Nullable Integer npcTemplateId) {
        ShopArguments.requireOpener(type, npcTemplateId);
        this.type = type;
        this.npcTemplateId = npcTemplateId;
    }

    public ShopOpenerType getType() {
        return type;
    }

    public @Nullable Integer getNpcTemplateId() {
        return npcTemplateId;
    }

    public Builder toBuilder() {
        return new Builder().type(type).npcTemplateId(npcTemplateId);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ShopOpener)) return false;
        ShopOpener that = (ShopOpener) o;
        return type == that.type && Objects.equals(npcTemplateId, that.npcTemplateId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, npcTemplateId);
    }

    @Override
    public String toString() {
        return "ShopOpener[type=" + type + ", npcTemplateId=" + npcTemplateId + "]";
    }

    public static final class Builder {
        private @Nullable ShopOpenerType type;
        private @Nullable Integer npcTemplateId;

        public Builder type(@Nullable ShopOpenerType type) {
            this.type = type;
            return this;
        }

        public Builder npcTemplateId(@Nullable Integer npcTemplateId) {
            this.npcTemplateId = npcTemplateId;
            return this;
        }

        public ShopOpener build() {
            return new ShopOpener(type, npcTemplateId);
        }
    }
}
