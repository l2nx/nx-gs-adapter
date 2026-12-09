package app.l2nx.gs.adapter.api.kafka.events.npc.model;

import app.l2nx.gs.adapter.api.domain.character.CharacterSnapshot;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * One entry per character. {@code damage} is only what the game counted toward drop-protection, summons summed into the
 * owner; {@code 0} means took part without counted damage (healer, buffer, fighter outside the counting radius).
 */
public final class NpcDeathParticipant {

    private final CharacterSnapshot character;
    private final long damage;

    public NpcDeathParticipant(CharacterSnapshot character, long damage) {
        if (damage < 0L) {
            throw new IllegalArgumentException("NpcDeathParticipant.damage must not be negative, got " + damage);
        }
        this.character = Objects.requireNonNull(character, "NpcDeathParticipant.character is required");
        this.damage = damage;
    }

    public CharacterSnapshot getCharacter() {
        return character;
    }

    public long getDamage() {
        return damage;
    }

    public Builder toBuilder() {
        return new Builder().character(character).damage(damage);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof NpcDeathParticipant)) return false;
        NpcDeathParticipant that = (NpcDeathParticipant) o;
        return damage == that.damage && character.equals(that.character);
    }

    @Override
    public int hashCode() {
        return Objects.hash(character, damage);
    }

    @Override
    public String toString() {
        return "NpcDeathParticipant[character=" + character + ", damage=" + damage + "]";
    }

    public static final class Builder {
        private @Nullable CharacterSnapshot character;
        private long damage;

        public Builder character(CharacterSnapshot character) {
            this.character = character;
            return this;
        }

        public Builder damage(long damage) {
            this.damage = damage;
            return this;
        }

        public NpcDeathParticipant build() {
            return new NpcDeathParticipant(character, damage);
        }
    }
}
