package app.l2nx.gs.adapter.api.kafka.sync.settings.app;

import java.util.Objects;

/** Trade from the app: the private store (sell, package sell and buy). */
public final class TradeSessionSettings {

    private final boolean enabled;
    private final int startCooldownMinutes;

    public TradeSessionSettings(boolean enabled, int startCooldownMinutes) {
        if (startCooldownMinutes < 0) {
            throw new IllegalArgumentException("TradeSessionSettings.startCooldownMinutes must not be negative");
        }
        this.enabled = enabled;
        this.startCooldownMinutes = startCooldownMinutes;
    }

    /** {@code false} refuses new starts; sessions already running finish. */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Minimum time between the real starts of two app private-store sessions of one character; {@code 0}: no rule.
     * Stopping a store is never limited.
     */
    public int getStartCooldownMinutes() {
        return startCooldownMinutes;
    }

    public Builder toBuilder() {
        return new Builder().enabled(enabled).startCooldownMinutes(startCooldownMinutes);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TradeSessionSettings)) return false;
        TradeSessionSettings that = (TradeSessionSettings) o;
        return enabled == that.enabled && startCooldownMinutes == that.startCooldownMinutes;
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, startCooldownMinutes);
    }

    @Override
    public String toString() {
        return "TradeSessionSettings[enabled=" + enabled + ", startCooldownMinutes=" + startCooldownMinutes + "]";
    }

    public static final class Builder {
        private boolean enabled;
        private int startCooldownMinutes;

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder startCooldownMinutes(int startCooldownMinutes) {
            this.startCooldownMinutes = startCooldownMinutes;
            return this;
        }

        public TradeSessionSettings build() {
            return new TradeSessionSettings(enabled, startCooldownMinutes);
        }
    }
}
