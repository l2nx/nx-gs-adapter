package app.l2nx.gs.adapter.api.kafka.commands.session;

public final class StopSessionResult {

    private final boolean stopped;

    public StopSessionResult(boolean stopped) {
        this.stopped = stopped;
    }

    /** {@code false} when the session was unknown or already closed. */
    public boolean isStopped() {
        return stopped;
    }

    public Builder toBuilder() {
        return new Builder().stopped(stopped);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StopSessionResult)) return false;
        return stopped == ((StopSessionResult) o).stopped;
    }

    @Override
    public int hashCode() {
        return Boolean.hashCode(stopped);
    }

    @Override
    public String toString() {
        return "StopSessionResult[stopped=" + stopped + "]";
    }

    public static final class Builder {
        private boolean stopped;

        public Builder stopped(boolean stopped) {
            this.stopped = stopped;
            return this;
        }

        public StopSessionResult build() {
            return new StopSessionResult(stopped);
        }
    }
}
