package app.l2nx.gs.adapter.api.kafka.commands.character.clazz.change;

import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassRef;
import java.util.Objects;

public final class ChangeCharacterClassResult {

    private final CharacterClassRef previousClass;
    private final CharacterClassRef clazz;
    private final int level;

    public ChangeCharacterClassResult(CharacterClassRef previousClass, CharacterClassRef clazz, int level) {
        this.previousClass =
                Objects.requireNonNull(previousClass, "ChangeCharacterClassResult.previousClass is required");
        this.clazz = Objects.requireNonNull(clazz, "ChangeCharacterClassResult.clazz is required");
        this.level = level;
    }

    public CharacterClassRef getPreviousClass() {
        return previousClass;
    }

    public CharacterClassRef getClazz() {
        return clazz;
    }

    public int getLevel() {
        return level;
    }

    public Builder toBuilder() {
        return new Builder().previousClass(previousClass).clazz(clazz).level(level);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ChangeCharacterClassResult)) return false;
        ChangeCharacterClassResult that = (ChangeCharacterClassResult) o;
        return level == that.level
                && Objects.equals(previousClass, that.previousClass)
                && Objects.equals(clazz, that.clazz);
    }

    @Override
    public int hashCode() {
        return Objects.hash(previousClass, clazz, level);
    }

    @Override
    public String toString() {
        return "ChangeCharacterClassResult[previousClass=" + previousClass
                + ", clazz=" + clazz
                + ", level=" + level + "]";
    }

    public static final class Builder {
        private CharacterClassRef previousClass;
        private CharacterClassRef clazz;
        private int level;

        public Builder previousClass(CharacterClassRef previousClass) {
            this.previousClass = previousClass;
            return this;
        }

        public Builder clazz(CharacterClassRef clazz) {
            this.clazz = clazz;
            return this;
        }

        public Builder level(int level) {
            this.level = level;
            return this;
        }

        public ChangeCharacterClassResult build() {
            return new ChangeCharacterClassResult(previousClass, clazz, level);
        }
    }
}
