package app.l2nx.gs.adapter.api.kafka.events.clan.division;

import app.l2nx.gs.adapter.api.kafka.events.clan.division.model.ClanDivisionSnapshotEntry;
import java.util.*;
import org.jspecify.annotations.Nullable;

/**
 * Full snapshot, not a delta: with {@code complete=true} the consumer removes divisions absent from it, with
 * {@code false} it removes none. {@code eventId} must be a UUIDv7; an older snapshot than the last applied is ignored.
 */
public final class ClanDivisionSnapshotEvent {

    private final UUID eventId;
    private final boolean complete;
    private final List<ClanDivisionSnapshotEntry> divisions;
    private final @Nullable Map<String, String> metadata;

    public ClanDivisionSnapshotEvent(
            UUID eventId,
            boolean complete,
            @Nullable List<ClanDivisionSnapshotEntry> divisions,
            @Nullable Map<String, String> metadata) {
        this.eventId = Objects.requireNonNull(eventId, "ClanDivisionSnapshotEvent.eventId is required");
        this.complete = complete;
        this.divisions = copyDivisions(divisions);
        this.metadata =
                metadata == null ? null : Collections.unmodifiableMap(new LinkedHashMap<String, String>(metadata));
    }

    private static List<ClanDivisionSnapshotEntry> copyDivisions(@Nullable List<ClanDivisionSnapshotEntry> divisions) {
        if (divisions == null || divisions.isEmpty()) {
            return Collections.<ClanDivisionSnapshotEntry>emptyList();
        }
        Set<String> codes = new HashSet<String>();
        for (ClanDivisionSnapshotEntry division : divisions) {
            Objects.requireNonNull(division, "ClanDivisionSnapshotEvent.divisions must not contain null");
            if (!codes.add(division.getCode())) {
                throw new IllegalArgumentException(
                        "ClanDivisionSnapshotEvent.divisions repeat code " + division.getCode());
            }
        }
        return Collections.unmodifiableList(new ArrayList<ClanDivisionSnapshotEntry>(divisions));
    }

    public UUID getEventId() {
        return eventId;
    }

    public boolean isComplete() {
        return complete;
    }

    public List<ClanDivisionSnapshotEntry> getDivisions() {
        return divisions;
    }

    public @Nullable Map<String, String> getMetadata() {
        return metadata;
    }

    public Builder toBuilder() {
        return new Builder()
                .eventId(eventId)
                .complete(complete)
                .divisions(divisions)
                .metadata(metadata);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ClanDivisionSnapshotEvent)) return false;
        ClanDivisionSnapshotEvent that = (ClanDivisionSnapshotEvent) o;
        return complete == that.complete
                && eventId.equals(that.eventId)
                && divisions.equals(that.divisions)
                && Objects.equals(metadata, that.metadata);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId, complete, divisions, metadata);
    }

    @Override
    public String toString() {
        return "ClanDivisionSnapshotEvent[eventId=" + eventId + ", complete=" + complete + ", divisions=" + divisions
                + ", metadata=" + metadata + "]";
    }

    public static final class Builder {
        private @Nullable UUID eventId;
        private boolean complete;
        private @Nullable List<ClanDivisionSnapshotEntry> divisions;
        private @Nullable Map<String, String> metadata;

        public Builder eventId(UUID eventId) {
            this.eventId = eventId;
            return this;
        }

        public Builder complete(boolean complete) {
            this.complete = complete;
            return this;
        }

        public Builder divisions(@Nullable List<ClanDivisionSnapshotEntry> divisions) {
            this.divisions = divisions;
            return this;
        }

        public Builder metadata(@Nullable Map<String, String> metadata) {
            this.metadata = metadata;
            return this;
        }

        public ClanDivisionSnapshotEvent build() {
            return new ClanDivisionSnapshotEvent(eventId, complete, divisions, metadata);
        }
    }
}
