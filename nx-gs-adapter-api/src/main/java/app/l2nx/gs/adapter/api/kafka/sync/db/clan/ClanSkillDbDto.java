package app.l2nx.gs.adapter.api.kafka.sync.db.clan;

import java.util.Objects;

public final class ClanSkillDbDto {

    private final int skillId;
    private final int level;

    public ClanSkillDbDto(int skillId, int level) {
        this.skillId = skillId;
        this.level = level;
    }

    public int getSkillId() {
        return skillId;
    }

    public int getLevel() {
        return level;
    }

    public Builder toBuilder() {
        return new Builder().skillId(skillId).level(level);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ClanSkillDbDto)) return false;
        ClanSkillDbDto that = (ClanSkillDbDto) o;
        return skillId == that.skillId && level == that.level;
    }

    @Override
    public int hashCode() {
        return Objects.hash(skillId, level);
    }

    @Override
    public String toString() {
        return "ClanSkillDbDto[skillId=" + skillId + ", level=" + level + "]";
    }

    public static final class Builder {
        private int skillId;
        private int level;

        public Builder skillId(int skillId) {
            this.skillId = skillId;
            return this;
        }

        public Builder level(int level) {
            this.level = level;
            return this;
        }

        public ClanSkillDbDto build() {
            return new ClanSkillDbDto(skillId, level);
        }
    }
}
