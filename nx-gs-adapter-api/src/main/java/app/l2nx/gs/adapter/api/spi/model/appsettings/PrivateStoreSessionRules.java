package app.l2nx.gs.adapter.api.spi.model.appsettings;

import java.util.Objects;

/** The private store from the app (sell, package sell and buy). */
public final class PrivateStoreSessionRules {

    public static final AppRules.Range START_COOLDOWN_MINUTES = AppRules.Range.between(0, 1440);

    private final boolean enabled;
    private final int startCooldownMinutes;

    private PrivateStoreSessionRules(Builder b) {
        START_COOLDOWN_MINUTES.check("appSession.privateStore.startCooldownMinutes", b.startCooldownMinutes);
        this.enabled = b.enabled;
        this.startCooldownMinutes = b.startCooldownMinutes;
    }

    /** {@code false} refuses new starts; sessions already running finish. */
    public boolean enabled() {
        return enabled;
    }

    /**
     * No private-store start (sell or buy) of a character within this many minutes after the real start of that
     * character's previous app private-store session; {@code 0}: no rule. Stopping a store is never limited.
     */
    public int startCooldownMinutes() {
        return startCooldownMinutes;
    }

    Builder toBuilder() {
        return new Builder().enabled(enabled).startCooldownMinutes(startCooldownMinutes);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PrivateStoreSessionRules)) return false;
        PrivateStoreSessionRules that = (PrivateStoreSessionRules) o;
        return enabled == that.enabled && startCooldownMinutes == that.startCooldownMinutes;
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, startCooldownMinutes);
    }

    @Override
    public String toString() {
        return "PrivateStoreSessionRules[enabled=" + enabled + ", startCooldownMinutes=" + startCooldownMinutes + "]";
    }

    public static final class Builder {
        private boolean enabled;
        private int startCooldownMinutes = 5;

        Builder() {}

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder startCooldownMinutes(int startCooldownMinutes) {
            this.startCooldownMinutes = startCooldownMinutes;
            return this;
        }

        PrivateStoreSessionRules build() {
            return new PrivateStoreSessionRules(this);
        }
    }
}
