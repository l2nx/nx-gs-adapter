package app.l2nx.gs.adapter.api.kafka.commands.mail;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * The receiver sends a mail back to its sender with the attachments; idempotent per {@code idempotencyKey}. A system
 * mail or one without attachments is {@code MAIL_NOT_RETURNABLE}, decided before any packet. Refusals carry {@link
 * MailRefusal#REASON}. Gson bypasses the constructor, so the handler re-validates.
 */
public final class ReturnMailCommand implements OwnerVerified, NxCommand<Void> {

    private final long characterId;
    private final MailRef mail;
    private final boolean ownerVerified;
    private final Instant deadline;
    private final UUID idempotencyKey;
    private final CommandInitiator initiator;

    public ReturnMailCommand(
            long characterId,
            MailRef mail,
            boolean ownerVerified,
            Instant deadline,
            UUID idempotencyKey,
            CommandInitiator initiator) {
        if (characterId <= 0) {
            throw new IllegalArgumentException("characterId must be positive (got " + characterId + ")");
        }
        this.characterId = characterId;
        this.mail = Objects.requireNonNull(mail, "mail");
        this.ownerVerified = ownerVerified;
        this.deadline = Objects.requireNonNull(deadline, "deadline");
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        this.initiator = Objects.requireNonNull(initiator, "initiator");
    }

    public long getCharacterId() {
        return characterId;
    }

    public MailRef getMail() {
        return mail;
    }

    /** {@code true} relaxes only the device-bound item lock. */
    @Override
    public boolean isOwnerVerified() {
        return ownerVerified;
    }

    /**
     * Checked only before the host acts: past it the host refuses with {@code COMMAND_EXPIRED}; once the packet may
     * have been sent the real outcome is answered even past the deadline.
     */
    public Instant getDeadline() {
        return deadline;
    }

    /** Stable across retries, unlike {@code correlationId} (one attempt); the host deduplicates and replays by it. */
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
                .mail(mail)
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
        if (!(o instanceof ReturnMailCommand)) return false;
        ReturnMailCommand that = (ReturnMailCommand) o;
        return characterId == that.characterId
                && ownerVerified == that.ownerVerified
                && Objects.equals(mail, that.mail)
                && Objects.equals(deadline, that.deadline)
                && Objects.equals(idempotencyKey, that.idempotencyKey)
                && Objects.equals(initiator, that.initiator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(characterId, mail, ownerVerified, deadline, idempotencyKey, initiator);
    }

    @Override
    public String toString() {
        return "ReturnMailCommand[characterId=" + characterId + ", mail=" + mail + ", ownerVerified=" + ownerVerified
                + ", deadline=" + deadline + ", idempotencyKey=" + idempotencyKey + ", initiator=" + initiator + "]";
    }

    public static final class Builder {
        private long characterId;
        private @Nullable MailRef mail;
        private boolean ownerVerified;
        private @Nullable Instant deadline;
        private @Nullable UUID idempotencyKey;
        private @Nullable CommandInitiator initiator;

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder mail(@Nullable MailRef mail) {
            this.mail = mail;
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

        public ReturnMailCommand build() {
            return new ReturnMailCommand(characterId, mail, ownerVerified, deadline, idempotencyKey, initiator);
        }
    }
}
