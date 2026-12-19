package app.l2nx.gs.adapter.api.kafka.events.mail;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.events.mail.model.MailContent;
import app.l2nx.gs.adapter.api.kafka.events.mail.model.MailParty;
import app.l2nx.gs.adapter.api.kafka.events.mail.model.MailType;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * A mail exists on the host, including the one that comes back when another is returned ({@link MailReturnedEvent}).
 * The host may send the event again for the same mail once it knows more: a consumer fills in what it did not know, and
 * notifies about or counts a mail once per server and {@link MailRef}.
 * <p>Title and body are plaintext - treat the topic as sensitive.
 * <p>Consumers ignore unknown {@link #getMetadata() metadata} keys.
 */
public final class MailSentEvent {

    private final UUID eventId;
    private final MailRef mail;
    private final @Nullable Instant sentAt;
    private final @Nullable MailType type;
    private final boolean returned;
    private final MailParty sender;
    private final MailParty receiver;
    private final @Nullable String title;
    private final @Nullable MailContent content;
    private final @Nullable Map<String, String> metadata;

    public MailSentEvent(
            UUID eventId,
            MailRef mail,
            @Nullable Instant sentAt,
            @Nullable MailType type,
            boolean returned,
            MailParty sender,
            MailParty receiver,
            @Nullable String title,
            @Nullable MailContent content,
            @Nullable Map<String, String> metadata) {
        Objects.requireNonNull(sender, "sender");
        if (returned && type != MailType.PLAYER) {
            throw new IllegalArgumentException("a returned mail must have type PLAYER (got " + type + ")");
        }
        if (type == MailType.SYSTEM && sender.getCharacterId() != null) {
            throw new IllegalArgumentException(
                    "a system mail must have no sender.characterId (got " + sender.getCharacterId() + ")");
        }
        this.eventId = eventId;
        this.mail = Objects.requireNonNull(mail, "mail");
        this.sentAt = sentAt;
        this.type = type;
        this.returned = returned;
        this.sender = sender;
        this.receiver = Objects.requireNonNull(receiver, "receiver");
        this.title = title;
        this.content = content;
        this.metadata =
                metadata == null ? null : Collections.unmodifiableMap(new LinkedHashMap<String, String>(metadata));
    }

    /** UUIDv7; a repeat about the same {@link #getMail() mail} carries a new one. */
    public UUID getEventId() {
        return eventId;
    }

    public MailRef getMail() {
        return mail;
    }

    /** {@code null} = the host saw the mail, not its sending. */
    public @Nullable Instant getSentAt() {
        return sentAt;
    }

    /** {@code null} = the host cannot tell. */
    public @Nullable MailType getType() {
        return type;
    }

    /** The mail came back to its sender; {@code false} also stands for not known. */
    public boolean isReturned() {
        return returned;
    }

    public MailParty getSender() {
        return sender;
    }

    public MailParty getReceiver() {
        return receiver;
    }

    /** {@code null}: none or not known; a host sends no empty text. */
    public @Nullable String getTitle() {
        return title;
    }

    /** {@code null} = not known yet, as for a mail a client saw only in the list. */
    public @Nullable MailContent getContent() {
        return content;
    }

    public @Nullable Map<String, String> getMetadata() {
        return metadata;
    }

    public Builder toBuilder() {
        return new Builder()
                .eventId(eventId)
                .mail(mail)
                .sentAt(sentAt)
                .type(type)
                .returned(returned)
                .sender(sender)
                .receiver(receiver)
                .title(title)
                .content(content)
                .metadata(metadata);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MailSentEvent)) return false;
        MailSentEvent that = (MailSentEvent) o;
        return returned == that.returned
                && Objects.equals(eventId, that.eventId)
                && Objects.equals(mail, that.mail)
                && Objects.equals(sentAt, that.sentAt)
                && type == that.type
                && Objects.equals(sender, that.sender)
                && Objects.equals(receiver, that.receiver)
                && Objects.equals(title, that.title)
                && Objects.equals(content, that.content)
                && Objects.equals(metadata, that.metadata);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId, mail, sentAt, type, returned, sender, receiver, title, content, metadata);
    }

    @Override
    public String toString() {
        return "MailSentEvent[eventId=" + eventId + ", mail=" + mail + ", sentAt=" + sentAt + ", type=" + type
                + ", returned=" + returned + ", sender=" + sender + ", receiver=" + receiver + ", title=" + title
                + ", content=" + content + ", metadata=" + metadata + "]";
    }

    public static final class Builder {
        private @Nullable UUID eventId;
        private @Nullable MailRef mail;
        private @Nullable Instant sentAt;
        private @Nullable MailType type;
        private boolean returned;
        private @Nullable MailParty sender;
        private @Nullable MailParty receiver;
        private @Nullable String title;
        private @Nullable MailContent content;
        private @Nullable Map<String, String> metadata;

        public Builder eventId(@Nullable UUID eventId) {
            this.eventId = eventId;
            return this;
        }

        public Builder mail(@Nullable MailRef mail) {
            this.mail = mail;
            return this;
        }

        public Builder sentAt(@Nullable Instant sentAt) {
            this.sentAt = sentAt;
            return this;
        }

        public Builder type(@Nullable MailType type) {
            this.type = type;
            return this;
        }

        public Builder returned(boolean returned) {
            this.returned = returned;
            return this;
        }

        public Builder sender(@Nullable MailParty sender) {
            this.sender = sender;
            return this;
        }

        public Builder receiver(@Nullable MailParty receiver) {
            this.receiver = receiver;
            return this;
        }

        public Builder title(@Nullable String title) {
            this.title = title;
            return this;
        }

        public Builder content(@Nullable MailContent content) {
            this.content = content;
            return this;
        }

        public Builder metadata(@Nullable Map<String, String> metadata) {
            this.metadata = metadata;
            return this;
        }

        public MailSentEvent build() {
            return new MailSentEvent(eventId, mail, sentAt, type, returned, sender, receiver, title, content, metadata);
        }
    }
}
