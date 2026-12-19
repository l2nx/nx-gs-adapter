package app.l2nx.gs.adapter.api.kafka.events.mail;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Receiver opened a mail for the first time; read time is the UUIDv7 {@code eventId}'s. Keyed by
 * {@code mail.mailId} (8-byte BE), so it shares a partition with the other mail events, in order.
 */
public final class MailReadEvent {

    private final UUID eventId;
    private final MailRef mail;

    public MailReadEvent(UUID eventId, MailRef mail) {
        this.eventId = eventId;
        this.mail = Objects.requireNonNull(mail, "mail");
    }

    public UUID getEventId() {
        return eventId;
    }

    public MailRef getMail() {
        return mail;
    }

    public Builder toBuilder() {
        return new Builder().eventId(eventId).mail(mail);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MailReadEvent)) return false;
        MailReadEvent that = (MailReadEvent) o;
        return Objects.equals(eventId, that.eventId) && Objects.equals(mail, that.mail);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId, mail);
    }

    @Override
    public String toString() {
        return "MailReadEvent[eventId=" + eventId + ", mail=" + mail + "]";
    }

    public static final class Builder {
        private @Nullable UUID eventId;
        private @Nullable MailRef mail;

        public Builder eventId(@Nullable UUID eventId) {
            this.eventId = eventId;
            return this;
        }

        public Builder mail(@Nullable MailRef mail) {
            this.mail = mail;
            return this;
        }

        public MailReadEvent build() {
            return new MailReadEvent(eventId, mail);
        }
    }
}
