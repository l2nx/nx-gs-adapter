package app.l2nx.gs.adapter.api.kafka.commands.character.teleport;

import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import app.l2nx.gs.adapter.api.kafka.commands.character.teleport.model.TeleportDestination;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Teleports an in-world character under the game's own conditions, cost and cast; the reply comes on arrival or
 * carries a {@link TeleportRefusal#REASON}. Gson bypasses the constructor, so the host re-validates the fields.
 */
public final class TeleportCharacterCommand implements OwnerVerified, NxCommand<TeleportCharacterResult> {

    private final long characterId;
    private final TeleportDestination destination;
    private final boolean ownerVerified;
    private final Instant deadline;
    private final UUID idempotencyKey;
    private final CommandInitiator initiator;

    public TeleportCharacterCommand(
            long characterId,
            TeleportDestination destination,
            boolean ownerVerified,
            Instant deadline,
            UUID idempotencyKey,
            CommandInitiator initiator) {
        this.characterId = characterId;
        this.destination = Objects.requireNonNull(destination, "destination");
        this.ownerVerified = ownerVerified;
        this.deadline = Objects.requireNonNull(deadline, "deadline");
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        this.initiator = Objects.requireNonNull(initiator, "initiator");
    }

    public long getCharacterId() {
        return characterId;
    }

    public TeleportDestination getDestination() {
        return destination;
    }

    @Override
    public boolean isOwnerVerified() {
        return ownerVerified;
    }

    /**
     * Checked only before the host acts; once it has, it answers the real outcome even past the deadline, never
     * {@code COMMAND_EXPIRED}, since the game may already have spent the teleport item.
     */
    public Instant getDeadline() {
        return deadline;
    }

    /** Stable across retries, unlike {@code correlationId}: a retry never teleports twice or spends a second item. */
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
                .destination(destination)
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
        if (!(o instanceof TeleportCharacterCommand)) return false;
        TeleportCharacterCommand that = (TeleportCharacterCommand) o;
        return characterId == that.characterId
                && ownerVerified == that.ownerVerified
                && Objects.equals(destination, that.destination)
                && Objects.equals(deadline, that.deadline)
                && Objects.equals(idempotencyKey, that.idempotencyKey)
                && Objects.equals(initiator, that.initiator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(characterId, destination, ownerVerified, deadline, idempotencyKey, initiator);
    }

    @Override
    public String toString() {
        return "TeleportCharacterCommand[characterId=" + characterId
                + ", destination=" + destination
                + ", ownerVerified=" + ownerVerified
                + ", deadline=" + deadline
                + ", idempotencyKey=" + idempotencyKey + ", initiator=" + initiator + "]";
    }

    public static final class Builder {
        private long characterId;
        private @Nullable TeleportDestination destination;
        private boolean ownerVerified;
        private @Nullable Instant deadline;
        private @Nullable UUID idempotencyKey;
        private @Nullable CommandInitiator initiator;

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder destination(@Nullable TeleportDestination destination) {
            this.destination = destination;
            return this;
        }

        public Builder ownerVerified(boolean ownerVerified) {
            this.ownerVerified = ownerVerified;
            return this;
        }

        public Builder deadline(@Nullable Instant deadline) {
            this.deadline = deadline;
            return this;
        }

        public Builder idempotencyKey(@Nullable UUID idempotencyKey) {
            this.idempotencyKey = idempotencyKey;
            return this;
        }

        public Builder initiator(@Nullable CommandInitiator initiator) {
            this.initiator = initiator;
            return this;
        }

        public TeleportCharacterCommand build() {
            return new TeleportCharacterCommand(
                    characterId, destination, ownerVerified, deadline, idempotencyKey, initiator);
        }
    }
}
