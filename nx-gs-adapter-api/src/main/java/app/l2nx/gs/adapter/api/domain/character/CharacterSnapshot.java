package app.l2nx.gs.adapter.api.domain.character;

import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassRef;
import app.l2nx.gs.adapter.api.domain.clan.ClanSnapshot;
import app.l2nx.gs.adapter.api.domain.command.channel.CommandChannelSnapshot;
import app.l2nx.gs.adapter.api.domain.party.PartySnapshot;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Only {@code characterId} is required: {@code null} elsewhere means unknown, never "erase" ({@code reflectionId}:
 * open world or unknown; group fields: not in one, or unknown). Leader = {@code leaderCharacterId == characterId}.
 * Gson bypasses the constructor, so a consumer re-checks what it depends on.
 */
public final class CharacterSnapshot {

    private final long characterId;
    private final @Nullable String name;
    private final @Nullable Integer level;
    private final @Nullable CharacterClassRef clazz;
    private final @Nullable Integer reputation;
    private final @Nullable Boolean pvpFlag;
    private final @Nullable Integer x;
    private final @Nullable Integer y;
    private final @Nullable Integer z;
    private final @Nullable Long reflectionId;
    private final @Nullable PartySnapshot party;
    private final @Nullable CommandChannelSnapshot commandChannel;
    private final @Nullable ClanSnapshot clan;

    public CharacterSnapshot(
            long characterId,
            @Nullable String name,
            @Nullable Integer level,
            @Nullable CharacterClassRef clazz,
            @Nullable Integer reputation,
            @Nullable Boolean pvpFlag,
            @Nullable Integer x,
            @Nullable Integer y,
            @Nullable Integer z,
            @Nullable Long reflectionId,
            @Nullable PartySnapshot party,
            @Nullable CommandChannelSnapshot commandChannel,
            @Nullable ClanSnapshot clan) {
        if (characterId <= 0L) {
            throw new IllegalArgumentException("characterId must be positive, got " + characterId);
        }
        this.characterId = characterId;
        this.name = name == null || name.trim().isEmpty() ? null : name.trim();
        this.level = level;
        this.clazz = clazz;
        this.reputation = reputation;
        this.pvpFlag = pvpFlag;
        this.x = x;
        this.y = y;
        this.z = z;
        this.reflectionId = reflectionId;
        this.party = party;
        this.commandChannel = commandChannel;
        this.clan = clan;
    }

    public long getCharacterId() {
        return characterId;
    }

    public @Nullable String getName() {
        return name;
    }

    public @Nullable Integer getLevel() {
        return level;
    }

    public @Nullable CharacterClassRef getClazz() {
        return clazz;
    }

    public @Nullable Integer getReputation() {
        return reputation;
    }

    public @Nullable Boolean getPvpFlag() {
        return pvpFlag;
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

    public @Nullable Long getReflectionId() {
        return reflectionId;
    }

    public @Nullable PartySnapshot getParty() {
        return party;
    }

    public @Nullable CommandChannelSnapshot getCommandChannel() {
        return commandChannel;
    }

    public @Nullable ClanSnapshot getClan() {
        return clan;
    }

    public Builder toBuilder() {
        return new Builder()
                .characterId(characterId)
                .name(name)
                .level(level)
                .clazz(clazz)
                .reputation(reputation)
                .pvpFlag(pvpFlag)
                .x(x)
                .y(y)
                .z(z)
                .reflectionId(reflectionId)
                .party(party)
                .commandChannel(commandChannel)
                .clan(clan);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CharacterSnapshot)) return false;
        CharacterSnapshot that = (CharacterSnapshot) o;
        return characterId == that.characterId
                && Objects.equals(name, that.name)
                && Objects.equals(level, that.level)
                && Objects.equals(clazz, that.clazz)
                && Objects.equals(reputation, that.reputation)
                && Objects.equals(pvpFlag, that.pvpFlag)
                && Objects.equals(x, that.x)
                && Objects.equals(y, that.y)
                && Objects.equals(z, that.z)
                && Objects.equals(reflectionId, that.reflectionId)
                && Objects.equals(party, that.party)
                && Objects.equals(commandChannel, that.commandChannel)
                && Objects.equals(clan, that.clan);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                characterId,
                name,
                level,
                clazz,
                reputation,
                pvpFlag,
                x,
                y,
                z,
                reflectionId,
                party,
                commandChannel,
                clan);
    }

    @Override
    public String toString() {
        return "CharacterSnapshot[characterId=" + characterId
                + ", name=" + name
                + ", level=" + level
                + ", clazz=" + clazz
                + ", reputation=" + reputation
                + ", pvpFlag=" + pvpFlag
                + ", x=" + x
                + ", y=" + y
                + ", z=" + z
                + ", reflectionId=" + reflectionId
                + ", party=" + party
                + ", commandChannel=" + commandChannel
                + ", clan=" + clan + "]";
    }

    public static final class Builder {
        private long characterId;
        private @Nullable String name;
        private @Nullable Integer level;
        private @Nullable CharacterClassRef clazz;
        private @Nullable Integer reputation;
        private @Nullable Boolean pvpFlag;
        private @Nullable Integer x;
        private @Nullable Integer y;
        private @Nullable Integer z;
        private @Nullable Long reflectionId;
        private @Nullable PartySnapshot party;
        private @Nullable CommandChannelSnapshot commandChannel;
        private @Nullable ClanSnapshot clan;

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder name(@Nullable String name) {
            this.name = name;
            return this;
        }

        public Builder level(@Nullable Integer level) {
            this.level = level;
            return this;
        }

        public Builder clazz(@Nullable CharacterClassRef clazz) {
            this.clazz = clazz;
            return this;
        }

        public Builder reputation(@Nullable Integer reputation) {
            this.reputation = reputation;
            return this;
        }

        public Builder pvpFlag(@Nullable Boolean pvpFlag) {
            this.pvpFlag = pvpFlag;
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

        public Builder reflectionId(@Nullable Long reflectionId) {
            this.reflectionId = reflectionId;
            return this;
        }

        public Builder party(@Nullable PartySnapshot party) {
            this.party = party;
            return this;
        }

        public Builder commandChannel(@Nullable CommandChannelSnapshot commandChannel) {
            this.commandChannel = commandChannel;
            return this;
        }

        public Builder clan(@Nullable ClanSnapshot clan) {
            this.clan = clan;
            return this;
        }

        public CharacterSnapshot build() {
            return new CharacterSnapshot(
                    characterId,
                    name,
                    level,
                    clazz,
                    reputation,
                    pvpFlag,
                    x,
                    y,
                    z,
                    reflectionId,
                    party,
                    commandChannel,
                    clan);
        }
    }
}
