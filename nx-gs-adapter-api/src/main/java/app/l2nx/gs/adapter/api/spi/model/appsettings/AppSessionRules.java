package app.l2nx.gs.adapter.api.spi.model.appsettings;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Characters the app places in the world: the rules every session type shares, one group per session type and the
 * engine's own pacing. There is no lookup by activity: a host checks the group of the type it starts.
 */
public final class AppSessionRules {

    public static final AppRules.Range RECENTLY_LEFT_GAME_MINUTES = AppRules.Range.between(0, 60);
    public static final AppRules.Range RESTART_WINDOW_MINUTES = AppRules.Range.between(0, 120);
    public static final AppRules.Range RETURN_THRESHOLD_MINUTES = AppRules.Range.atLeast(0);

    private final int recentlyLeftGameMinutes;
    private final int restartWindowMinutes;
    private final int returnThresholdMinutes;
    private final PhantomRules phantom;
    private final FishingSessionRules fishing;
    private final TradeSessionRules trade;
    private final RestoreRules restore;
    private final ShutdownRules shutdown;
    private final HistoryRules history;

    private AppSessionRules(Builder b) {
        RECENTLY_LEFT_GAME_MINUTES.check("appSession.recentlyLeftGameMinutes", b.recentlyLeftGameMinutes);
        RESTART_WINDOW_MINUTES.check("appSession.restartWindowMinutes", b.restartWindowMinutes);
        RETURN_THRESHOLD_MINUTES.check("appSession.returnThresholdMinutes", b.returnThresholdMinutes);
        this.recentlyLeftGameMinutes = b.recentlyLeftGameMinutes;
        this.restartWindowMinutes = b.restartWindowMinutes;
        this.returnThresholdMinutes = b.returnThresholdMinutes;
        this.phantom = b.phantom.build();
        this.fishing = b.fishing.build();
        this.trade = b.trade.build();
        this.restore = b.restore.build();
        this.shutdown = b.shutdown.build();
        this.history = b.history.build();
    }

    /** No app start within this many minutes after the character left the game with a client; {@code 0}: no rule. */
    public int recentlyLeftGameMinutes() {
        return recentlyLeftGameMinutes;
    }

    /** No app start when a scheduled restart is closer than this many minutes. */
    public int restartWindowMinutes() {
        return restartWindowMinutes;
    }

    /**
     * A session ending with less time in the world than this returns the character to its origin. The engine fixes the
     * value per session at its start, so a change governs new sessions only.
     */
    public int returnThresholdMinutes() {
        return returnThresholdMinutes;
    }

    public PhantomRules phantom() {
        return phantom;
    }

    public FishingSessionRules fishing() {
        return fishing;
    }

    public TradeSessionRules trade() {
        return trade;
    }

    public RestoreRules restore() {
        return restore;
    }

    public ShutdownRules shutdown() {
        return shutdown;
    }

    public HistoryRules history() {
        return history;
    }

    Builder toBuilder() {
        Builder b = new Builder(
                phantom.toBuilder(),
                fishing.toBuilder(),
                trade.toBuilder(),
                restore.toBuilder(),
                shutdown.toBuilder(),
                history.toBuilder());
        return b.recentlyLeftGameMinutes(recentlyLeftGameMinutes)
                .restartWindowMinutes(restartWindowMinutes)
                .returnThresholdMinutes(returnThresholdMinutes);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AppSessionRules)) return false;
        AppSessionRules that = (AppSessionRules) o;
        return recentlyLeftGameMinutes == that.recentlyLeftGameMinutes
                && restartWindowMinutes == that.restartWindowMinutes
                && returnThresholdMinutes == that.returnThresholdMinutes
                && phantom.equals(that.phantom)
                && fishing.equals(that.fishing)
                && trade.equals(that.trade)
                && restore.equals(that.restore)
                && shutdown.equals(that.shutdown)
                && history.equals(that.history);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                recentlyLeftGameMinutes,
                restartWindowMinutes,
                returnThresholdMinutes,
                phantom,
                fishing,
                trade,
                restore,
                shutdown,
                history);
    }

    @Override
    public String toString() {
        return "AppSessionRules[recentlyLeftGameMinutes=" + recentlyLeftGameMinutes
                + ", restartWindowMinutes=" + restartWindowMinutes
                + ", returnThresholdMinutes=" + returnThresholdMinutes
                + ", phantom=" + phantom
                + ", fishing=" + fishing
                + ", trade=" + trade
                + ", restore=" + restore
                + ", shutdown=" + shutdown
                + ", history=" + history + "]";
    }

    public static final class Builder {
        private int recentlyLeftGameMinutes = 2;
        private int restartWindowMinutes = 15;
        private int returnThresholdMinutes = 30;
        private final PhantomRules.Builder phantom;
        private final FishingSessionRules.Builder fishing;
        private final TradeSessionRules.Builder trade;
        private final RestoreRules.Builder restore;
        private final ShutdownRules.Builder shutdown;
        private final HistoryRules.Builder history;

        Builder() {
            this(
                    new PhantomRules.Builder(),
                    new FishingSessionRules.Builder(),
                    new TradeSessionRules.Builder(),
                    new RestoreRules.Builder(),
                    new ShutdownRules.Builder(),
                    new HistoryRules.Builder());
        }

        private Builder(
                PhantomRules.Builder phantom,
                FishingSessionRules.Builder fishing,
                TradeSessionRules.Builder trade,
                RestoreRules.Builder restore,
                ShutdownRules.Builder shutdown,
                HistoryRules.Builder history) {
            this.phantom = phantom;
            this.fishing = fishing;
            this.trade = trade;
            this.restore = restore;
            this.shutdown = shutdown;
            this.history = history;
        }

        public Builder recentlyLeftGameMinutes(int recentlyLeftGameMinutes) {
            this.recentlyLeftGameMinutes = recentlyLeftGameMinutes;
            return this;
        }

        public Builder restartWindowMinutes(int restartWindowMinutes) {
            this.restartWindowMinutes = restartWindowMinutes;
            return this;
        }

        public Builder returnThresholdMinutes(int returnThresholdMinutes) {
            this.returnThresholdMinutes = returnThresholdMinutes;
            return this;
        }

        public Builder phantom(Consumer<PhantomRules.Builder> change) {
            change.accept(phantom);
            return this;
        }

        public Builder fishing(Consumer<FishingSessionRules.Builder> change) {
            change.accept(fishing);
            return this;
        }

        public Builder trade(Consumer<TradeSessionRules.Builder> change) {
            change.accept(trade);
            return this;
        }

        public Builder restore(Consumer<RestoreRules.Builder> change) {
            change.accept(restore);
            return this;
        }

        public Builder shutdown(Consumer<ShutdownRules.Builder> change) {
            change.accept(shutdown);
            return this;
        }

        public Builder history(Consumer<HistoryRules.Builder> change) {
            change.accept(history);
            return this;
        }

        AppSessionRules build() {
            return new AppSessionRules(this);
        }
    }
}
