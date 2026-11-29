package app.l2nx.gs.adapter.api.kafka.sync.settings.app;

import java.util.Objects;

/** Offline fishing from the app; the host's own daily ceiling travels in the characters' usage rows, not here. */
public final class FishingSessionSettings {

    private final boolean enabled;
    private final int startCooldownMinutes;
    private final long minDurationMs;
    private final long maxDurationMs;

    public FishingSessionSettings(boolean enabled, int startCooldownMinutes, long minDurationMs, long maxDurationMs) {
        if (startCooldownMinutes < 0) {
            throw new IllegalArgumentException("FishingSessionSettings.startCooldownMinutes must not be negative");
        }
        if (minDurationMs < 0 || maxDurationMs < minDurationMs) {
            throw new IllegalArgumentException(
                    "FishingSessionSettings durations must satisfy 0 <= minDurationMs <= maxDurationMs");
        }
        this.enabled = enabled;
        this.startCooldownMinutes = startCooldownMinutes;
        this.minDurationMs = minDurationMs;
        this.maxDurationMs = maxDurationMs;
    }

    /** {@code false} refuses new starts; sessions already running finish. */
    public boolean isEnabled() {
        return enabled;
    }

    /** Minimum time between the real starts of two app fishing sessions of one master account. */
    public int getStartCooldownMinutes() {
        return startCooldownMinutes;
    }

    public long getMinDurationMs() {
        return minDurationMs;
    }

    public long getMaxDurationMs() {
        return maxDurationMs;
    }

    public Builder toBuilder() {
        return new Builder()
                .enabled(enabled)
                .startCooldownMinutes(startCooldownMinutes)
                .minDurationMs(minDurationMs)
                .maxDurationMs(maxDurationMs);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FishingSessionSettings)) return false;
        FishingSessionSettings that = (FishingSessionSettings) o;
        return enabled == that.enabled
                && startCooldownMinutes == that.startCooldownMinutes
                && minDurationMs == that.minDurationMs
                && maxDurationMs == that.maxDurationMs;
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, startCooldownMinutes, minDurationMs, maxDurationMs);
    }

    @Override
    public String toString() {
        return "FishingSessionSettings[enabled=" + enabled
                + ", startCooldownMinutes=" + startCooldownMinutes
                + ", minDurationMs=" + minDurationMs
                + ", maxDurationMs=" + maxDurationMs + "]";
    }

    public static final class Builder {
        private boolean enabled;
        private int startCooldownMinutes;
        private long minDurationMs;
        private long maxDurationMs;

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder startCooldownMinutes(int startCooldownMinutes) {
            this.startCooldownMinutes = startCooldownMinutes;
            return this;
        }

        public Builder minDurationMs(long minDurationMs) {
            this.minDurationMs = minDurationMs;
            return this;
        }

        public Builder maxDurationMs(long maxDurationMs) {
            this.maxDurationMs = maxDurationMs;
            return this;
        }

        public FishingSessionSettings build() {
            return new FishingSessionSettings(enabled, startCooldownMinutes, minDurationMs, maxDurationMs);
        }
    }
}
