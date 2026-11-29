package app.l2nx.gs.adapter.api.spi.model.appsettings;

/** How long the adapter's table keeps closed sessions. */
public final class HistoryRules {

    /** The session-history read relies on it: no rule window may exceed the minimum retention. */
    public static final AppRules.Range RETENTION_DAYS = AppRules.Range.atLeast(7);

    private final int retentionDays;

    private HistoryRules(Builder b) {
        RETENTION_DAYS.check("appSession.history.retentionDays", b.retentionDays);
        this.retentionDays = b.retentionDays;
    }

    /** Closed sessions older than this are deleted from the adapter's table at server start. */
    public int retentionDays() {
        return retentionDays;
    }

    Builder toBuilder() {
        return new Builder().retentionDays(retentionDays);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof HistoryRules)) return false;
        return retentionDays == ((HistoryRules) o).retentionDays;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(retentionDays);
    }

    @Override
    public String toString() {
        return "HistoryRules[retentionDays=" + retentionDays + "]";
    }

    public static final class Builder {
        private int retentionDays = 90;

        Builder() {}

        public Builder retentionDays(int retentionDays) {
            this.retentionDays = retentionDays;
            return this;
        }

        HistoryRules build() {
            return new HistoryRules(this);
        }
    }
}
