package app.l2nx.gs.adapter.api.kafka.sync.db.clan;

import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassRef;
import app.l2nx.gs.adapter.api.domain.clan.ClanSubunitType;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Keyed by {@code characterId}; {@code characterName} is the display name at read time. {@code level} and
 * {@code characterClass} are {@code null} when the source also runs character sync, which owns them; {@code null}
 * means unknown, never "erase".
 */
public final class ClanMemberDbDto {

    private final long characterId;
    private final String characterName;
    private final @Nullable Integer level;
    private final @Nullable CharacterClassRef characterClass;
    private final ClanSubunitType subunit;

    public ClanMemberDbDto(
            long characterId,
            String characterName,
            @Nullable Integer level,
            @Nullable CharacterClassRef characterClass,
            ClanSubunitType subunit) {
        if (characterId <= 0L) {
            throw new IllegalArgumentException("ClanMemberDbDto.characterId must be positive, got " + characterId);
        }
        if (characterName == null || characterName.trim().isEmpty()) {
            throw new IllegalArgumentException("ClanMemberDbDto.characterName is required");
        }
        if (subunit == null) {
            throw new IllegalArgumentException("ClanMemberDbDto.subunit is required");
        }
        this.characterId = characterId;
        this.characterName = characterName;
        this.level = level;
        this.characterClass = characterClass;
        this.subunit = subunit;
    }

    public long getCharacterId() {
        return characterId;
    }

    public String getCharacterName() {
        return characterName;
    }

    public @Nullable Integer getLevel() {
        return level;
    }

    public @Nullable CharacterClassRef getCharacterClass() {
        return characterClass;
    }

    /** {@link ClanSubunitType#MAIN} means the clan itself. */
    public ClanSubunitType getSubunit() {
        return subunit;
    }

    public Builder toBuilder() {
        return new Builder()
                .characterId(characterId)
                .characterName(characterName)
                .level(level)
                .characterClass(characterClass)
                .subunit(subunit);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ClanMemberDbDto)) return false;
        ClanMemberDbDto that = (ClanMemberDbDto) o;
        return characterId == that.characterId
                && characterName.equals(that.characterName)
                && Objects.equals(level, that.level)
                && Objects.equals(characterClass, that.characterClass)
                && subunit == that.subunit;
    }

    @Override
    public int hashCode() {
        return Objects.hash(characterId, characterName, level, characterClass, subunit);
    }

    @Override
    public String toString() {
        return "ClanMemberDbDto[characterId=" + characterId
                + ", characterName=" + characterName
                + ", level=" + level
                + ", characterClass=" + characterClass
                + ", subunit=" + subunit + "]";
    }

    public static final class Builder {
        private long characterId;
        private @Nullable String characterName;
        private @Nullable Integer level;
        private @Nullable CharacterClassRef characterClass;
        private @Nullable ClanSubunitType subunit;

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder characterName(@Nullable String characterName) {
            this.characterName = characterName;
            return this;
        }

        public Builder level(@Nullable Integer level) {
            this.level = level;
            return this;
        }

        public Builder characterClass(@Nullable CharacterClassRef characterClass) {
            this.characterClass = characterClass;
            return this;
        }

        public Builder subunit(@Nullable ClanSubunitType subunit) {
            this.subunit = subunit;
            return this;
        }

        public ClanMemberDbDto build() {
            return new ClanMemberDbDto(characterId, characterName, level, characterClass, subunit);
        }
    }
}
