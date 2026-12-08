package app.l2nx.gs.adapter.api.kafka.sync.runtime.character.model;

import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * A skill the character itself is casting; casts of other creatures are never reported. A cast whose
 * {@link #getEndsAt()} is in the past is over; how it ended is not reported here.
 */
public final class CharacterCast {

    private final int skillId;
    private final int skillLevel;
    private final Instant startedAt;
    private final Instant endsAt;

    public CharacterCast(int skillId, int skillLevel, Instant startedAt, Instant endsAt) {
        Objects.requireNonNull(startedAt, "startedAt");
        Objects.requireNonNull(endsAt, "endsAt");
        if (skillId <= 0 || skillLevel <= 0) {
            throw new IllegalArgumentException(
                    "CharacterCast.skillId " + skillId + " and skillLevel " + skillLevel + " must be positive");
        }
        if (endsAt.isBefore(startedAt)) {
            throw new IllegalArgumentException("CharacterCast.endsAt " + endsAt + " is before startedAt " + startedAt);
        }
        this.skillId = skillId;
        this.skillLevel = skillLevel;
        this.startedAt = startedAt;
        this.endsAt = endsAt;
    }

    public int getSkillId() {
        return skillId;
    }

    /** Together with {@code skillId} keys one gd-sync skill record. */
    public int getSkillLevel() {
        return skillLevel;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    /** Completion time if nothing breaks the cast. */
    public Instant getEndsAt() {
        return endsAt;
    }

    public Builder toBuilder() {
        return new Builder()
                .skillId(skillId)
                .skillLevel(skillLevel)
                .startedAt(startedAt)
                .endsAt(endsAt);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CharacterCast)) return false;
        CharacterCast that = (CharacterCast) o;
        return skillId == that.skillId
                && skillLevel == that.skillLevel
                && Objects.equals(startedAt, that.startedAt)
                && Objects.equals(endsAt, that.endsAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(skillId, skillLevel, startedAt, endsAt);
    }

    @Override
    public String toString() {
        return "CharacterCast[skillId=" + skillId
                + ", skillLevel=" + skillLevel
                + ", startedAt=" + startedAt
                + ", endsAt=" + endsAt + "]";
    }

    public static final class Builder {
        private int skillId;
        private int skillLevel;
        private @Nullable Instant startedAt;
        private @Nullable Instant endsAt;

        public Builder skillId(int skillId) {
            this.skillId = skillId;
            return this;
        }

        public Builder skillLevel(int skillLevel) {
            this.skillLevel = skillLevel;
            return this;
        }

        public Builder startedAt(@Nullable Instant startedAt) {
            this.startedAt = startedAt;
            return this;
        }

        public Builder endsAt(@Nullable Instant endsAt) {
            this.endsAt = endsAt;
            return this;
        }

        public CharacterCast build() {
            return new CharacterCast(skillId, skillLevel, startedAt, endsAt);
        }
    }
}
