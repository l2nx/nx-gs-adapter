package app.l2nx.gs.adapter.api.kafka.sync.settings.app;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

public final class ItemEnchantSettings {

    private final boolean enabled;
    private final @Nullable FeeSettings attemptFee;

    public ItemEnchantSettings(boolean enabled, @Nullable FeeSettings attemptFee) {
        this.enabled = enabled;
        this.attemptFee = attemptFee;
    }

    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Fee of one attempt, taken whatever its outcome. {@code null}: the host adapter predates the fee; read as no fee.
     */
    public @Nullable FeeSettings getAttemptFee() {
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
        if (!(o instanceof ItemEnchantSettings)) return false;
        ItemEnchantSettings that = (ItemEnchantSettings) o;
        return enabled == that.enabled && Objects.equals(attemptFee, that.attemptFee);
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, attemptFee);
    }

    @Override
    public String toString() {
        return "ItemEnchantSettings[enabled=" + enabled + ", attemptFee=" + attemptFee + "]";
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

        public ItemEnchantSettings build() {
            return new ItemEnchantSettings(enabled, attemptFee);
        }
    }
}
