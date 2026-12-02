package app.l2nx.gs.adapter.api.kafka.sync.gd.skill;

import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassRef;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * One gear-score contribution a skill grants. {@link #getClassIds() classIds} restricts it to the listed class nodes (token + tier); {@code null} means every class.
 */
public final class GearScoreContribution {

    private final String kind;
    private final int value;
    private final @Nullable List<CharacterClassRef> classIds;

    public GearScoreContribution(String kind, int value, @Nullable List<CharacterClassRef> classIds) {
        this.kind = Objects.requireNonNull(kind, "GearScoreContribution.kind is required");
        this.value = value;
        this.classIds =
                classIds == null ? null : Collections.unmodifiableList(new ArrayList<CharacterClassRef>(classIds));
    }

    /** {@code OWNED} (flat), {@code PER_LEVEL} (times skill level) or {@code ENCHANT} (times enchant step). */
    public String getKind() {
        return kind;
    }

    public int getValue() {
        return value;
    }

    public @Nullable List<CharacterClassRef> getClassIds() {
        return classIds;
    }

    public Builder toBuilder() {
        return new Builder().kind(kind).value(value).classIds(classIds);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof GearScoreContribution)) return false;
        GearScoreContribution that = (GearScoreContribution) o;
        return value == that.value && kind.equals(that.kind) && Objects.equals(classIds, that.classIds);
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind, value, classIds);
    }

    @Override
    public String toString() {
        return "GearScoreContribution[kind=" + kind + ", value=" + value + ", classIds=" + classIds + "]";
    }

    public static final class Builder {
        private @Nullable String kind;
        private int value;
        private @Nullable List<CharacterClassRef> classIds;

        public Builder kind(String kind) {
            this.kind = kind;
            return this;
        }

        public Builder value(int value) {
            this.value = value;
            return this;
        }

        public Builder classIds(@Nullable List<CharacterClassRef> classIds) {
            this.classIds = classIds;
            return this;
        }

        public GearScoreContribution build() {
            return new GearScoreContribution(kind, value, classIds);
        }
    }
}
