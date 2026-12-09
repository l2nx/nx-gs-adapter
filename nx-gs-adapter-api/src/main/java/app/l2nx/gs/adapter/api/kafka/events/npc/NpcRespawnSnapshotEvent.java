package app.l2nx.gs.adapter.api.kafka.events.npc;

import app.l2nx.gs.adapter.api.kafka.events.npc.model.NpcRespawnEntry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Full respawn state, not a delta: a consumer drops NPCs absent from a newer snapshot; empty {@code npcs} means the
 * source tracks none. Consumers dedupe and order snapshots on {@code eventId} (UUIDv7).
 */
public final class NpcRespawnSnapshotEvent {

    private final UUID eventId;
    private final List<NpcRespawnEntry> npcs;

    public NpcRespawnSnapshotEvent(UUID eventId, List<NpcRespawnEntry> npcs) {
        this.eventId = Objects.requireNonNull(eventId, "NpcRespawnSnapshotEvent.eventId is required");
        Objects.requireNonNull(npcs, "NpcRespawnSnapshotEvent.npcs is required");
        for (NpcRespawnEntry npc : npcs) {
            Objects.requireNonNull(npc, "NpcRespawnSnapshotEvent.npcs must not contain null");
        }
        this.npcs = Collections.unmodifiableList(new ArrayList<NpcRespawnEntry>(npcs));
    }

    public UUID getEventId() {
        return eventId;
    }

    public List<NpcRespawnEntry> getNpcs() {
        return npcs;
    }

    public Builder toBuilder() {
        return new Builder().eventId(eventId).npcs(npcs);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof NpcRespawnSnapshotEvent)) return false;
        NpcRespawnSnapshotEvent that = (NpcRespawnSnapshotEvent) o;
        return eventId.equals(that.eventId) && npcs.equals(that.npcs);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId, npcs);
    }

    @Override
    public String toString() {
        return "NpcRespawnSnapshotEvent[eventId=" + eventId + ", npcs=" + npcs + "]";
    }

    public static final class Builder {
        private @Nullable UUID eventId;
        private @Nullable List<NpcRespawnEntry> npcs;

        public Builder eventId(UUID eventId) {
            this.eventId = eventId;
            return this;
        }

        public Builder npcs(List<NpcRespawnEntry> npcs) {
            this.npcs = npcs;
            return this;
        }

        public NpcRespawnSnapshotEvent build() {
            return new NpcRespawnSnapshotEvent(eventId, npcs);
        }
    }
}
