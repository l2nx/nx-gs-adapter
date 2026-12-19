package app.l2nx.gs.adapter.api.kafka.events.mail;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.events.mail.model.MailDeletionSide;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * One party deleted a mail from their view. Sender and receiver deletions are independent and may both fire, in any
 * order: a flag transition, not a status change. Keyed by {@code mail.mailId} (8-byte BE); deletion time is the
 * UUIDv7 {@code eventId}'s.
 */
public final class MailDeletedEvent {

    private final UUID eventId;
    private final MailRef mail;
    private final MailDeletionSide side;

    public MailDeletedEvent(UUID eventId, MailRef mail, MailDeletionSide side) {
        this.eventId = eventId;
        this.mail = Objects.requireNonNull(mail, "mail");
        this.side = side;
    }

    public UUID getEventId() {
        return eventId;
    }

    public MailRef getMail() {
        return mail;
    }

    public MailDeletionSide getSide() {
        return side;
    }

    public Builder toBuilder() {
        return new Builder().eventId(eventId).mail(mail).side(side);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MailDeletedEvent)) return false;
        MailDeletedEvent that = (MailDeletedEvent) o;
        return Objects.equals(eventId, that.eventId) && Objects.equals(mail, that.mail) && side == that.side;
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId, mail, side);
    }

    @Override
    public String toString() {
        return "MailDeletedEvent[eventId=" + eventId + ", mail=" + mail + ", side=" + side + "]";
    }

    public static final class Builder {
        private @Nullable UUID eventId;
        private @Nullable MailRef mail;
        private @Nullable MailDeletionSide side;

        public Builder eventId(@Nullable UUID eventId) {
            this.eventId = eventId;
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

        public MailDeletedEvent build() {
            return new MailDeletedEvent(eventId, mail, side);
        }
    }
}
