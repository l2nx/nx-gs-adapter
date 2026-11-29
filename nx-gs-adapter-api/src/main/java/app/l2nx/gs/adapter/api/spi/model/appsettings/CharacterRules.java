package app.l2nx.gs.adapter.api.spi.model.appsettings;

import java.util.Objects;
import java.util.function.Consumer;

public final class CharacterRules {

    private final ReviveRules revive;
    private final ClassChangeRules classChange;

    private CharacterRules(Builder b) {
        this.revive = b.revive.build();
        this.classChange = b.classChange.build();
    }

    public ReviveRules revive() {
        return revive;
    }

    public ClassChangeRules classChange() {
        return classChange;
    }

    Builder toBuilder() {
        return new Builder(revive.toBuilder(), classChange.toBuilder());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CharacterRules)) return false;
        CharacterRules that = (CharacterRules) o;
        return revive.equals(that.revive) && classChange.equals(that.classChange);
    }

    @Override
    public int hashCode() {
        return Objects.hash(revive, classChange);
    }

    @Override
    public String toString() {
        return "CharacterRules[revive=" + revive + ", classChange=" + classChange + "]";
    }

    public static final class Builder {
        private final ReviveRules.Builder revive;
        private final ClassChangeRules.Builder classChange;

        Builder() {
            this(new ReviveRules.Builder(), new ClassChangeRules.Builder());
        }

        private Builder(ReviveRules.Builder revive, ClassChangeRules.Builder classChange) {
            this.revive = revive;
            this.classChange = classChange;
        }

        public Builder revive(Consumer<ReviveRules.Builder> change) {
            change.accept(revive);
            return this;
        }

        public Builder classChange(Consumer<ClassChangeRules.Builder> change) {
            change.accept(classChange);
            return this;
        }

        CharacterRules build() {
            return new CharacterRules(this);
        }
    }
}
