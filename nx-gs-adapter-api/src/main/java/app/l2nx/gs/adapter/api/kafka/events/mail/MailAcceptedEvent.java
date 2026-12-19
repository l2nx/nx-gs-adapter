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
 * Receiver claimed mail attachments. The cash on delivery paid is the one of the paired {@link MailSentEvent}'s
 * content.
 */
public final class MailAcceptedEvent {

    private final UUID eventId;
    private final MailRef mail;
    private final @Nullable Long claimedByCharacterId;
    private final List<MailItemMovement> attachments;
    private final @Nullable Map<String, String> metadata;

    public MailAcceptedEvent(
            UUID eventId,
            MailRef mail,
            @Nullable Long claimedByCharacterId,
            @Nullable List<MailItemMovement> attachments,
            @Nullable Map<String, String> metadata) {
        this.eventId = eventId;
        this.mail = Objects.requireNonNull(mail, "mail");
        this.claimedByCharacterId = claimedByCharacterId;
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
    public @Nullable Long getClaimedByCharacterId() {
        return claimedByCharacterId;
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
                .claimedByCharacterId(claimedByCharacterId)
                .attachments(attachments)
                .metadata(metadata);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MailAcceptedEvent)) return false;
        MailAcceptedEvent that = (MailAcceptedEvent) o;
        return Objects.equals(eventId, that.eventId)
                && Objects.equals(mail, that.mail)
                && Objects.equals(claimedByCharacterId, that.claimedByCharacterId)
                && Objects.equals(attachments, that.attachments)
                && Objects.equals(metadata, that.metadata);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId, mail, claimedByCharacterId, attachments, metadata);
    }

    @Override
    public String toString() {
        return "MailAcceptedEvent[eventId=" + eventId + ", mail=" + mail + ", claimedByCharacterId="
                + claimedByCharacterId + ", attachments=" + attachments + ", metadata=" + metadata + "]";
    }

    public static final class Builder {
        private @Nullable UUID eventId;
        private @Nullable MailRef mail;
        private @Nullable Long claimedByCharacterId;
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

        public Builder claimedByCharacterId(@Nullable Long claimedByCharacterId) {
            this.claimedByCharacterId = claimedByCharacterId;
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

        public MailAcceptedEvent build() {
            return new MailAcceptedEvent(eventId, mail, claimedByCharacterId, attachments, metadata);
        }
    }
}
