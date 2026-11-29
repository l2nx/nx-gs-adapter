package app.l2nx.gs.adapter.api.spi.model.appsettings;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

public final class FishingSessionRules {

    public static final AppRules.Range START_COOLDOWN_MINUTES = AppRules.Range.between(0, 1440);
    /** Both the minimum and the maximum duration; the maximum is also at least the minimum. */
    public static final AppRules.Range DURATION_MINUTES = AppRules.Range.atLeast(1);

    public static final AppRules.Range FLOAT_DISTANCE = AppRules.Range.between(90, 250);

    private final boolean enabled;
    private final int startCooldownMinutes;
    private final int minDurationMinutes;
    private final int maxDurationMinutes;
    private final int floatDistance;
    private final SpotOrder spotOrder;
    private final @Nullable String spotPool;

    private FishingSessionRules(Builder b) {
        START_COOLDOWN_MINUTES.check("appSession.fishing.startCooldownMinutes", b.startCooldownMinutes);
        DURATION_MINUTES.check("appSession.fishing.minDurationMinutes", b.minDurationMinutes);
        DURATION_MINUTES.check("appSession.fishing.maxDurationMinutes", b.maxDurationMinutes);
        if (!durationsOrdered(b.minDurationMinutes, b.maxDurationMinutes)) {
            throw new IllegalArgumentException("AppRules.appSession.fishing.maxDurationMinutes " + b.maxDurationMinutes
                    + " is less than minDurationMinutes " + b.minDurationMinutes);
        }
        FLOAT_DISTANCE.check("appSession.fishing.floatDistance", b.floatDistance);
        Objects.requireNonNull(b.spotOrder, "AppRules.appSession.fishing.spotOrder is required");
        if (b.spotPool != null && !AppRules.isSpotPoolName(b.spotPool)) {
            throw new IllegalArgumentException("AppRules.appSession.fishing.spotPool must be 1-32 characters of a-z,"
                    + " 0-9 and _: '" + b.spotPool + "'");
        }
        if (b.enabled && b.spotPool == null) {
            throw new IllegalArgumentException(
                    "AppRules.appSession.fishing.spotPool is required while fishing is enabled");
        }
        this.enabled = b.enabled;
        this.startCooldownMinutes = b.startCooldownMinutes;
        this.minDurationMinutes = b.minDurationMinutes;
        this.maxDurationMinutes = b.maxDurationMinutes;
        this.floatDistance = b.floatDistance;
        this.spotOrder = b.spotOrder;
        this.spotPool = b.spotPool;
    }

    public static boolean durationsOrdered(int minMinutes, int maxMinutes) {
        return maxMinutes >= minMinutes;
    }

    /** {@code false} refuses new starts; sessions already running finish. */
    public boolean enabled() {
        return enabled;
    }

    /**
     * No fishing start for any character of a master account within this many minutes after the real start of that
     * master account's previous app fishing session.
     */
    public int startCooldownMinutes() {
        return startCooldownMinutes;
    }

    public int minDurationMinutes() {
        return minDurationMinutes;
    }

    public int maxDurationMinutes() {
        return maxDurationMinutes;
    }

    /** Distance in game units from the fisher to the float along the spot's heading. */
    public int floatDistance() {
        return floatDistance;
    }

    public SpotOrder spotOrder() {
        return spotOrder;
    }

    /**
     * Name of the spot pool new fishing sessions use; the pool's spots are host data. Never {@code null} while fishing
     * is enabled; a restored session keeps the pool stored with it.
     */
    public @Nullable String spotPool() {
        return spotPool;
    }

    Builder toBuilder() {
        return new Builder()
                .enabled(enabled)
                .startCooldownMinutes(startCooldownMinutes)
                .minDurationMinutes(minDurationMinutes)
                .maxDurationMinutes(maxDurationMinutes)
                .floatDistance(floatDistance)
                .spotOrder(spotOrder)
                .spotPool(spotPool);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FishingSessionRules)) return false;
        FishingSessionRules that = (FishingSessionRules) o;
        return enabled == that.enabled
                && startCooldownMinutes == that.startCooldownMinutes
                && minDurationMinutes == that.minDurationMinutes
                && maxDurationMinutes == that.maxDurationMinutes
                && floatDistance == that.floatDistance
                && spotOrder == that.spotOrder
                && Objects.equals(spotPool, that.spotPool);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                enabled,
                startCooldownMinutes,
                minDurationMinutes,
                maxDurationMinutes,
                floatDistance,
                spotOrder,
                spotPool);
    }

    @Override
    public String toString() {
        return "FishingSessionRules[enabled=" + enabled
                + ", startCooldownMinutes=" + startCooldownMinutes
                + ", minDurationMinutes=" + minDurationMinutes
                + ", maxDurationMinutes=" + maxDurationMinutes
                + ", floatDistance=" + floatDistance
                + ", spotOrder=" + spotOrder
                + ", spotPool=" + spotPool + "]";
    }

    public static final class Builder {
        private boolean enabled;
        private int startCooldownMinutes = 15;
        private int minDurationMinutes = 30;
        private int maxDurationMinutes = 1440;
        private int floatDistance = 170;
        private SpotOrder spotOrder = SpotOrder.RANDOM;
        private @Nullable String spotPool;

        Builder() {}

        /** {@code true} requires {@link #spotPool(String)}. */
        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder startCooldownMinutes(int startCooldownMinutes) {
            this.startCooldownMinutes = startCooldownMinutes;
            return this;
        }

        public Builder minDurationMinutes(int minDurationMinutes) {
            this.minDurationMinutes = minDurationMinutes;
            return this;
        }

        public Builder maxDurationMinutes(int maxDurationMinutes) {
            this.maxDurationMinutes = maxDurationMinutes;
            return this;
        }

        public Builder floatDistance(int floatDistance) {
            this.floatDistance = floatDistance;
            return this;
        }

        public Builder spotOrder(SpotOrder spotOrder) {
            this.spotOrder = spotOrder;
            return this;
        }

        public Builder spotPool(@Nullable String spotPool) {
            this.spotPool = spotPool;
            return this;
        }

        FishingSessionRules build() {
            return new FishingSessionRules(this);
        }
    }
}
