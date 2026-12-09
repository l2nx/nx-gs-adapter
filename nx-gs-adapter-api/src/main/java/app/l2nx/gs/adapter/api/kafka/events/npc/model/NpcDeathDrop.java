package app.l2nx.gs.adapter.api.kafka.events.npc.model;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * One rolled reward, a template reference (no item instance exists yet). {@code itemTemplateCount} is {@code long}
 * because adena stacks overflow {@code int}; {@code enchantLevel} {@code null}: no enchant level.
 */
public final class NpcDeathDrop {

    private final long itemTemplateId;
    private final long itemTemplateCount;
    private final @Nullable Integer enchantLevel;

    public NpcDeathDrop(long itemTemplateId, long itemTemplateCount, @Nullable Integer enchantLevel) {
        if (itemTemplateId <= 0L) {
            throw new IllegalArgumentException("NpcDeathDrop.itemTemplateId must be positive, got " + itemTemplateId);
        }
        if (itemTemplateCount < 1L) {
            throw new IllegalArgumentException(
                    "NpcDeathDrop.itemTemplateCount must be at least 1, got " + itemTemplateCount);
        }
        this.itemTemplateId = itemTemplateId;
        this.itemTemplateCount = itemTemplateCount;
        this.enchantLevel = enchantLevel;
    }

    public long getItemTemplateId() {
        return itemTemplateId;
    }

    public long getItemTemplateCount() {
        return itemTemplateCount;
    }

    public @Nullable Integer getEnchantLevel() {
        return enchantLevel;
    }

    public Builder toBuilder() {
        return new Builder()
                .itemTemplateId(itemTemplateId)
                .itemTemplateCount(itemTemplateCount)
                .enchantLevel(enchantLevel);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof NpcDeathDrop)) return false;
        NpcDeathDrop that = (NpcDeathDrop) o;
        return itemTemplateId == that.itemTemplateId
                && itemTemplateCount == that.itemTemplateCount
                && Objects.equals(enchantLevel, that.enchantLevel);
    }

    @Override
    public int hashCode() {
        return Objects.hash(itemTemplateId, itemTemplateCount, enchantLevel);
    }

    @Override
    public String toString() {
        return "NpcDeathDrop[itemTemplateId=" + itemTemplateId + ", itemTemplateCount=" + itemTemplateCount
                + ", enchantLevel=" + enchantLevel + "]";
    }

    public static final class Builder {
        private long itemTemplateId;
        private long itemTemplateCount;
        private @Nullable Integer enchantLevel;

        public Builder itemTemplateId(long itemTemplateId) {
            this.itemTemplateId = itemTemplateId;
            return this;
        }

        public Builder itemTemplateCount(long itemTemplateCount) {
            this.itemTemplateCount = itemTemplateCount;
            return this;
        }

        public Builder enchantLevel(@Nullable Integer enchantLevel) {
            this.enchantLevel = enchantLevel;
            return this;
        }

        public NpcDeathDrop build() {
            return new NpcDeathDrop(itemTemplateId, itemTemplateCount, enchantLevel);
        }
    }
}
