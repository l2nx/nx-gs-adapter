package app.l2nx.gs.adapter.api.kafka.sync.gd.attribute;

import app.l2nx.gs.adapter.api.domain.Attribute;
import app.l2nx.gs.adapter.api.domain.item.AttributeStoneType;
import app.l2nx.gs.adapter.api.domain.item.EtcItemType;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * A record exists exactly for the items the engine accepts as attribute stones. Caps, chances and fitting items depend
 * on the item and server, so {@code gamesettings.attribute.limits} and {@code CheckEnchantItemAttributeCommand} carry them.
 */
public final class AttributeStone {

    private final int itemTemplateId;
    private final Attribute attribute;
    private final AttributeStoneType type;

    public AttributeStone(int itemTemplateId, Attribute attribute, AttributeStoneType type) {
        if (itemTemplateId <= 0) {
            throw new IllegalArgumentException("itemTemplateId must be positive, got " + itemTemplateId);
        }
        if (attribute == null) {
            throw new IllegalArgumentException("attribute is required");
        }
        if (type == null) {
            throw new IllegalArgumentException("type is required");
        }
        this.itemTemplateId = itemTemplateId;
        this.attribute = attribute;
        this.type = type;
    }

    public int getItemTemplateId() {
        return itemTemplateId;
    }

    /** The attribute the stone adds to a weapon; an armor receives its opposite (engine rule). */
    public Attribute getAttribute() {
        return attribute;
    }

    /** The cap tier of {@code gamesettings.attribute.limits}, mapped as the host maps it there. */
    public AttributeStoneType getType() {
        return type;
    }

    /**
     * The host's item-template provider sends exactly this value for the stone's template. Derived, not a wire field.
     */
    public EtcItemType etcItemType() {
        return EtcItemType.ATTRIBUTE_STONE;
    }

    public Builder toBuilder() {
        return new Builder().itemTemplateId(itemTemplateId).attribute(attribute).type(type);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AttributeStone)) return false;
        AttributeStone that = (AttributeStone) o;
        return itemTemplateId == that.itemTemplateId && attribute == that.attribute && type == that.type;
    }

    @Override
    public int hashCode() {
        return Objects.hash(itemTemplateId, attribute, type);
    }

    @Override
    public String toString() {
        return "AttributeStone[itemTemplateId=" + itemTemplateId + ", attribute=" + attribute + ", type=" + type + "]";
    }

    public static final class Builder {
        private int itemTemplateId;
        private @Nullable Attribute attribute;
        private @Nullable AttributeStoneType type;

        public Builder itemTemplateId(int itemTemplateId) {
            this.itemTemplateId = itemTemplateId;
            return this;
        }

        public Builder attribute(@Nullable Attribute attribute) {
            this.attribute = attribute;
            return this;
        }

        public Builder type(@Nullable AttributeStoneType type) {
            this.type = type;
            return this;
        }

        public AttributeStone build() {
            return new AttributeStone(itemTemplateId, attribute, type);
        }
    }
}
