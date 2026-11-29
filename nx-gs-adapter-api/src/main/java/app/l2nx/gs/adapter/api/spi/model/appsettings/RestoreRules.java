package app.l2nx.gs.adapter.api.spi.model.appsettings;

import java.util.Objects;

/** The pace at which the engine returns the characters of open sessions to the world after a restart. */
public final class RestoreRules {

    public static final AppRules.Range BATCH_SIZE = AppRules.Range.atLeast(1);
    public static final AppRules.Range BATCH_PAUSE_MILLIS = AppRules.Range.atLeast(0);

    private final int batchSize;
    private final int batchPauseMillis;

    private RestoreRules(Builder b) {
        BATCH_SIZE.check("appSession.restore.batchSize", b.batchSize);
        BATCH_PAUSE_MILLIS.check("appSession.restore.batchPauseMillis", b.batchPauseMillis);
        this.batchSize = b.batchSize;
        this.batchPauseMillis = b.batchPauseMillis;
    }

    /** Sessions restored per batch; the engine caps it at its share of the IO pool. */
    public int batchSize() {
        return batchSize;
    }

    public int batchPauseMillis() {
        return batchPauseMillis;
    }

    Builder toBuilder() {
        return new Builder().batchSize(batchSize).batchPauseMillis(batchPauseMillis);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RestoreRules)) return false;
        RestoreRules that = (RestoreRules) o;
        return batchSize == that.batchSize && batchPauseMillis == that.batchPauseMillis;
    }

    @Override
    public int hashCode() {
        return Objects.hash(batchSize, batchPauseMillis);
    }

    @Override
    public String toString() {
        return "RestoreRules[batchSize=" + batchSize + ", batchPauseMillis=" + batchPauseMillis + "]";
    }

    public static final class Builder {
        private int batchSize = 10;
        private int batchPauseMillis = 1000;

        Builder() {}

        public Builder batchSize(int batchSize) {
            this.batchSize = batchSize;
            return this;
        }

        public Builder batchPauseMillis(int batchPauseMillis) {
            this.batchPauseMillis = batchPauseMillis;
            return this;
        }

        RestoreRules build() {
            return new RestoreRules(this);
        }
    }
}
