package app.l2nx.gs.adapter.api.kafka.sync.gd.classtemplate;

import app.l2nx.gs.adapter.api.domain.character.CharacterRace;
import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassRef;
import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassType;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * One node of the profession tree. Identity is {@link #getClazz()} (token + tier) plus {@link #getRace()}, no numeric id;
 * {@link #getParentClazz()} is null for a base class.
 */
public final class ClassTemplate {

    private final @Nullable CharacterClassRef clazz;
    private final @Nullable CharacterClassRef parentClazz;
    private final @Nullable CharacterRace race;
    private final @Nullable CharacterClassType type;

    public ClassTemplate(
            @Nullable CharacterClassRef clazz,
            @Nullable CharacterClassRef parentClazz,
            @Nullable CharacterRace race,
            @Nullable CharacterClassType type) {
        this.clazz = clazz;
        this.parentClazz = parentClazz;
        this.race = race;
        this.type = type;
    }

    public @Nullable CharacterClassRef getClazz() {
        return clazz;
    }

    public @Nullable CharacterClassRef getParentClazz() {
        return parentClazz;
    }

    /** Null unless a branch of one profession differs by race. */
    public @Nullable CharacterRace getRace() {
        return race;
    }

    public @Nullable CharacterClassType getType() {
        return type;
    }

    public Builder toBuilder() {
        return new Builder().clazz(clazz).parentClazz(parentClazz).race(race).type(type);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ClassTemplate)) return false;
        ClassTemplate that = (ClassTemplate) o;
        return Objects.equals(clazz, that.clazz)
                && Objects.equals(parentClazz, that.parentClazz)
                && race == that.race
                && type == that.type;
    }

    @Override
    public int hashCode() {
        return Objects.hash(clazz, parentClazz, race, type);
    }

    @Override
    public String toString() {
        return "ClassTemplate[clazz=" + clazz + ", race=" + race + ", parentClazz=" + parentClazz + "]";
    }

    public static final class Builder {
        private @Nullable CharacterClassRef clazz;
        private @Nullable CharacterClassRef parentClazz;
        private @Nullable CharacterRace race;
        private @Nullable CharacterClassType type;

        public Builder clazz(@Nullable CharacterClassRef clazz) {
            this.clazz = clazz;
            return this;
        }

        public Builder parentClazz(@Nullable CharacterClassRef parentClazz) {
            this.parentClazz = parentClazz;
            return this;
        }

        public Builder race(@Nullable CharacterRace race) {
            this.race = race;
            return this;
        }

        public Builder type(@Nullable CharacterClassType type) {
            this.type = type;
            return this;
        }

        public ClassTemplate build() {
            return new ClassTemplate(clazz, parentClazz, race, type);
        }
    }
}
