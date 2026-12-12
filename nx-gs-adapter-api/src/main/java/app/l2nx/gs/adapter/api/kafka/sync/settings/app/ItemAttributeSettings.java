package app.l2nx.gs.adapter.api.kafka.sync.settings.app;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

public final class ItemAttributeSettings {

    private final boolean enabled;
    private final FeeSettings attemptFee;

    public ItemAttributeSettings(boolean enabled, FeeSettings attemptFee) {
        this.enabled = enabled;
        this.attemptFee = Objects.requireNonNull(attemptFee, "ItemAttributeSettings.attemptFee is required");
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** Fee of one attempt, taken whatever its outcome; always present, since the group and its fee ship together. */
    public FeeSettings getAttemptFee() {
        return attemptFee;
    }

    public Builder toBuilder() {
        return new Builder().enabled(enabled).attemptFee(attemptFee);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ItemAttributeSettings)) return false;
        ItemAttributeSettings that = (ItemAttributeSettings) o;
        return enabled == that.enabled && Objects.equals(attemptFee, that.attemptFee);
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, attemptFee);
    }

    @Override
    public String toString() {
        return "ItemAttributeSettings[enabled=" + enabled + ", attemptFee=" + attemptFee + "]";
    }

    public static final class Builder {
        private boolean enabled;
        private @Nullable FeeSettings attemptFee;

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder attemptFee(@Nullable FeeSettings attemptFee) {
            this.attemptFee = attemptFee;
            return this;
        }

        public ItemAttributeSettings build() {
            return new ItemAttributeSettings(enabled, attemptFee);
        }
    }
}
