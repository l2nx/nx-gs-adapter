package app.l2nx.gs.adapter.api.kafka.sync.db.character;

import app.l2nx.gs.adapter.api.kafka.sync.db.character.model.AutoHuntSettings;
import app.l2nx.gs.adapter.api.kafka.sync.db.character.model.AutoHuntZoneCenter;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * A character's complete auto hunt state. A consumer replaces the stored state with it as a whole, so a {@code null}
 * concept in a newer row means the server dropped it. The producer sends no {@code DELETED} for this entity.
 */
public final class AutoHuntDbDto {

    public static final String ENTITY_NAME = "autohunt";

    private final long characterId;
    private final boolean active;
    private final AutoHuntSettings settings;
    private final @Nullable AutoHuntZoneCenter zoneCenter;

    public AutoHuntDbDto(
            long characterId, boolean active, AutoHuntSettings settings, @Nullable AutoHuntZoneCenter zoneCenter) {
        this.characterId = characterId;
        this.active = active;
        this.settings = Objects.requireNonNull(settings, "settings");
        this.zoneCenter = zoneCenter;
    }

    public long getCharacterId() {
        return characterId;
    }

    public boolean isActive() {
        return active;
    }

    public AutoHuntSettings getSettings() {
        return settings;
    }

    /** {@code null} when the game does not tell the centre. */
    public @Nullable AutoHuntZoneCenter getZoneCenter() {
        return zoneCenter;
    }

    public Builder toBuilder() {
        return new Builder()
                .characterId(characterId)
                .active(active)
                .settings(settings)
                .zoneCenter(zoneCenter);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AutoHuntDbDto)) return false;
        AutoHuntDbDto that = (AutoHuntDbDto) o;
        return characterId == that.characterId
                && active == that.active
                && Objects.equals(settings, that.settings)
                && Objects.equals(zoneCenter, that.zoneCenter);
    }

    @Override
    public int hashCode() {
        return Objects.hash(characterId, active, settings, zoneCenter);
    }

    @Override
    public String toString() {
        return "AutoHuntDbDto[characterId=" + characterId
                + ", active=" + active
                + ", settings=" + settings
                + ", zoneCenter=" + zoneCenter + "]";
    }

    public static final class Builder {
        private long characterId;
        private boolean active;
        private @Nullable AutoHuntSettings settings;
        private @Nullable AutoHuntZoneCenter zoneCenter;

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder active(boolean active) {
            this.active = active;
            return this;
        }

        public Builder settings(@Nullable AutoHuntSettings settings) {
            this.settings = settings;
            return this;
        }

        public Builder zoneCenter(@Nullable AutoHuntZoneCenter zoneCenter) {
            this.zoneCenter = zoneCenter;
            return this;
        }

        public AutoHuntDbDto build() {
            return new AutoHuntDbDto(characterId, active, settings, zoneCenter);
        }
    }
}
