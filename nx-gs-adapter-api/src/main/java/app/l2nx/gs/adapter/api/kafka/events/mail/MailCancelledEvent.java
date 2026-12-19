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
 * Sender cancelled an outbox mail before the receiver claimed it: attachments return to the sender and the mail row
 * is deleted.
 */
public final class MailCancelledEvent {

    private final UUID eventId;
    private final MailRef mail;
    private final @Nullable Long cancelledByCharacterId;
    private final List<MailItemMovement> attachments;
    private final @Nullable Map<String, String> metadata;

    public MailCancelledEvent(
            UUID eventId,
            MailRef mail,
            @Nullable Long cancelledByCharacterId,
            @Nullable List<MailItemMovement> attachments,
            @Nullable Map<String, String> metadata) {
        this.eventId = eventId;
        this.mail = Objects.requireNonNull(mail, "mail");
        this.cancelledByCharacterId = cancelledByCharacterId;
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
    public @Nullable Long getCancelledByCharacterId() {
        return cancelledByCharacterId;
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
                .cancelledByCharacterId(cancelledByCharacterId)
                .attachments(attachments)
                .metadata(metadata);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MailCancelledEvent)) return false;
        MailCancelledEvent that = (MailCancelledEvent) o;
        return Objects.equals(eventId, that.eventId)
                && Objects.equals(mail, that.mail)
                && Objects.equals(cancelledByCharacterId, that.cancelledByCharacterId)
                && Objects.equals(attachments, that.attachments)
                && Objects.equals(metadata, that.metadata);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId, mail, cancelledByCharacterId, attachments, metadata);
    }

    @Override
    public String toString() {
        return "MailCancelledEvent[eventId=" + eventId + ", mail=" + mail + ", cancelledByCharacterId="
                + cancelledByCharacterId + ", attachments=" + attachments + ", metadata=" + metadata + "]";
    }

    public static final class Builder {
        private @Nullable UUID eventId;
        private @Nullable MailRef mail;
        private @Nullable Long cancelledByCharacterId;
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

        public Builder cancelledByCharacterId(@Nullable Long cancelledByCharacterId) {
            this.cancelledByCharacterId = cancelledByCharacterId;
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

        public MailCancelledEvent build() {
            return new MailCancelledEvent(eventId, mail, cancelledByCharacterId, attachments, metadata);
        }
    }
}
