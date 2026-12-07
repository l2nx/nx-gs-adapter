package app.l2nx.gs.adapter.api.kafka.sync.db.clan;

import app.l2nx.gs.adapter.api.domain.clan.ClanSubunitType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * One clan with its whole composition; membership travels only here. A {@code null} list means the source does not
 * sync it, an empty one that there is none; {@code crest} is PNG bytes.
 *
 * <p>{@code membersComplete = true}: {@code members} replaces the stored ones and {@code leftCharacterIds} is
 * {@code null}. {@code false}: upsert {@code members}, remove only {@code leftCharacterIds}.</p>
 */
public final class ClanDbDto {

    private final long id;
    private final String name;
    private final int level;
    private final @Nullable Long leaderCharacterId;
    private final @Nullable Long allianceId;
    private final @Nullable Integer reputation;
    private final byte @Nullable [] crest;
    private final @Nullable List<ClanSkillDbDto> skills;
    private final @Nullable List<ClanSubunitDbDto> subunits;
    private final @Nullable List<ClanMemberDbDto> members;
    private final boolean membersComplete;
    private final @Nullable List<Long> leftCharacterIds;

    public ClanDbDto(
            long id,
            String name,
            int level,
            @Nullable Long leaderCharacterId,
            @Nullable Long allianceId,
            @Nullable Integer reputation,
            byte @Nullable [] crest,
            @Nullable List<ClanSkillDbDto> skills,
            @Nullable List<ClanSubunitDbDto> subunits,
            @Nullable List<ClanMemberDbDto> members,
            boolean membersComplete,
            @Nullable List<Long> leftCharacterIds) {
        this.id = id;
        this.name = Objects.requireNonNull(name, "ClanDbDto.name is required");
        if (name.trim().isEmpty()) {
            throw new IllegalArgumentException("ClanDbDto.name must not be blank");
        }
        this.level = level;
        this.leaderCharacterId = leaderCharacterId;
        this.allianceId = allianceId;
        this.reputation = reputation;
        this.crest = crest;
        this.skills = freeze(skills);
        this.subunits = freeze(subunits);
        this.members = freeze(members);
        this.membersComplete = membersComplete;
        this.leftCharacterIds = freeze(leftCharacterIds);
        if (this.subunits != null) {
            for (ClanSubunitDbDto subunit : this.subunits) {
                if (subunit.getType() == ClanSubunitType.MAIN) {
                    throw new IllegalArgumentException("ClanDbDto.subunits never lists MAIN");
                }
            }
        }
        if (membersComplete && this.leftCharacterIds != null) {
            throw new IllegalArgumentException("ClanDbDto.leftCharacterIds must be null when membersComplete");
        }
    }

    private static <T> @Nullable List<T> freeze(@Nullable List<T> src) {
        return src == null ? null : Collections.unmodifiableList(new ArrayList<T>(src));
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getLevel() {
        return level;
    }

    public @Nullable Long getLeaderCharacterId() {
        return leaderCharacterId;
    }

    public @Nullable Long getAllianceId() {
        return allianceId;
    }

    public @Nullable Integer getReputation() {
        return reputation;
    }

    public byte @Nullable [] getCrest() {
        return crest;
    }

    public @Nullable List<ClanSkillDbDto> getSkills() {
        return skills;
    }

    public @Nullable List<ClanSubunitDbDto> getSubunits() {
        return subunits;
    }

    public @Nullable List<ClanMemberDbDto> getMembers() {
        return members;
    }

    public boolean isMembersComplete() {
        return membersComplete;
    }

    public @Nullable List<Long> getLeftCharacterIds() {
        return leftCharacterIds;
    }

    public Builder toBuilder() {
        return new Builder()
                .id(id)
                .name(name)
                .level(level)
                .leaderCharacterId(leaderCharacterId)
                .allianceId(allianceId)
                .reputation(reputation)
                .crest(crest)
                .skills(skills)
                .subunits(subunits)
                .members(members)
                .membersComplete(membersComplete)
                .leftCharacterIds(leftCharacterIds);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ClanDbDto)) return false;
        ClanDbDto that = (ClanDbDto) o;
        return id == that.id
                && level == that.level
                && membersComplete == that.membersComplete
                && name.equals(that.name)
                && Objects.equals(leaderCharacterId, that.leaderCharacterId)
                && Objects.equals(allianceId, that.allianceId)
                && Objects.equals(reputation, that.reputation)
                && Arrays.equals(crest, that.crest)
                && Objects.equals(skills, that.skills)
                && Objects.equals(subunits, that.subunits)
                && Objects.equals(members, that.members)
                && Objects.equals(leftCharacterIds, that.leftCharacterIds);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(
                id,
                name,
                level,
                leaderCharacterId,
                allianceId,
                reputation,
                skills,
                subunits,
                members,
                membersComplete,
                leftCharacterIds);
        result = 31 * result + Arrays.hashCode(crest);
        return result;
    }

    @Override
    public String toString() {
        return "ClanDbDto[id=" + id
                + ", name=" + name
                + ", level=" + level
                + ", leaderCharacterId=" + leaderCharacterId
                + ", allianceId=" + allianceId
                + ", reputation=" + reputation
                + ", crest=" + (crest == null ? "null" : "byte[" + crest.length + "]")
                + ", skills=" + skills
                + ", subunits=" + subunits
                + ", members=" + members
                + ", membersComplete=" + membersComplete
                + ", leftCharacterIds=" + leftCharacterIds + "]";
    }

    public static final class Builder {
        private long id;
        private @Nullable String name;
        private int level;
        private @Nullable Long leaderCharacterId;
        private @Nullable Long allianceId;
        private @Nullable Integer reputation;
        private byte @Nullable [] crest;
        private @Nullable List<ClanSkillDbDto> skills;
        private @Nullable List<ClanSubunitDbDto> subunits;
        private @Nullable List<ClanMemberDbDto> members;
        private boolean membersComplete;
        private @Nullable List<Long> leftCharacterIds;

        public Builder id(long id) {
            this.id = id;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder level(int level) {
            this.level = level;
            return this;
        }

        public Builder leaderCharacterId(@Nullable Long leaderCharacterId) {
            this.leaderCharacterId = leaderCharacterId;
            return this;
        }

        public Builder allianceId(@Nullable Long allianceId) {
            this.allianceId = allianceId;
            return this;
        }

        public Builder reputation(@Nullable Integer reputation) {
            this.reputation = reputation;
            return this;
        }

        public Builder crest(byte @Nullable [] crest) {
            this.crest = crest;
            return this;
        }

        public Builder skills(@Nullable List<ClanSkillDbDto> skills) {
            this.skills = skills;
            return this;
        }

        public Builder subunits(@Nullable List<ClanSubunitDbDto> subunits) {
            this.subunits = subunits;
            return this;
        }

        public Builder members(@Nullable List<ClanMemberDbDto> members) {
            this.members = members;
            return this;
        }

        public Builder membersComplete(boolean membersComplete) {
            this.membersComplete = membersComplete;
            return this;
        }

        public Builder leftCharacterIds(@Nullable List<Long> leftCharacterIds) {
            this.leftCharacterIds = leftCharacterIds;
            return this;
        }

        public ClanDbDto build() {
            return new ClanDbDto(
                    id,
                    name,
                    level,
                    leaderCharacterId,
                    allianceId,
                    reputation,
                    crest,
                    skills,
                    subunits,
                    members,
                    membersComplete,
                    leftCharacterIds);
        }
    }
}
