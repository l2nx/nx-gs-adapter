package app.l2nx.gs.adapter.api.kafka.events.mail.model;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** A player's mail names at least one of the two fields of each party the host knows. */
public final class MailParty {

    private final @Nullable Long characterId;
    private final @Nullable String name;

    public MailParty(@Nullable Long characterId, @Nullable String name) {
        if (characterId != null && characterId <= 0) {
            throw new IllegalArgumentException("characterId must be positive when present (got " + characterId + ")");
        }
        if (name != null && name.trim().isEmpty()) {
            throw new IllegalArgumentException("name must not be blank when present");
        }
        this.characterId = characterId;
        this.name = name;
    }

    /** {@code null} = not known, or the sender of a system mail. */
    public @Nullable Long getCharacterId() {
        return characterId;
    }

    /**
     * The author a system mail was created with, {@code null} when it has none; never a placeholder the client shows.
     */
    public @Nullable String getName() {
        return name;
    }

    public Builder toBuilder() {
        return new Builder().characterId(characterId).name(name);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MailParty)) return false;
        MailParty that = (MailParty) o;
        return Objects.equals(characterId, that.characterId) && Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(characterId, name);
    }

    @Override
    public String toString() {
        return "MailParty[characterId=" + characterId + ", name=" + name + "]";
    }

    public static final class Builder {
        private @Nullable Long characterId;
        private @Nullable String name;

        public Builder characterId(@Nullable Long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder name(@Nullable String name) {
            this.name = name;
            return this;
        }

        public MailParty build() {
            return new MailParty(characterId, name);
        }
    }
}
