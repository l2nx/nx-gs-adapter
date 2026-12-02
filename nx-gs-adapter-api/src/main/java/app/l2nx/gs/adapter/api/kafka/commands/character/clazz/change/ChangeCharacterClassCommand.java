package app.l2nx.gs.adapter.api.kafka.commands.character.clazz.change;

import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassRef;
import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class ChangeCharacterClassCommand implements OwnerVerified, NxCommand<ChangeCharacterClassResult> {

    private final long characterId;
    private final CharacterClassRef clazz;
    private final boolean ownerVerified;
    private final Instant deadline;
    private final UUID idempotencyKey;
    private final CommandInitiator initiator;

    public ChangeCharacterClassCommand(
            long characterId,
            CharacterClassRef clazz,
            boolean ownerVerified,
            Instant deadline,
            UUID idempotencyKey,
            CommandInitiator initiator) {
        if (characterId <= 0) {
            throw new IllegalArgumentException("characterId must be positive (got " + characterId + ")");
        }
        this.characterId = characterId;
        this.clazz = Objects.requireNonNull(clazz, "clazz");
        this.ownerVerified = ownerVerified;
        this.deadline = Objects.requireNonNull(deadline, "deadline");
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        this.initiator = Objects.requireNonNull(initiator, "initiator");
    }

    public long getCharacterId() {
        return characterId;
    }

    /**
     * Gson reads a token this api does not know as {@code null}, in the ref or in either part; the host refuses a
     * missing one with {@code VALIDATION_FAILED}.
     */
    public CharacterClassRef getClazz() {
        return clazz;
    }

    @Override
    public boolean isOwnerVerified() {
        return ownerVerified;
    }

    public Instant getDeadline() {
        return deadline;
    }

    /**
     * Stable across retries, unlike {@code correlationId}; a retry after success gets the recorded result, not
     * {@code ALREADY_ACTIVE}.
     */
    public UUID getIdempotencyKey() {
        return idempotencyKey;
    }

    @Override
    public CommandInitiator getInitiator() {
        return initiator;
    }

    public Builder toBuilder() {
        return new Builder()
                .characterId(characterId)
                .clazz(clazz)
                .ownerVerified(ownerVerified)
                .deadline(deadline)
                .idempotencyKey(idempotencyKey)
                .initiator(initiator);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ChangeCharacterClassCommand)) return false;
        ChangeCharacterClassCommand that = (ChangeCharacterClassCommand) o;
        return characterId == that.characterId
                && ownerVerified == that.ownerVerified
                && Objects.equals(clazz, that.clazz)
                && Objects.equals(deadline, that.deadline)
                && Objects.equals(idempotencyKey, that.idempotencyKey)
                && Objects.equals(initiator, that.initiator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(characterId, clazz, ownerVerified, deadline, idempotencyKey, initiator);
    }

    @Override
    public String toString() {
        return "ChangeCharacterClassCommand[characterId=" + characterId
                + ", clazz=" + clazz
                + ", ownerVerified=" + ownerVerified
                + ", deadline=" + deadline
                + ", idempotencyKey=" + idempotencyKey + ", initiator=" + initiator + "]";
    }

    public static final class Builder {
        private long characterId;
        private CharacterClassRef clazz;
        private boolean ownerVerified;
        private Instant deadline;
        private UUID idempotencyKey;
        private CommandInitiator initiator;

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder clazz(CharacterClassRef clazz) {
            this.clazz = clazz;
            return this;
        }

        public Builder ownerVerified(boolean ownerVerified) {
            this.ownerVerified = ownerVerified;
            return this;
        }

        public Builder deadline(Instant deadline) {
            this.deadline = deadline;
            return this;
        }

        public Builder idempotencyKey(UUID idempotencyKey) {
            this.idempotencyKey = idempotencyKey;
            return this;
        }

        public Builder initiator(CommandInitiator initiator) {
            this.initiator = initiator;
            return this;
        }

        public ChangeCharacterClassCommand build() {
            return new ChangeCharacterClassCommand(
                    characterId, clazz, ownerVerified, deadline, idempotencyKey, initiator);
        }
    }
}
