package app.l2nx.gs.adapter.api.kafka.sync.settings.app;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

public final class AppSessionSettings {

    private final int recentlyLeftGameMinutes;
    private final int returnThresholdMinutes;
    private final int restartWindowMinutes;
    private final FishingSessionSettings fishing;
    private final PrivateStoreSessionSettings privateStore;

    public AppSessionSettings(
            int recentlyLeftGameMinutes,
            int returnThresholdMinutes,
            int restartWindowMinutes,
            FishingSessionSettings fishing,
            PrivateStoreSessionSettings privateStore) {
        if (recentlyLeftGameMinutes < 0 || returnThresholdMinutes < 0 || restartWindowMinutes < 0) {
            throw new IllegalArgumentException("AppSessionSettings minute values must not be negative");
        }
        this.recentlyLeftGameMinutes = recentlyLeftGameMinutes;
        this.returnThresholdMinutes = returnThresholdMinutes;
        this.restartWindowMinutes = restartWindowMinutes;
        this.fishing = Objects.requireNonNull(fishing, "AppSessionSettings.fishing is required");
        this.privateStore = Objects.requireNonNull(privateStore, "AppSessionSettings.privateStore is required");
    }

    /** A start is refused for this long after the character left the game with a client; {@code 0}: no rule. */
    public int getRecentlyLeftGameMinutes() {
        return recentlyLeftGameMinutes;
    }

    /** A session active for less than this when it ended returns the character to where it started. */
    public int getReturnThresholdMinutes() {
        return returnThresholdMinutes;
    }

    /** A start is refused when a scheduled restart is closer than this. */
    public int getRestartWindowMinutes() {
        return restartWindowMinutes;
    }

    public FishingSessionSettings getFishing() {
        return fishing;
    }

    public PrivateStoreSessionSettings getPrivateStore() {
        return privateStore;
    }

    public Builder toBuilder() {
        return new Builder()
                .recentlyLeftGameMinutes(recentlyLeftGameMinutes)
                .returnThresholdMinutes(returnThresholdMinutes)
                .restartWindowMinutes(restartWindowMinutes)
                .fishing(fishing)
                .privateStore(privateStore);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AppSessionSettings)) return false;
        AppSessionSettings that = (AppSessionSettings) o;
        return recentlyLeftGameMinutes == that.recentlyLeftGameMinutes
                && returnThresholdMinutes == that.returnThresholdMinutes
                && restartWindowMinutes == that.restartWindowMinutes
                && Objects.equals(fishing, that.fishing)
                && Objects.equals(privateStore, that.privateStore);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                recentlyLeftGameMinutes, returnThresholdMinutes, restartWindowMinutes, fishing, privateStore);
    }

    @Override
    public String toString() {
        return "AppSessionSettings[recentlyLeftGameMinutes=" + recentlyLeftGameMinutes
                + ", returnThresholdMinutes=" + returnThresholdMinutes
                + ", restartWindowMinutes=" + restartWindowMinutes
                + ", fishing=" + fishing
                + ", privateStore=" + privateStore + "]";
    }

    public static final class Builder {
        private int recentlyLeftGameMinutes;
        private int returnThresholdMinutes;
        private int restartWindowMinutes;
        private @Nullable FishingSessionSettings fishing;
        private @Nullable PrivateStoreSessionSettings privateStore;

        public Builder recentlyLeftGameMinutes(int recentlyLeftGameMinutes) {
            this.recentlyLeftGameMinutes = recentlyLeftGameMinutes;
            return this;
        }

        public Builder returnThresholdMinutes(int returnThresholdMinutes) {
            this.returnThresholdMinutes = returnThresholdMinutes;
            return this;
        }

        public Builder restartWindowMinutes(int restartWindowMinutes) {
            this.restartWindowMinutes = restartWindowMinutes;
            return this;
        }

        public Builder fishing(FishingSessionSettings fishing) {
            this.fishing = fishing;
            return this;
        }

        public Builder privateStore(PrivateStoreSessionSettings privateStore) {
            this.privateStore = privateStore;
            return this;
        }

        public AppSessionSettings build() {
            return new AppSessionSettings(
                    recentlyLeftGameMinutes, returnThresholdMinutes, restartWindowMinutes, fishing, privateStore);
        }
    }
}
