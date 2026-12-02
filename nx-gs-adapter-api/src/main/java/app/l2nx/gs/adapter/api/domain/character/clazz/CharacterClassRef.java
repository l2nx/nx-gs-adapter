package app.l2nx.gs.adapter.api.domain.character.clazz;

import java.util.Objects;

/**
 * One node of the profession tree: a {@link CharacterClass} at a {@link CharacterClassTier}. Both parts are required:
 * a record that may lack a class carries a {@code null} ref, never a ref with a {@code null} part.
 * Gson bypasses the constructor and reads an unknown token as {@code null}, so a Gson reader (the host) checks both
 * parts of a received ref.
 */
public final class CharacterClassRef {

    private final CharacterClass clazz;
    private final CharacterClassTier tier;

    public CharacterClassRef(CharacterClass clazz, CharacterClassTier tier) {
        this.clazz = Objects.requireNonNull(clazz, "CharacterClassRef.clazz is required");
        this.tier = Objects.requireNonNull(tier, "CharacterClassRef.tier is required");
    }

    public CharacterClass getClazz() {
        return clazz;
    }

    public CharacterClassTier getTier() {
        return tier;
    }

    public Builder toBuilder() {
        return new Builder().clazz(clazz).tier(tier);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CharacterClassRef)) return false;
        CharacterClassRef that = (CharacterClassRef) o;
        return clazz == that.clazz && tier == that.tier;
    }

    @Override
    public int hashCode() {
        return Objects.hash(clazz, tier);
    }

    @Override
    public String toString() {
        return "CharacterClassRef[clazz=" + clazz + ", tier=" + tier + "]";
    }

    public static final class Builder {
        private CharacterClass clazz;
        private CharacterClassTier tier;

        public Builder clazz(CharacterClass clazz) {
            this.clazz = clazz;
            return this;
        }

        public Builder tier(CharacterClassTier tier) {
            this.tier = tier;
            return this;
        }

        public CharacterClassRef build() {
            return new CharacterClassRef(clazz, tier);
        }
    }
}
