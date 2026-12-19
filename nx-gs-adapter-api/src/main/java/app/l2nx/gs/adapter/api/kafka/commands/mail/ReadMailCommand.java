package app.l2nx.gs.adapter.api.kafka.commands.mail;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Marks one mail as read by its receiver, online or offline. Changes only a flag, so no idempotency key or deadline: an
 * already read mail answers {@code OK}. Refusals carry {@link MailRefusal#REASON}. Gson bypasses the constructor, so
 * the handler re-validates.
 */
public final class ReadMailCommand implements OwnerVerified, NxCommand<Void> {

    private final long characterId;
    private final MailRef mail;
    private final CommandInitiator initiator;

    public ReadMailCommand(long characterId, MailRef mail, CommandInitiator initiator) {
        if (characterId <= 0) {
            throw new IllegalArgumentException("characterId must be positive (got " + characterId + ")");
        }
        this.characterId = characterId;
        this.mail = Objects.requireNonNull(mail, "mail");
        this.initiator = Objects.requireNonNull(initiator, "initiator");
    }

    public long getCharacterId() {
        return characterId;
    }

    public MailRef getMail() {
        return mail;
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
        return new Builder().characterId(characterId).mail(mail).initiator(initiator);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ReadMailCommand)) return false;
        ReadMailCommand that = (ReadMailCommand) o;
        return characterId == that.characterId
                && Objects.equals(mail, that.mail)
                && Objects.equals(initiator, that.initiator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(characterId, mail, initiator);
    }

    @Override
    public String toString() {
        return "ReadMailCommand[characterId=" + characterId + ", mail=" + mail + ", initiator=" + initiator + "]";
    }

    public static final class Builder {
        private long characterId;
        private @Nullable MailRef mail;
        private @Nullable CommandInitiator initiator;

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder mail(@Nullable MailRef mail) {
            this.mail = mail;
            return this;
        }

        public Builder initiator(@Nullable CommandInitiator initiator) {
            this.initiator = initiator;
            return this;
        }

        public ReadMailCommand build() {
            return new ReadMailCommand(characterId, mail, initiator);
        }
    }
}
