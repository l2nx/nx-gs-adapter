package app.l2nx.gs.adapter.api.kafka.sync.settings.app;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * An item the host takes from the paying character for one command from the app. Carried as the file sets it: a fee
 * item the host cannot charge (unknown to it, not stackable) still travels, and the command is refused as disabled.
 */
public final class FeeSettings {

    private final boolean enabled;
    private final @Nullable Long itemTemplateId;
    private final @Nullable Long itemTemplateCount;

    public FeeSettings(boolean enabled, @Nullable Long itemTemplateId, @Nullable Long itemTemplateCount) {
        requirePositive("itemTemplateId", itemTemplateId);
        requirePositive("itemTemplateCount", itemTemplateCount);
        if (enabled && (itemTemplateId == null || itemTemplateCount == null)) {
            throw new IllegalArgumentException(
                    "FeeSettings requires itemTemplateId and itemTemplateCount while enabled");
        }
        this.enabled = enabled;
        this.itemTemplateId = itemTemplateId;
        this.itemTemplateCount = itemTemplateCount;
    }

    private static void requirePositive(String property, @Nullable Long value) {
        if (value != null && value <= 0) {
            throw new IllegalArgumentException("FeeSettings." + property + " must be positive: " + value);
        }
    }

    /** {@code false}: the command is free, whatever the values below. */
    public boolean isEnabled() {
        return enabled;
    }

    /** {@code null}: unset; never while {@link #isEnabled()}. */
    public @Nullable Long getItemTemplateId() {
        return itemTemplateId;
    }

    /** {@code null}: unset; never while {@link #isEnabled()}. */
    public @Nullable Long getItemTemplateCount() {
        return itemTemplateCount;
    }

    public Builder toBuilder() {
        return new Builder().enabled(enabled).itemTemplateId(itemTemplateId).itemTemplateCount(itemTemplateCount);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FeeSettings)) return false;
        FeeSettings that = (FeeSettings) o;
        return enabled == that.enabled
                && Objects.equals(itemTemplateId, that.itemTemplateId)
                && Objects.equals(itemTemplateCount, that.itemTemplateCount);
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, itemTemplateId, itemTemplateCount);
    }

    @Override
    public String toString() {
        return "FeeSettings[enabled=" + enabled
                + ", itemTemplateId=" + itemTemplateId
                + ", itemTemplateCount=" + itemTemplateCount + "]";
    }

    public static final class Builder {
        private boolean enabled;
        private @Nullable Long itemTemplateId;
        private @Nullable Long itemTemplateCount;

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder itemTemplateId(@Nullable Long itemTemplateId) {
            this.itemTemplateId = itemTemplateId;
            return this;
        }

        public Builder itemTemplateCount(@Nullable Long itemTemplateCount) {
            this.itemTemplateCount = itemTemplateCount;
            return this;
        }

        public FeeSettings build() {
            return new FeeSettings(enabled, itemTemplateId, itemTemplateCount);
        }
    }
}
