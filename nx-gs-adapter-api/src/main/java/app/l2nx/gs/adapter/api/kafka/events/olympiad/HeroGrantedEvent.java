package app.l2nx.gs.adapter.api.kafka.events.olympiad;

import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassRef;
import java.util.*;
import org.jspecify.annotations.Nullable;

/**
 * Character crowned hero at the end of an Olympiad cycle; one event per hero, on the {@code olympiad} family topic.
 * <p>Partitioned by {@link #getCharacterId() characterId} (8-byte BE) like {@link OlympiadMatchResultEvent}.
 * <p>{@link #getEventId() eventId} MUST be a UUIDv7 (upper 48 bits encode the timestamp); consumers dedupe on it (at-least-once).
 * <p>Names are not carried - join on characterId / clanId via CDC. Current hero state is CDC {@code CharacterDbDto.hero}.
 * <p>{@link #getMetadata() metadata}: open map, {@code null} when absent; consumers ignore unknown keys.
 */
public final class HeroGrantedEvent {

    private final UUID eventId;
    private final long characterId;
    private final @Nullable CharacterClassRef clazz;
    private final @Nullable Long clanId;
    private final int olympiadCycle;
    private final @Nullable Map<String, String> metadata;

    public HeroGrantedEvent(
            UUID eventId,
            long characterId,
            @Nullable CharacterClassRef clazz,
            @Nullable Long clanId,
            int olympiadCycle,
            @Nullable Map<String, String> metadata) {
        this.eventId = Objects.requireNonNull(eventId, "HeroGrantedEvent.eventId is required");
        this.characterId = characterId;
        this.clazz = clazz;
        this.clanId = clanId;
        this.olympiadCycle = olympiadCycle;
        this.metadata =
                metadata == null ? null : Collections.unmodifiableMap(new LinkedHashMap<String, String>(metadata));
    }

    public UUID getEventId() {
        return eventId;
    }

    public long getCharacterId() {
        return characterId;
    }

    /** Class at the crowning, token + tier; {@code null} when the host cannot map it. */
    public @Nullable CharacterClassRef getClazz() {
        return clazz;
    }

    /** {@code null} when the character has no clan or the host could not resolve it (e.g. offline winner). */
    public @Nullable Long getClanId() {
        return clanId;
    }

    public int getOlympiadCycle() {
        return olympiadCycle;
    }

    public @Nullable Map<String, String> getMetadata() {
        return metadata;
    }

    public Builder toBuilder() {
        return new Builder()
                .eventId(eventId)
                .characterId(characterId)
                .clazz(clazz)
                .clanId(clanId)
                .olympiadCycle(olympiadCycle)
                .metadata(metadata);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof HeroGrantedEvent)) return false;
        HeroGrantedEvent that = (HeroGrantedEvent) o;
        return characterId == that.characterId
                && olympiadCycle == that.olympiadCycle
                && eventId.equals(that.eventId)
                && Objects.equals(clazz, that.clazz)
                && Objects.equals(clanId, that.clanId)
                && Objects.equals(metadata, that.metadata);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId, characterId, clazz, clanId, olympiadCycle, metadata);
    }

    @Override
    public String toString() {
        return "HeroGrantedEvent[eventId=" + eventId
                + ", characterId=" + characterId
                + ", clazz=" + clazz
                + ", clanId=" + clanId
                + ", olympiadCycle=" + olympiadCycle
                + ", metadata=" + metadata + "]";
    }

    public static final class Builder {
        private @Nullable UUID eventId;
        private long characterId;
        private @Nullable CharacterClassRef clazz;
        private @Nullable Long clanId;
        private int olympiadCycle;
        private @Nullable Map<String, String> metadata;

        public Builder eventId(UUID eventId) {
            this.eventId = eventId;
            return this;
        }

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder clazz(@Nullable CharacterClassRef clazz) {
            this.clazz = clazz;
            return this;
        }

        public Builder clanId(@Nullable Long clanId) {
            this.clanId = clanId;
            return this;
        }

        public Builder olympiadCycle(int olympiadCycle) {
            this.olympiadCycle = olympiadCycle;
            return this;
        }

        public Builder metadata(@Nullable Map<String, String> metadata) {
            this.metadata = metadata;
            return this;
        }

        public HeroGrantedEvent build() {
            return new HeroGrantedEvent(eventId, characterId, clazz, clanId, olympiadCycle, metadata);
        }
    }
}
