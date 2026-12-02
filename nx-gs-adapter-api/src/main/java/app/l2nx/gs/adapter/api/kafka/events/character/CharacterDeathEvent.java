package app.l2nx.gs.adapter.api.kafka.events.character;

import app.l2nx.gs.adapter.api.domain.character.ActivityType;
import app.l2nx.gs.adapter.api.domain.character.CharacterSnapshot;
import app.l2nx.gs.adapter.api.kafka.events.character.model.KillerType;
import app.l2nx.gs.adapter.api.kafka.events.character.model.PvpKillContext;
import app.l2nx.gs.adapter.api.kafka.events.character.model.PvpKillType;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Death of a character, with or without a client. {@code eventId} is a UUIDv7 idempotency key; {@code character} is
 * the victim as it was at death and its {@code characterId} the partition key.
 *
 * <p>{@code killer} is set exactly with {@link KillerType#CHARACTER} (a pet or summon kill carries the owner),
 * {@code killerNpcId} exactly with {@link KillerType#NPC}; an unattributable death has no {@code killerType}.
 * {@code pvpKillType} and {@code pvpKillContext} only with {@code killer}; {@code activity} is {@code null} when none.</p>
 *
 * <p>Gson and Jackson may bypass the constructor, so a consumer re-checks what it depends on.</p>
 */
public final class CharacterDeathEvent {

    private final UUID eventId;
    private final CharacterSnapshot character;
    private final @Nullable KillerType killerType;
    private final @Nullable CharacterSnapshot killer;
    private final @Nullable Long killerNpcId;
    private final @Nullable PvpKillType pvpKillType;
    private final @Nullable PvpKillContext pvpKillContext;
    private final @Nullable ActivityType activity;

    public CharacterDeathEvent(
            UUID eventId,
            CharacterSnapshot character,
            @Nullable KillerType killerType,
            @Nullable CharacterSnapshot killer,
            @Nullable Long killerNpcId,
            @Nullable PvpKillType pvpKillType,
            @Nullable PvpKillContext pvpKillContext,
            @Nullable ActivityType activity) {
        this.eventId = Objects.requireNonNull(eventId, "CharacterDeathEvent.eventId is required");
        this.character = Objects.requireNonNull(character, "CharacterDeathEvent.character is required");
        if ((killer != null) != (killerType == KillerType.CHARACTER)) {
            throw new IllegalArgumentException("CharacterDeathEvent.killer is set exactly with killerType CHARACTER");
        }
        if ((killerNpcId != null) != (killerType == KillerType.NPC)) {
            throw new IllegalArgumentException("CharacterDeathEvent.killerNpcId is set exactly with killerType NPC");
        }
        if (killer == null && (pvpKillType != null || pvpKillContext != null)) {
            throw new IllegalArgumentException(
                    "CharacterDeathEvent.pvpKillType and pvpKillContext are only allowed with a killer");
        }
        if (killer != null && killer.getCharacterId() == character.getCharacterId()) {
            throw new IllegalArgumentException("CharacterDeathEvent.killer must not be the character itself");
        }
        this.killerType = killerType;
        this.killer = killer;
        this.killerNpcId = killerNpcId;
        this.pvpKillType = pvpKillType;
        this.pvpKillContext = pvpKillContext;
        this.activity = activity;
    }

    public UUID getEventId() {
        return eventId;
    }

    public CharacterSnapshot getCharacter() {
        return character;
    }

    public @Nullable KillerType getKillerType() {
        return killerType;
    }

    public @Nullable CharacterSnapshot getKiller() {
        return killer;
    }

    public @Nullable Long getKillerNpcId() {
        return killerNpcId;
    }

    public @Nullable PvpKillType getPvpKillType() {
        return pvpKillType;
    }

    public @Nullable PvpKillContext getPvpKillContext() {
        return pvpKillContext;
    }

    public @Nullable ActivityType getActivity() {
        return activity;
    }

    public Builder toBuilder() {
        return new Builder()
                .eventId(eventId)
                .character(character)
                .killerType(killerType)
                .killer(killer)
                .killerNpcId(killerNpcId)
                .pvpKillType(pvpKillType)
                .pvpKillContext(pvpKillContext)
                .activity(activity);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CharacterDeathEvent)) return false;
        CharacterDeathEvent that = (CharacterDeathEvent) o;
        return eventId.equals(that.eventId)
                && character.equals(that.character)
                && killerType == that.killerType
                && Objects.equals(killer, that.killer)
                && Objects.equals(killerNpcId, that.killerNpcId)
                && pvpKillType == that.pvpKillType
                && pvpKillContext == that.pvpKillContext
                && activity == that.activity;
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId, character, killerType, killer, killerNpcId, pvpKillType, pvpKillContext, activity);
    }

    @Override
    public String toString() {
        return "CharacterDeathEvent[eventId=" + eventId
                + ", character=" + character
                + ", killerType=" + killerType
                + ", killer=" + killer
                + ", killerNpcId=" + killerNpcId
                + ", pvpKillType=" + pvpKillType
                + ", pvpKillContext=" + pvpKillContext
                + ", activity=" + activity + "]";
    }

    public static final class Builder {
        private @Nullable UUID eventId;
        private @Nullable CharacterSnapshot character;
        private @Nullable KillerType killerType;
        private @Nullable CharacterSnapshot killer;
        private @Nullable Long killerNpcId;
        private @Nullable PvpKillType pvpKillType;
        private @Nullable PvpKillContext pvpKillContext;
        private @Nullable ActivityType activity;

        public Builder eventId(UUID eventId) {
            this.eventId = eventId;
            return this;
        }

        public Builder character(CharacterSnapshot character) {
            this.character = character;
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

        public Builder killerNpcId(@Nullable Long killerNpcId) {
            this.killerNpcId = killerNpcId;
            return this;
        }

        public Builder pvpKillType(@Nullable PvpKillType pvpKillType) {
            this.pvpKillType = pvpKillType;
            return this;
        }

        public Builder pvpKillContext(@Nullable PvpKillContext pvpKillContext) {
            this.pvpKillContext = pvpKillContext;
            return this;
        }

        public Builder activity(@Nullable ActivityType activity) {
            this.activity = activity;
            return this;
        }

        public CharacterDeathEvent build() {
            return new CharacterDeathEvent(
                    eventId, character, killerType, killer, killerNpcId, pvpKillType, pvpKillContext, activity);
        }
    }
}
