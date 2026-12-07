package app.l2nx.gs.adapter.api.kafka.events.clanhall;

import java.util.*;
import org.jspecify.annotations.Nullable;

/**
 * Snapshot of the server's clan halls, not a delta. {@code complete=true}: every hall is listed and the consumer drops
 * those absent from a newer snapshot. {@code false}: only halls whose owner resolved to a clan id are listed; none
 * are dropped. {@code eventId} MUST be a UUIDv7; consumers dedupe and order on it.
 */
public final class ClanHallSnapshotEvent {

    private final UUID eventId;
    private final boolean complete;
    private final List<ClanHallSnapshotEntry> clanHalls;
    private final @Nullable Map<String, String> metadata;

    public ClanHallSnapshotEvent(
            UUID eventId,
            boolean complete,
            @Nullable List<ClanHallSnapshotEntry> clanHalls,
            @Nullable Map<String, String> metadata) {
        this.eventId = Objects.requireNonNull(eventId, "ClanHallSnapshotEvent.eventId is required");
        this.complete = complete;
        this.clanHalls = clanHalls == null || clanHalls.isEmpty()
                ? Collections.<ClanHallSnapshotEntry>emptyList()
                : Collections.unmodifiableList(new ArrayList<ClanHallSnapshotEntry>(clanHalls));
        this.metadata =
                metadata == null ? null : Collections.unmodifiableMap(new LinkedHashMap<String, String>(metadata));
    }

    public UUID getEventId() {
        return eventId;
    }

    public boolean isComplete() {
        return complete;
    }

    public List<ClanHallSnapshotEntry> getClanHalls() {
        return clanHalls;
    }

    public @Nullable Map<String, String> getMetadata() {
        return metadata;
    }

    public Builder toBuilder() {
        return new Builder()
                .eventId(eventId)
                .complete(complete)
                .clanHalls(clanHalls)
                .metadata(metadata);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ClanHallSnapshotEvent)) return false;
        ClanHallSnapshotEvent that = (ClanHallSnapshotEvent) o;
        return complete == that.complete
                && eventId.equals(that.eventId)
                && clanHalls.equals(that.clanHalls)
                && Objects.equals(metadata, that.metadata);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId, complete, clanHalls, metadata);
    }

    @Override
    public String toString() {
        return "ClanHallSnapshotEvent[eventId=" + eventId + ", complete=" + complete + ", clanHalls=" + clanHalls
                + ", metadata=" + metadata + "]";
    }

    public static final class Builder {
        private @Nullable UUID eventId;
        private boolean complete;
        private @Nullable List<ClanHallSnapshotEntry> clanHalls;
        private @Nullable Map<String, String> metadata;

        public Builder eventId(UUID eventId) {
            this.eventId = eventId;
            return this;
        }

        public Builder complete(boolean complete) {
            this.complete = complete;
            return this;
        }

        public Builder clanHalls(@Nullable List<ClanHallSnapshotEntry> clanHalls) {
            this.clanHalls = clanHalls;
            return this;
        }

        public Builder metadata(@Nullable Map<String, String> metadata) {
            this.metadata = metadata;
            return this;
        }

        public ClanHallSnapshotEvent build() {
            return new ClanHallSnapshotEvent(eventId, complete, clanHalls, metadata);
        }
    }
}
