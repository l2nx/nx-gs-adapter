package app.l2nx.gs.adapter.api.kafka.events.fortress;

import java.util.*;
import org.jspecify.annotations.Nullable;

/**
 * Snapshot of the server's fortresses, not a delta. {@code complete=true}: every fortress is listed and the consumer
 * drops those absent from a newer snapshot. {@code false}: only fortresses whose owner resolved to a clan id are
 * listed; none are dropped. {@code eventId} MUST be a UUIDv7; consumers dedupe and order on it.
 */
public final class FortressSnapshotEvent {

    private final UUID eventId;
    private final boolean complete;
    private final List<FortressSnapshotEntry> fortresses;
    private final @Nullable Map<String, String> metadata;

    public FortressSnapshotEvent(
            UUID eventId,
            boolean complete,
            @Nullable List<FortressSnapshotEntry> fortresses,
            @Nullable Map<String, String> metadata) {
        this.eventId = Objects.requireNonNull(eventId, "FortressSnapshotEvent.eventId is required");
        this.complete = complete;
        this.fortresses = fortresses == null || fortresses.isEmpty()
                ? Collections.<FortressSnapshotEntry>emptyList()
                : Collections.unmodifiableList(new ArrayList<FortressSnapshotEntry>(fortresses));
        this.metadata =
                metadata == null ? null : Collections.unmodifiableMap(new LinkedHashMap<String, String>(metadata));
    }

    public UUID getEventId() {
        return eventId;
    }

    public boolean isComplete() {
        return complete;
    }

    public List<FortressSnapshotEntry> getFortresses() {
        return fortresses;
    }

    public @Nullable Map<String, String> getMetadata() {
        return metadata;
    }

    public Builder toBuilder() {
        return new Builder()
                .eventId(eventId)
                .complete(complete)
                .fortresses(fortresses)
                .metadata(metadata);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FortressSnapshotEvent)) return false;
        FortressSnapshotEvent that = (FortressSnapshotEvent) o;
        return complete == that.complete
                && eventId.equals(that.eventId)
                && fortresses.equals(that.fortresses)
                && Objects.equals(metadata, that.metadata);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId, complete, fortresses, metadata);
    }

    @Override
    public String toString() {
        return "FortressSnapshotEvent[eventId=" + eventId + ", complete=" + complete + ", fortresses=" + fortresses
                + ", metadata=" + metadata + "]";
    }

    public static final class Builder {
        private @Nullable UUID eventId;
        private boolean complete;
        private @Nullable List<FortressSnapshotEntry> fortresses;
        private @Nullable Map<String, String> metadata;

        public Builder eventId(UUID eventId) {
            this.eventId = eventId;
            return this;
        }

        public Builder complete(boolean complete) {
            this.complete = complete;
            return this;
        }

        public Builder fortresses(@Nullable List<FortressSnapshotEntry> fortresses) {
            this.fortresses = fortresses;
            return this;
        }

        public Builder metadata(@Nullable Map<String, String> metadata) {
            this.metadata = metadata;
            return this;
        }

        public FortressSnapshotEvent build() {
            return new FortressSnapshotEvent(eventId, complete, fortresses, metadata);
        }
    }
}
