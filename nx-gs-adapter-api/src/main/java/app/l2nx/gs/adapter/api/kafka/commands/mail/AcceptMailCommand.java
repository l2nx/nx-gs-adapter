package app.l2nx.gs.adapter.api.kafka.commands.mail;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Takes the attachments of a received mail and pays its cash on delivery; all-or-nothing, idempotent per
 * {@code idempotencyKey}. Refusals carry {@link MailRefusal#REASON}. Gson bypasses the constructor, so the handler
 * re-validates.
 */
public final class AcceptMailCommand implements OwnerVerified, NxCommand<AcceptMailResult> {

    private final long characterId;
    private final MailRef mail;
    private final @Nullable Long codAdena;
    private final @Nullable Fee acceptedGameFee;
    private final boolean ownerVerified;
    private final Instant deadline;
    private final UUID idempotencyKey;
    private final CommandInitiator initiator;

    public AcceptMailCommand(
            long characterId,
            MailRef mail,
            @Nullable Long codAdena,
            @Nullable Fee acceptedGameFee,
            boolean ownerVerified,
            Instant deadline,
            UUID idempotencyKey,
            CommandInitiator initiator) {
        if (characterId <= 0) {
            throw new IllegalArgumentException("characterId must be positive (got " + characterId + ")");
        }
        if (codAdena != null && codAdena <= 0) {
            throw new IllegalArgumentException("codAdena must be positive when present (got " + codAdena + ")");
        }
        this.characterId = characterId;
        this.mail = Objects.requireNonNull(mail, "mail");
        this.codAdena = codAdena;
        this.acceptedGameFee = acceptedGameFee;
        this.ownerVerified = ownerVerified;
        this.deadline = Objects.requireNonNull(deadline, "deadline");
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        this.initiator = Objects.requireNonNull(initiator, "initiator");
    }

    /** The receiver: items and adena move to and from this character; it need not be online. */
    public long getCharacterId() {
        return characterId;
    }

    public MailRef getMail() {
        return mail;
    }

    /**
     * The cash on delivery the player agreed to pay, {@code null} = none; a mail that asks another amount is
     * {@code COD_CHANGED}, refused before any packet.
     */
    public @Nullable Long getCodAdena() {
        return codAdena;
    }

    /**
     * Largest receive fee the player agreed to pay, {@code null} = no consent; a higher one is {@code
     * GAME_FEE_REQUIRED}. The game charges its own fee, never this amount.
     */
    public @Nullable Fee getAcceptedGameFee() {
        return acceptedGameFee;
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
                .codAdena(codAdena)
                .acceptedGameFee(acceptedGameFee)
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
        if (!(o instanceof AcceptMailCommand)) return false;
        AcceptMailCommand that = (AcceptMailCommand) o;
        return characterId == that.characterId
                && ownerVerified == that.ownerVerified
                && Objects.equals(mail, that.mail)
                && Objects.equals(codAdena, that.codAdena)
                && Objects.equals(acceptedGameFee, that.acceptedGameFee)
                && Objects.equals(deadline, that.deadline)
                && Objects.equals(idempotencyKey, that.idempotencyKey)
                && Objects.equals(initiator, that.initiator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                characterId, mail, codAdena, acceptedGameFee, ownerVerified, deadline, idempotencyKey, initiator);
    }

    @Override
    public String toString() {
        return "AcceptMailCommand[characterId=" + characterId + ", mail=" + mail + ", codAdena=" + codAdena
                + ", acceptedGameFee=" + acceptedGameFee + ", ownerVerified=" + ownerVerified + ", deadline=" + deadline
                + ", idempotencyKey=" + idempotencyKey + ", initiator=" + initiator + "]";
    }

    public static final class Builder {
        private long characterId;
        private @Nullable MailRef mail;
        private @Nullable Long codAdena;
        private @Nullable Fee acceptedGameFee;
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

        public Builder codAdena(@Nullable Long codAdena) {
            this.codAdena = codAdena;
            return this;
        }

        public Builder acceptedGameFee(@Nullable Fee acceptedGameFee) {
            this.acceptedGameFee = acceptedGameFee;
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

        public AcceptMailCommand build() {
            return new AcceptMailCommand(
                    characterId, mail, codAdena, acceptedGameFee, ownerVerified, deadline, idempotencyKey, initiator);
        }
    }
}
