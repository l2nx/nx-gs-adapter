package app.l2nx.gs.adapter.api.kafka.events.character;

import app.l2nx.gs.adapter.api.domain.character.ActivityType;
import app.l2nx.gs.adapter.api.kafka.events.character.model.SessionSource;
import app.l2nx.gs.adapter.api.kafka.events.character.result.SessionResult;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * One block of a running session: what accrued since the previous block of the same session. Keyed by
 * {@code characterId} like the presence events, so start, checkpoints and end stay in one partition in order;
 * {@code eventId} is a UUIDv7 whose time is the time of the cut. Gson and Jackson may bypass the constructor, so a
 * consumer re-checks what it depends on.
 */
public final class SessionResultCheckpointEvent {

    private final UUID eventId;
    private final UUID sessionId;
    private final long characterId;
    private final int sequence;
    private final SessionSource source;
    private final @Nullable ActivityType activity;
    private final SessionResult result;

    public SessionResultCheckpointEvent(
            UUID eventId,
            UUID sessionId,
            long characterId,
            int sequence,
            SessionSource source,
            @Nullable ActivityType activity,
            SessionResult result) {
        this.eventId = Objects.requireNonNull(eventId, "SessionResultCheckpointEvent.eventId is required");
        this.sessionId = Objects.requireNonNull(sessionId, "SessionResultCheckpointEvent.sessionId is required");
        this.source = Objects.requireNonNull(source, "SessionResultCheckpointEvent.source is required");
        this.result = Objects.requireNonNull(result, "SessionResultCheckpointEvent.result is required");
        if (sequence < 1) {
            throw new IllegalArgumentException(
                    "SessionResultCheckpointEvent.sequence must be at least 1, got " + sequence);
        }
        if (result.recordsNothing()) {
            throw new IllegalArgumentException("SessionResultCheckpointEvent.result must not be empty");
        }
        if (result.isPartial()) {
            throw new IllegalArgumentException("SessionResultCheckpointEvent.result must not be partial");
        }
        this.characterId = characterId;
        this.sequence = sequence;
        this.activity = activity;
    }

    public UUID getEventId() {
        return eventId;
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public long getCharacterId() {
        return characterId;
    }

    /**
     * Numbers the session's blocks from 1 without reuse, the end's {@code resultSequence} included; a dropped or unsent
     * block still occupies its number, so a missing number is a gap. A consumer dedups by {@code (sessionId, sequence)}.
     */
    public int getSequence() {
        return sequence;
    }

    /** As on the presence events of the session. */
    public SessionSource getSource() {
        return source;
    }

    /** The primary activity during the whole block ({@link ActivityType#primaryOf}), {@code null} for none; a change cuts the block. */
    public @Nullable ActivityType getActivity() {
        return activity;
    }

    public SessionResult getResult() {
        return result;
    }

    public Builder toBuilder() {
        return new Builder()
                .eventId(eventId)
                .sessionId(sessionId)
                .characterId(characterId)
                .sequence(sequence)
                .source(source)
                .activity(activity)
                .result(result);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SessionResultCheckpointEvent)) return false;
        SessionResultCheckpointEvent that = (SessionResultCheckpointEvent) o;
        return characterId == that.characterId
                && sequence == that.sequence
                && Objects.equals(eventId, that.eventId)
                && Objects.equals(sessionId, that.sessionId)
                && source == that.source
                && activity == that.activity
                && Objects.equals(result, that.result);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId, sessionId, characterId, sequence, source, activity, result);
    }

    @Override
    public String toString() {
        return "SessionResultCheckpointEvent[eventId=" + eventId
                + ", sessionId=" + sessionId
                + ", characterId=" + characterId
                + ", sequence=" + sequence
                + ", source=" + source
                + ", activity=" + activity
                + ", result=" + result + "]";
    }

    public static final class Builder {
        private @Nullable UUID eventId;
        private @Nullable UUID sessionId;
        private long characterId;
        private int sequence;
        private @Nullable SessionSource source;
        private @Nullable ActivityType activity;
        private @Nullable SessionResult result;

        public Builder eventId(@Nullable UUID eventId) {
            this.eventId = eventId;
            return this;
        }

        public Builder sessionId(@Nullable UUID sessionId) {
            this.sessionId = sessionId;
            return this;
        }

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder sequence(int sequence) {
            this.sequence = sequence;
            return this;
        }

        public Builder source(@Nullable SessionSource source) {
            this.source = source;
            return this;
        }

        public Builder activity(@Nullable ActivityType activity) {
            this.activity = activity;
            return this;
        }

        public Builder result(@Nullable SessionResult result) {
            this.result = result;
            return this;
        }

        public SessionResultCheckpointEvent build() {
            return new SessionResultCheckpointEvent(
                    eventId, sessionId, characterId, sequence, source, activity, result);
        }
    }
}
