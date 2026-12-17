package app.l2nx.gs.adapter.api.kafka.sync.settings.app;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

public final class ItemAugmentationSettings {

    private final boolean enabled;
    private final FeeSettings rollFee;

    public ItemAugmentationSettings(boolean enabled, FeeSettings rollFee) {
        this.enabled = enabled;
        this.rollFee = Objects.requireNonNull(rollFee, "ItemAugmentationSettings.rollFee is required");
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** Fee of one roll, taken whatever it draws; the apply is free. */
    public FeeSettings getRollFee() {
        return rollFee;
    }

    public Builder toBuilder() {
        return new Builder().enabled(enabled).rollFee(rollFee);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ItemAugmentationSettings)) return false;
        ItemAugmentationSettings that = (ItemAugmentationSettings) o;
        return enabled == that.enabled && Objects.equals(rollFee, that.rollFee);
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, rollFee);
    }

    @Override
    public String toString() {
        return "ItemAugmentationSettings[enabled=" + enabled + ", rollFee=" + rollFee + "]";
    }

    public static final class Builder {
        private boolean enabled;
        private @Nullable FeeSettings rollFee;

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder rollFee(@Nullable FeeSettings rollFee) {
            this.rollFee = rollFee;
            return this;
        }

        public ItemAugmentationSettings build() {
            return new ItemAugmentationSettings(enabled, rollFee);
        }
    }
}
