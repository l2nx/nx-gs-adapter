package app.l2nx.gs.adapter.api.kafka.commands.session;

import java.util.Objects;
import java.util.UUID;

public final class StartSessionResult {

    private final UUID sessionId;

    public StartSessionResult(UUID sessionId) {
        this.sessionId = Objects.requireNonNull(sessionId, "StartSessionResult.sessionId is required");
    }

    /** The same id the session's presence events carry; on a repeat, the session the first start opened. */
    public UUID getSessionId() {
        return sessionId;
    }

    public Builder toBuilder() {
        return new Builder().sessionId(sessionId);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StartSessionResult)) return false;
        return Objects.equals(sessionId, ((StartSessionResult) o).sessionId);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(sessionId);
    }

    @Override
    public String toString() {
        return "StartSessionResult[sessionId=" + sessionId + "]";
    }

    public static final class Builder {
        private UUID sessionId;

        public Builder sessionId(UUID sessionId) {
            this.sessionId = sessionId;
            return this;
        }

        public StartSessionResult build() {
            return new StartSessionResult(sessionId);
        }
    }
}
