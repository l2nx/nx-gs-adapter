package app.l2nx.gs.adapter.api.kafka.sync.settings.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

public final class PercentFeeSettings {

    private final boolean enabled;
    private final @Nullable Integer percent;
    private final List<Long> itemTemplateIds;

    public PercentFeeSettings(boolean enabled, @Nullable Integer percent, List<Long> itemTemplateIds) {
        Objects.requireNonNull(itemTemplateIds, "PercentFeeSettings.itemTemplateIds is required");
        if (percent != null && (percent < 1 || percent > 100)) {
            throw new IllegalArgumentException("PercentFeeSettings.percent must be in 1..100: " + percent);
        }
        if (enabled && (percent == null || itemTemplateIds.isEmpty())) {
            throw new IllegalArgumentException("PercentFeeSettings requires percent and itemTemplateIds while enabled");
        }
        this.enabled = enabled;
        this.percent = percent;
        this.itemTemplateIds = Collections.unmodifiableList(new ArrayList<Long>(itemTemplateIds));
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** Whole percent, 1 to 100; {@code null}: unset, never while {@link #isEnabled()}. */
    public @Nullable Integer getPercent() {
        return percent;
    }

    /**
     * Only the part of the price in these items pays the fee, each in itself; empty: unset, never while
     * {@link #isEnabled()}.
     */
    public List<Long> getItemTemplateIds() {
        return itemTemplateIds;
    }

    public Builder toBuilder() {
        return new Builder().enabled(enabled).percent(percent).itemTemplateIds(itemTemplateIds);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PercentFeeSettings)) return false;
        PercentFeeSettings that = (PercentFeeSettings) o;
        return enabled == that.enabled
                && Objects.equals(percent, that.percent)
                && Objects.equals(itemTemplateIds, that.itemTemplateIds);
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, percent, itemTemplateIds);
    }

    @Override
    public String toString() {
        return "PercentFeeSettings[enabled=" + enabled + ", percent=" + percent + ", itemTemplateIds=" + itemTemplateIds
                + "]";
    }

    public static final class Builder {
        private boolean enabled;
        private @Nullable Integer percent;
        private @Nullable List<Long> itemTemplateIds;

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder percent(@Nullable Integer percent) {
            this.percent = percent;
            return this;
        }

        public Builder itemTemplateIds(@Nullable List<Long> itemTemplateIds) {
            this.itemTemplateIds = itemTemplateIds;
            return this;
        }

        public PercentFeeSettings build() {
            return new PercentFeeSettings(enabled, percent, itemTemplateIds);
        }
    }
}
