package app.l2nx.gs.adapter.api.kafka.commands.session;

import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.CommandProblem;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import app.l2nx.gs.adapter.api.kafka.commands.session.model.SessionCredential;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * The reply comes once the character is in the world; a refusal carries its reason under
 * {@link AppSessionRefusal#REASON} in {@link CommandProblem#getExtensions() extensions}. Gson bypasses the constructor,
 * so the handler re-validates.
 */
public final class StartSessionCommand implements OwnerVerified, NxCommand<StartSessionResult> {

    private final long characterId;
    private final @Nullable SessionCredential credential;
    private final boolean ownerVerified;
    private final Instant deadline;
    private final UUID idempotencyKey;
    private final CommandInitiator initiator;

    public StartSessionCommand(
            long characterId,
            @Nullable SessionCredential credential,
            boolean ownerVerified,
            Instant deadline,
            UUID idempotencyKey,
            CommandInitiator initiator) {
        this.characterId = characterId;
        this.credential = credential;
        this.ownerVerified = ownerVerified;
        this.deadline = Objects.requireNonNull(deadline, "deadline");
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        this.initiator = Objects.requireNonNull(initiator, "initiator");
    }

    public long getCharacterId() {
        return characterId;
    }

    /** {@code null} for an adapter that does not log in as a game client. */
    public @Nullable SessionCredential getCredential() {
        return credential;
    }

    @Override
    public boolean isOwnerVerified() {
        return ownerVerified;
    }

    /** Past this the host refuses with {@code COMMAND_EXPIRED} before touching anything; guards against Kafka backlog. */
    public Instant getDeadline() {
        return deadline;
    }

    /** Stable across retries: a repeat replays the first outcome instead of starting again. */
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
                .credential(credential)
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
        if (!(o instanceof StartSessionCommand)) return false;
        StartSessionCommand that = (StartSessionCommand) o;
        return characterId == that.characterId
                && Objects.equals(credential, that.credential)
                && ownerVerified == that.ownerVerified
                && Objects.equals(deadline, that.deadline)
                && Objects.equals(idempotencyKey, that.idempotencyKey)
                && Objects.equals(initiator, that.initiator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(characterId, credential, ownerVerified, deadline, idempotencyKey, initiator);
    }

    @Override
    public String toString() {
        return "StartSessionCommand[characterId=" + characterId
                + ", credential=" + credential
                + ", ownerVerified=" + ownerVerified
                + ", deadline=" + deadline
                + ", idempotencyKey=" + idempotencyKey + ", initiator=" + initiator + "]";
    }

    public static final class Builder {
        private long characterId;
        private @Nullable SessionCredential credential;
        private boolean ownerVerified;
        private Instant deadline;
        private UUID idempotencyKey;
        private CommandInitiator initiator;

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder credential(@Nullable SessionCredential credential) {
            this.credential = credential;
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

        public StartSessionCommand build() {
            return new StartSessionCommand(characterId, credential, ownerVerified, deadline, idempotencyKey, initiator);
        }
    }
}
