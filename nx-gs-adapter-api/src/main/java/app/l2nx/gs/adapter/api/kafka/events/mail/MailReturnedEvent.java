package app.l2nx.gs.adapter.api.kafka.events.mail;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.events.mail.model.MailItemMovement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Inbox mail rejected (or auto-bounced on expiry); the bounce surfaces as its own {@link MailSentEvent}.
 * <p>{@link #getMail() mail} is the rejected mail, not the bounce.
 * <p>Consumers ignore unknown {@link #getMetadata() metadata} keys.
 */
public final class MailReturnedEvent {

    private final UUID eventId;
    private final MailRef mail;
    private final @Nullable Long returnedToSenderId;
    private final List<MailItemMovement> attachments;
    private final @Nullable Map<String, String> metadata;

    public MailReturnedEvent(
            UUID eventId,
            MailRef mail,
            @Nullable Long returnedToSenderId,
            @Nullable List<MailItemMovement> attachments,
            @Nullable Map<String, String> metadata) {
        this.eventId = eventId;
        this.mail = Objects.requireNonNull(mail, "mail");
        this.returnedToSenderId = returnedToSenderId;
        this.attachments = freezeList(attachments);
        this.metadata =
                metadata == null ? null : Collections.unmodifiableMap(new LinkedHashMap<String, String>(metadata));
    }

    public UUID getEventId() {
        return eventId;
    }

    public MailRef getMail() {
        return mail;
    }

    /** {@code null} = the host does not know the id. */
    public @Nullable Long getReturnedToSenderId() {
        return returnedToSenderId;
    }

    public List<MailItemMovement> getAttachments() {
        return attachments;
    }

    public @Nullable Map<String, String> getMetadata() {
        return metadata;
    }

    private static List<MailItemMovement> freezeList(@Nullable List<MailItemMovement> src) {
        if (src == null || src.isEmpty()) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(new ArrayList<MailItemMovement>(src));
    }

    public Builder toBuilder() {
        return new Builder()
                .eventId(eventId)
                .mail(mail)
                .returnedToSenderId(returnedToSenderId)
                .attachments(attachments)
                .metadata(metadata);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MailReturnedEvent)) return false;
        MailReturnedEvent that = (MailReturnedEvent) o;
        return Objects.equals(eventId, that.eventId)
                && Objects.equals(mail, that.mail)
                && Objects.equals(returnedToSenderId, that.returnedToSenderId)
                && Objects.equals(attachments, that.attachments)
                && Objects.equals(metadata, that.metadata);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId, mail, returnedToSenderId, attachments, metadata);
    }

    @Override
    public String toString() {
        return "MailReturnedEvent[eventId=" + eventId + ", mail=" + mail + ", returnedToSenderId=" + returnedToSenderId
                + ", attachments=" + attachments + ", metadata=" + metadata + "]";
    }

    public static final class Builder {
        private @Nullable UUID eventId;
        private @Nullable MailRef mail;
        private @Nullable Long returnedToSenderId;
        private @Nullable List<MailItemMovement> attachments;
        private @Nullable Map<String, String> metadata;

        public Builder eventId(@Nullable UUID eventId) {
            this.eventId = eventId;
            return this;
        }

        public Builder mail(@Nullable MailRef mail) {
            this.mail = mail;
            return this;
        }

        public Builder returnedToSenderId(@Nullable Long returnedToSenderId) {
            this.returnedToSenderId = returnedToSenderId;
            return this;
        }

        public Builder attachments(@Nullable List<MailItemMovement> attachments) {
            this.attachments = attachments;
            return this;
        }

        public Builder metadata(@Nullable Map<String, String> metadata) {
            this.metadata = metadata;
            return this;
        }

        public MailReturnedEvent build() {
            return new MailReturnedEvent(eventId, mail, returnedToSenderId, attachments, metadata);
        }
    }
}
