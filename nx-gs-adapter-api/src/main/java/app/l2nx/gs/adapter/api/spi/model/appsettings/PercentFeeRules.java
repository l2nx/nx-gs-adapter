package app.l2nx.gs.adapter.api.spi.model.appsettings;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * For each of {@link #itemTemplateIds()} in the price, the host takes {@code ceil(price in that template * percent /
 * 100)} of it; a price with none of them pays no fee.
 */
public final class PercentFeeRules {

    public static final AppRules.Range PERCENT = AppRules.Range.between(1, 100);

    private final boolean enabled;
    private final @Nullable Integer percent;
    private final List<Long> itemTemplateIds;

    private PercentFeeRules(Builder b, String path) {
        if (b.percent != null) {
            PERCENT.check(path + ".percent", b.percent);
        }
        this.enabled = b.enabled;
        this.percent = b.percent;
        this.itemTemplateIds = AppRules.templateIds(path + ".itemTemplateIds", b.itemTemplateIds);
        if (!valuesSuffice(enabled, percent, itemTemplateIds)) {
            throw new IllegalArgumentException(
                    "AppRules." + path + " requires percent and itemTemplateIds while enabled");
        }
    }

    /** An enabled fee needs both values; a disabled one may keep them. */
    public static boolean valuesSuffice(boolean enabled, @Nullable Integer percent, List<Long> itemTemplateIds) {
        return !enabled || (percent != null && !itemTemplateIds.isEmpty());
    }

    public boolean enabled() {
        return enabled;
    }

    /** Never {@code null} while {@link #enabled()}. */
    public @Nullable Integer percent() {
        return percent;
    }

    /** Never empty while {@link #enabled()}. */
    public List<Long> itemTemplateIds() {
        return itemTemplateIds;
    }

    Builder toBuilder() {
        return new Builder().enabled(enabled).percent(percent).itemTemplateIds(itemTemplateIds);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PercentFeeRules)) return false;
        PercentFeeRules that = (PercentFeeRules) o;
        return enabled == that.enabled
                && Objects.equals(percent, that.percent)
                && itemTemplateIds.equals(that.itemTemplateIds);
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, percent, itemTemplateIds);
    }

    @Override
    public String toString() {
        return "PercentFeeRules[enabled=" + enabled + ", percent=" + percent + ", itemTemplateIds=" + itemTemplateIds
                + "]";
    }

    public static final class Builder {
        private boolean enabled;
        private @Nullable Integer percent;
        private List<Long> itemTemplateIds = Collections.<Long>emptyList();

        Builder() {}

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder percent(@Nullable Integer percent) {
            this.percent = percent;
            return this;
        }

        public Builder itemTemplateIds(List<Long> itemTemplateIds) {
            this.itemTemplateIds = itemTemplateIds;
            return this;
        }

        PercentFeeRules build(String path) {
            return new PercentFeeRules(this, path);
        }
    }
}
