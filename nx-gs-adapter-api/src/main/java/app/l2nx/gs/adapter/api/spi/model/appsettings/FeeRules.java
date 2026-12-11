package app.l2nx.gs.adapter.api.spi.model.appsettings;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * An item the host takes from the paying character for one command from the app. The adapter does not know item
 * templates: the host refuses the command as disabled when it does not know the item or it is not stackable.
 */
public final class FeeRules {

    private final boolean enabled;
    private final @Nullable Long itemTemplateId;
    private final @Nullable Long itemTemplateCount;

    private FeeRules(Builder b, String path) {
        requirePositive(path + ".itemTemplateId", b.itemTemplateId);
        requirePositive(path + ".itemTemplateCount", b.itemTemplateCount);
        if (!valuesSuffice(b.enabled, b.itemTemplateId, b.itemTemplateCount)) {
            throw new IllegalArgumentException(
                    "AppRules." + path + " requires itemTemplateId and itemTemplateCount while enabled");
        }
        this.enabled = b.enabled;
        this.itemTemplateId = b.itemTemplateId;
        this.itemTemplateCount = b.itemTemplateCount;
    }

    private static void requirePositive(String path, @Nullable Long value) {
        if (value != null && value <= 0) {
            throw new IllegalArgumentException("AppRules." + path + " must be positive: " + value);
        }
    }

    /** An enabled fee needs both values; a disabled one may keep them. */
    public static boolean valuesSuffice(
            boolean enabled, @Nullable Long itemTemplateId, @Nullable Long itemTemplateCount) {
        return !enabled || (itemTemplateId != null && itemTemplateCount != null);
    }

    /** {@code false}: the command is free, whatever the values below. */
    public boolean enabled() {
        return enabled;
    }

    /** Never {@code null} while {@link #enabled()}. */
    public @Nullable Long itemTemplateId() {
        return itemTemplateId;
    }

    /** Never {@code null} while {@link #enabled()}. */
    public @Nullable Long itemTemplateCount() {
        return itemTemplateCount;
    }

    Builder toBuilder() {
        return new Builder().enabled(enabled).itemTemplateId(itemTemplateId).itemTemplateCount(itemTemplateCount);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FeeRules)) return false;
        FeeRules that = (FeeRules) o;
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
        return "FeeRules[enabled=" + enabled
                + ", itemTemplateId=" + itemTemplateId
                + ", itemTemplateCount=" + itemTemplateCount + "]";
    }

    public static final class Builder {
        private boolean enabled;
        private @Nullable Long itemTemplateId;
        private @Nullable Long itemTemplateCount;

        Builder() {}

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

        /** @param path the getter path under {@link AppRules}, such as {@code mail.sendFee} */
        FeeRules build(String path) {
            return new FeeRules(this, path);
        }
    }
}
