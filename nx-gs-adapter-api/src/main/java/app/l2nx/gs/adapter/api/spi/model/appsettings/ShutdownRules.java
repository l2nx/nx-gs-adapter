package app.l2nx.gs.adapter.api.spi.model.appsettings;

public final class ShutdownRules {

    public static final AppRules.Range RESULT_MILLIS_PER_SESSION = AppRules.Range.atLeast(1);

    private final int resultMillisPerSession;

    private ShutdownRules(Builder b) {
        RESULT_MILLIS_PER_SESSION.check("appSession.shutdown.resultMillisPerSession", b.resultMillisPerSession);
        this.resultMillisPerSession = b.resultMillisPerSession;
    }

    /** Added per open session to the stop's wait for the sessions' results, on top of a fixed 5 s. */
    public int resultMillisPerSession() {
        return resultMillisPerSession;
    }

    Builder toBuilder() {
        return new Builder().resultMillisPerSession(resultMillisPerSession);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ShutdownRules)) return false;
        return resultMillisPerSession == ((ShutdownRules) o).resultMillisPerSession;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(resultMillisPerSession);
    }

    @Override
    public String toString() {
        return "ShutdownRules[resultMillisPerSession=" + resultMillisPerSession + "]";
    }

    public static final class Builder {
        private int resultMillisPerSession = 20;

        Builder() {}

        public Builder resultMillisPerSession(int resultMillisPerSession) {
            this.resultMillisPerSession = resultMillisPerSession;
            return this;
        }

        ShutdownRules build() {
            return new ShutdownRules(this);
        }
    }
}
