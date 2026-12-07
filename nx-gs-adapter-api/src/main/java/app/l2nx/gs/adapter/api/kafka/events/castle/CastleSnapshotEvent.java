package app.l2nx.gs.adapter.api.kafka.events.castle;

import java.util.*;
import org.jspecify.annotations.Nullable;

/**
 * Snapshot of the server's castles, not a delta. {@code complete = true}: every castle is listed and the consumer drops
 * those absent from a newer snapshot. {@code false}: only castles whose owner the source resolved to a clan id are
 * listed; the consumer updates them and drops none. {@code eventId} MUST be a UUIDv7; consumers dedupe and order on it.
 */
public final class CastleSnapshotEvent {

    private final UUID eventId;
    private final boolean complete;
    private final List<CastleSnapshotEntry> castles;
    private final @Nullable Map<String, String> metadata;

    public CastleSnapshotEvent(
            UUID eventId,
            boolean complete,
            @Nullable List<CastleSnapshotEntry> castles,
            @Nullable Map<String, String> metadata) {
        this.eventId = Objects.requireNonNull(eventId, "CastleSnapshotEvent.eventId is required");
        this.complete = complete;
        this.castles = freezeList(castles);
        this.metadata =
                metadata == null ? null : Collections.unmodifiableMap(new LinkedHashMap<String, String>(metadata));
    }

    public UUID getEventId() {
        return eventId;
    }

    public boolean isComplete() {
        return complete;
    }

    public List<CastleSnapshotEntry> getCastles() {
        return castles;
    }

    public @Nullable Map<String, String> getMetadata() {
        return metadata;
    }

    public Builder toBuilder() {
        return new Builder()
                .eventId(eventId)
                .complete(complete)
                .castles(castles)
                .metadata(metadata);
    }

    public static Builder builder() {
        return new Builder();
    }

    private static List<CastleSnapshotEntry> freezeList(@Nullable List<CastleSnapshotEntry> src) {
        if (src == null || src.isEmpty()) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(new ArrayList<CastleSnapshotEntry>(src));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CastleSnapshotEvent)) return false;
        CastleSnapshotEvent that = (CastleSnapshotEvent) o;
        return complete == that.complete
                && Objects.equals(eventId, that.eventId)
                && Objects.equals(castles, that.castles)
                && Objects.equals(metadata, that.metadata);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId, complete, castles, metadata);
    }

    @Override
    public String toString() {
        return "CastleSnapshotEvent[eventId=" + eventId + ", complete=" + complete + ", castles=" + castles
                + ", metadata=" + metadata + "]";
    }

    public static final class Builder {
        private UUID eventId;
        private boolean complete;
        private @Nullable List<CastleSnapshotEntry> castles;
        private @Nullable Map<String, String> metadata;

        public Builder eventId(UUID eventId) {
            this.eventId = eventId;
            return this;
        }

        public Builder complete(boolean complete) {
            this.complete = complete;
            return this;
        }

        public Builder castles(@Nullable List<CastleSnapshotEntry> castles) {
            this.castles = castles;
            return this;
        }

        public Builder metadata(@Nullable Map<String, String> metadata) {
            this.metadata = metadata;
            return this;
        }

        public CastleSnapshotEvent build() {
            return new CastleSnapshotEvent(eventId, complete, castles, metadata);
        }
    }
}
