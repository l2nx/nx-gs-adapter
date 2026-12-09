package app.l2nx.gs.adapter.api.kafka.events.npc;

import app.l2nx.gs.adapter.api.domain.character.CharacterSnapshot;
import app.l2nx.gs.adapter.api.domain.world.KillerType;
import app.l2nx.gs.adapter.api.kafka.events.npc.model.NpcDeathDrop;
import app.l2nx.gs.adapter.api.kafka.events.npc.model.NpcDeathParticipant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Death of an NPC; {@code eventId} (UUIDv7) is the idempotency key, {@code npcTemplateId} the partition key.
 * {@code null} means the source does not know, an empty list means none. {@code killer} is set exactly with
 * {@link KillerType#CHARACTER} (a pet or summon kill carries the owner), {@code killerNpcTemplateId} with {@link KillerType#NPC}.
 *
 * <p>{@code participants[].damage} and {@code dropOwner} come from the game's drop-protection result; a protected group
 * is {@code dropOwner.party} / {@code commandChannel} and {@code dropOwner} only its representative: aggregate by group
 * id. Gson and Jackson may bypass the constructor's checks, so a consumer re-checks what it depends on.</p>
 */
public final class NpcDeathEvent {

    private final UUID eventId;
    private final int npcTemplateId;
    private final @Nullable Long reflectionId;
    private final @Nullable Integer x;
    private final @Nullable Integer y;
    private final @Nullable Integer z;
    private final @Nullable KillerType killerType;
    private final @Nullable CharacterSnapshot killer;
    private final @Nullable Integer killerNpcTemplateId;
    private final @Nullable List<NpcDeathParticipant> participants;
    private final @Nullable CharacterSnapshot dropOwner;
    private final @Nullable List<NpcDeathDrop> drops;

    public NpcDeathEvent(
            UUID eventId,
            int npcTemplateId,
            @Nullable Long reflectionId,
            @Nullable Integer x,
            @Nullable Integer y,
            @Nullable Integer z,
            @Nullable KillerType killerType,
            @Nullable CharacterSnapshot killer,
            @Nullable Integer killerNpcTemplateId,
            @Nullable List<NpcDeathParticipant> participants,
            @Nullable CharacterSnapshot dropOwner,
            @Nullable List<NpcDeathDrop> drops) {
        this.eventId = Objects.requireNonNull(eventId, "NpcDeathEvent.eventId is required");
        if (npcTemplateId <= 0) {
            throw new IllegalArgumentException("NpcDeathEvent.npcTemplateId must be positive, got " + npcTemplateId);
        }
        if ((killer != null) != (killerType == KillerType.CHARACTER)) {
            throw new IllegalArgumentException("NpcDeathEvent.killer is set exactly with killerType CHARACTER");
        }
        if ((killerNpcTemplateId != null) != (killerType == KillerType.NPC)) {
            throw new IllegalArgumentException("NpcDeathEvent.killerNpcTemplateId is set exactly with killerType NPC");
        }
        if (killerNpcTemplateId != null && killerNpcTemplateId <= 0) {
            throw new IllegalArgumentException(
                    "NpcDeathEvent.killerNpcTemplateId must be positive, got " + killerNpcTemplateId);
        }
        this.npcTemplateId = npcTemplateId;
        this.reflectionId = reflectionId;
        this.x = x;
        this.y = y;
        this.z = z;
        this.killerType = killerType;
        this.killer = killer;
        this.killerNpcTemplateId = killerNpcTemplateId;
        this.participants = copy(participants, "participants");
        this.dropOwner = dropOwner;
        this.drops = copy(drops, "drops");
    }

    private static <T> @Nullable List<T> copy(@Nullable List<T> source, String field) {
        if (source == null) {
            return null;
        }
        for (T element : source) {
            Objects.requireNonNull(element, "NpcDeathEvent." + field + " must not contain null");
        }
        return source.isEmpty() ? Collections.<T>emptyList() : Collections.unmodifiableList(new ArrayList<T>(source));
    }

    public UUID getEventId() {
        return eventId;
    }

    public int getNpcTemplateId() {
        return npcTemplateId;
    }

    /** {@code null}: open world, or unknown to the source. */
    public @Nullable Long getReflectionId() {
        return reflectionId;
    }

    public @Nullable Integer getX() {
        return x;
    }

    public @Nullable Integer getY() {
        return y;
    }

    public @Nullable Integer getZ() {
        return z;
    }

    /** {@code null}: the death cannot be attributed. */
    public @Nullable KillerType getKillerType() {
        return killerType;
    }

    public @Nullable CharacterSnapshot getKiller() {
        return killer;
    }

    public @Nullable Integer getKillerNpcTemplateId() {
        return killerNpcTemplateId;
    }

    public @Nullable List<NpcDeathParticipant> getParticipants() {
        return participants;
    }

    public @Nullable CharacterSnapshot getDropOwner() {
        return dropOwner;
    }

    public @Nullable List<NpcDeathDrop> getDrops() {
        return drops;
    }

    public Builder toBuilder() {
        return new Builder()
                .eventId(eventId)
                .npcTemplateId(npcTemplateId)
                .reflectionId(reflectionId)
                .x(x)
                .y(y)
                .z(z)
                .killerType(killerType)
                .killer(killer)
                .killerNpcTemplateId(killerNpcTemplateId)
                .participants(participants)
                .dropOwner(dropOwner)
                .drops(drops);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof NpcDeathEvent)) return false;
        NpcDeathEvent that = (NpcDeathEvent) o;
        return npcTemplateId == that.npcTemplateId
                && eventId.equals(that.eventId)
                && Objects.equals(reflectionId, that.reflectionId)
                && Objects.equals(x, that.x)
                && Objects.equals(y, that.y)
                && Objects.equals(z, that.z)
                && killerType == that.killerType
                && Objects.equals(killer, that.killer)
                && Objects.equals(killerNpcTemplateId, that.killerNpcTemplateId)
                && Objects.equals(participants, that.participants)
                && Objects.equals(dropOwner, that.dropOwner)
                && Objects.equals(drops, that.drops);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                eventId,
                npcTemplateId,
                reflectionId,
                x,
                y,
                z,
                killerType,
                killer,
                killerNpcTemplateId,
                participants,
                dropOwner,
                drops);
    }

    @Override
    public String toString() {
        return "NpcDeathEvent[eventId=" + eventId
                + ", npcTemplateId=" + npcTemplateId
                + ", reflectionId=" + reflectionId
                + ", x=" + x
                + ", y=" + y
                + ", z=" + z
                + ", killerType=" + killerType
                + ", killer=" + killer
                + ", killerNpcTemplateId=" + killerNpcTemplateId
                + ", participants=" + (participants == null ? null : participants.size())
                + ", dropOwner=" + dropOwner
                + ", drops=" + (drops == null ? null : drops.size()) + "]";
    }

    public static final class Builder {
        private @Nullable UUID eventId;
        private int npcTemplateId;
        private @Nullable Long reflectionId;
        private @Nullable Integer x;
        private @Nullable Integer y;
        private @Nullable Integer z;
        private @Nullable KillerType killerType;
        private @Nullable CharacterSnapshot killer;
        private @Nullable Integer killerNpcTemplateId;
        private @Nullable List<NpcDeathParticipant> participants;
        private @Nullable CharacterSnapshot dropOwner;
        private @Nullable List<NpcDeathDrop> drops;

        public Builder eventId(UUID eventId) {
            this.eventId = eventId;
            return this;
        }

        public Builder npcTemplateId(int npcTemplateId) {
            this.npcTemplateId = npcTemplateId;
            return this;
        }

        public Builder reflectionId(@Nullable Long reflectionId) {
            this.reflectionId = reflectionId;
            return this;
        }

        public Builder x(@Nullable Integer x) {
            this.x = x;
            return this;
        }

        public Builder y(@Nullable Integer y) {
            this.y = y;
            return this;
        }

        public Builder z(@Nullable Integer z) {
            this.z = z;
            return this;
        }

        public Builder killerType(@Nullable KillerType killerType) {
            this.killerType = killerType;
            return this;
        }

        public Builder killer(@Nullable CharacterSnapshot killer) {
            this.killer = killer;
            return this;
        }

        public Builder killerNpcTemplateId(@Nullable Integer killerNpcTemplateId) {
            this.killerNpcTemplateId = killerNpcTemplateId;
            return this;
        }

        public Builder participants(@Nullable List<NpcDeathParticipant> participants) {
            this.participants = participants;
            return this;
        }

        public Builder dropOwner(@Nullable CharacterSnapshot dropOwner) {
            this.dropOwner = dropOwner;
            return this;
        }

        public Builder drops(@Nullable List<NpcDeathDrop> drops) {
            this.drops = drops;
            return this;
        }

        public NpcDeathEvent build() {
            return new NpcDeathEvent(
                    eventId,
                    npcTemplateId,
                    reflectionId,
                    x,
                    y,
                    z,
                    killerType,
                    killer,
                    killerNpcTemplateId,
                    participants,
                    dropOwner,
                    drops);
        }
    }
}
