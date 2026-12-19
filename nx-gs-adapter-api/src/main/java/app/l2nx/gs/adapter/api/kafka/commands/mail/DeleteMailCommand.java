package app.l2nx.gs.adapter.api.kafka.commands.mail;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import app.l2nx.gs.adapter.api.kafka.events.mail.model.MailDeletionSide;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Removes a mail without attachments from one side's mailbox. Changes only a flag, so no idempotency key or deadline: a
 * mail this side already deleted answers {@code OK}. Attachments are {@code MAIL_HAS_ATTACHMENTS}. Refusals carry
 * {@link MailRefusal#REASON}. Gson bypasses the constructor, so the handler re-validates.
 */
public final class DeleteMailCommand implements OwnerVerified, NxCommand<Void> {

    private final long characterId;
    private final MailRef mail;
    private final MailDeletionSide side;
    private final CommandInitiator initiator;

    public DeleteMailCommand(long characterId, MailRef mail, MailDeletionSide side, CommandInitiator initiator) {
        if (characterId <= 0) {
            throw new IllegalArgumentException("characterId must be positive (got " + characterId + ")");
        }
        this.characterId = characterId;
        this.mail = Objects.requireNonNull(mail, "mail");
        this.side = Objects.requireNonNull(side, "side");
        this.initiator = Objects.requireNonNull(initiator, "initiator");
    }

    public long getCharacterId() {
        return characterId;
    }

    public MailRef getMail() {
        return mail;
    }

    /** Whose copy goes; in a returned mail the character is always the {@code RECEIVER}. */
    public MailDeletionSide getSide() {
        return side;
    }

    @Override
    public CommandInitiator getInitiator() {
        return initiator;
    }

    /**
     * Always {@code false} and no field of the payload: the command moves no item, so there is no lock to relax.
     * Present because {@link OwnerVerified} is what makes the command owner-scoped.
     */
    @Override
    public boolean isOwnerVerified() {
        return false;
    }

    public Builder toBuilder() {
        return new Builder().characterId(characterId).mail(mail).side(side).initiator(initiator);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DeleteMailCommand)) return false;
        DeleteMailCommand that = (DeleteMailCommand) o;
        return characterId == that.characterId
                && Objects.equals(mail, that.mail)
                && side == that.side
                && Objects.equals(initiator, that.initiator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(characterId, mail, side, initiator);
    }

    @Override
    public String toString() {
        return "DeleteMailCommand[characterId=" + characterId + ", mail=" + mail + ", side=" + side + ", initiator="
                + initiator + "]";
    }

    public static final class Builder {
        private long characterId;
        private @Nullable MailRef mail;
        private @Nullable MailDeletionSide side;
        private @Nullable CommandInitiator initiator;

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder mail(@Nullable MailRef mail) {
            this.mail = mail;
            return this;
        }

        public Builder side(@Nullable MailDeletionSide side) {
            this.side = side;
            return this;
        }

        public Builder initiator(@Nullable CommandInitiator initiator) {
            this.initiator = initiator;
            return this;
        }

        public DeleteMailCommand build() {
            return new DeleteMailCommand(characterId, mail, side, initiator);
        }
    }
}
