package app.l2nx.gs.adapter.api.kafka.events.clan;

import app.l2nx.gs.adapter.api.domain.alliance.AllianceSnapshot;
import app.l2nx.gs.adapter.api.domain.character.CharacterSnapshot;
import app.l2nx.gs.adapter.api.domain.clan.ClanSnapshot;
import app.l2nx.gs.adapter.api.kafka.events.clan.model.ClanLogMetadataKey;
import app.l2nx.gs.adapter.api.kafka.events.clan.model.ClanLogType;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * A fact in one clan's history; a war is two events, one in each clan's log. {@code eventId} is a UUIDv7: the
 * idempotency key and the source of the occurrence time. {@code type} is a {@link ClanLogType} token kept as a string,
 * so a newer token reaches the consumer instead of failing it.
 *
 * <p>People and other clans are snapshots at event time; {@code null} means unknown. A source that cannot identify
 * {@code character} by id sends no event. Scalars ride {@code metadata} under {@link ClanLogMetadataKey} keys.</p>
 */
public final class ClanLogEvent {

    private final UUID eventId;
    private final long clanId;
    private final String type;
    private final @Nullable CharacterSnapshot character;
    private final @Nullable CharacterSnapshot actor;
    private final @Nullable ClanSnapshot opponentClan;
    private final @Nullable AllianceSnapshot alliance;
    private final @Nullable Map<String, String> metadata;

    public ClanLogEvent(
            UUID eventId,
            long clanId,
            String type,
            @Nullable CharacterSnapshot character,
            @Nullable CharacterSnapshot actor,
            @Nullable ClanSnapshot opponentClan,
            @Nullable AllianceSnapshot alliance,
            @Nullable Map<String, String> metadata) {
        if (eventId == null) {
            throw new IllegalArgumentException("ClanLogEvent.eventId is required");
        }
        if (clanId <= 0L) {
            throw new IllegalArgumentException("ClanLogEvent.clanId must be positive, got " + clanId);
        }
        if (type == null || type.trim().isEmpty()) {
            throw new IllegalArgumentException("ClanLogEvent.type is required");
        }
        this.eventId = eventId;
        this.clanId = clanId;
        this.type = type;
        this.character = character;
        this.actor = actor;
        this.opponentClan = opponentClan;
        this.alliance = alliance;
        this.metadata =
                metadata == null ? null : Collections.unmodifiableMap(new LinkedHashMap<String, String>(metadata));
    }

    public UUID getEventId() {
        return eventId;
    }

    public long getClanId() {
        return clanId;
    }

    public String getType() {
        return type;
    }

    /** Who the fact is about. */
    public @Nullable CharacterSnapshot getCharacter() {
        return character;
    }

    /** Who did it, when the source knows. */
    public @Nullable CharacterSnapshot getActor() {
        return actor;
    }

    /** The other clan of a war. */
    public @Nullable ClanSnapshot getOpponentClan() {
        return opponentClan;
    }

    /** The alliance joined or left. */
    public @Nullable AllianceSnapshot getAlliance() {
        return alliance;
    }

    public @Nullable Map<String, String> getMetadata() {
        return metadata;
    }

    public Builder toBuilder() {
        return new Builder()
                .eventId(eventId)
                .clanId(clanId)
                .type(type)
                .character(character)
                .actor(actor)
                .opponentClan(opponentClan)
                .alliance(alliance)
                .metadata(metadata);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ClanLogEvent)) return false;
        ClanLogEvent that = (ClanLogEvent) o;
        return clanId == that.clanId
                && eventId.equals(that.eventId)
                && type.equals(that.type)
                && Objects.equals(character, that.character)
                && Objects.equals(actor, that.actor)
                && Objects.equals(opponentClan, that.opponentClan)
                && Objects.equals(alliance, that.alliance)
                && Objects.equals(metadata, that.metadata);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId, clanId, type, character, actor, opponentClan, alliance, metadata);
    }

    @Override
    public String toString() {
        return "ClanLogEvent[eventId=" + eventId
                + ", clanId=" + clanId
                + ", type=" + type
                + ", character=" + character
                + ", actor=" + actor
                + ", opponentClan=" + opponentClan
                + ", alliance=" + alliance
                + ", metadata=" + metadata + "]";
    }

    public static final class Builder {
        private @Nullable UUID eventId;
        private long clanId;
        private @Nullable String type;
        private @Nullable CharacterSnapshot character;
        private @Nullable CharacterSnapshot actor;
        private @Nullable ClanSnapshot opponentClan;
        private @Nullable AllianceSnapshot alliance;
        private @Nullable Map<String, String> metadata;

        public Builder eventId(@Nullable UUID eventId) {
            this.eventId = eventId;
            return this;
        }

        public Builder clanId(long clanId) {
            this.clanId = clanId;
            return this;
        }

        public Builder type(@Nullable String type) {
            this.type = type;
            return this;
        }

        public Builder character(@Nullable CharacterSnapshot character) {
            this.character = character;
            return this;
        }

        public Builder actor(@Nullable CharacterSnapshot actor) {
            this.actor = actor;
            return this;
        }

        public Builder opponentClan(@Nullable ClanSnapshot opponentClan) {
            this.opponentClan = opponentClan;
            return this;
        }

        public Builder alliance(@Nullable AllianceSnapshot alliance) {
            this.alliance = alliance;
            return this;
        }

        public Builder metadata(@Nullable Map<String, String> metadata) {
            this.metadata = metadata;
            return this;
        }

        public ClanLogEvent build() {
            return new ClanLogEvent(eventId, clanId, type, character, actor, opponentClan, alliance, metadata);
        }
    }
}
