package app.l2nx.gs.adapter.api.kafka.events.mail.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** What a client sees only after it opened the mail. */
public final class MailContent {

    private final @Nullable String body;
    private final List<MailItemMovement> attachments;
    private final @Nullable Long codAdena;

    public MailContent(@Nullable String body, @Nullable List<MailItemMovement> attachments, @Nullable Long codAdena) {
        if (codAdena != null && codAdena <= 0) {
            throw new IllegalArgumentException("codAdena must be positive when present (got " + codAdena + ")");
        }
        this.body = body;
        this.attachments = attachments == null
                ? Collections.<MailItemMovement>emptyList()
                : Collections.unmodifiableList(new ArrayList<MailItemMovement>(attachments));
        this.codAdena = codAdena;
    }

    /** {@code null}: the mail has no text; a host sends no empty one. */
    public @Nullable String getBody() {
        return body;
    }

    /** Non-null; empty = the mail has none. */
    public List<MailItemMovement> getAttachments() {
        return attachments;
    }

    /** Cash on delivery the receiver pays on accept; {@code null} = none. */
    public @Nullable Long getCodAdena() {
        return codAdena;
    }

    public Builder toBuilder() {
        return new Builder().body(body).attachments(attachments).codAdena(codAdena);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MailContent)) return false;
        MailContent that = (MailContent) o;
        return Objects.equals(body, that.body)
                && Objects.equals(attachments, that.attachments)
                && Objects.equals(codAdena, that.codAdena);
    }

    @Override
    public int hashCode() {
        return Objects.hash(body, attachments, codAdena);
    }

    @Override
    public String toString() {
        return "MailContent[body=" + body + ", attachments=" + attachments + ", codAdena=" + codAdena + "]";
    }

    public static final class Builder {
        private @Nullable String body;
        private @Nullable List<MailItemMovement> attachments;
        private @Nullable Long codAdena;

        public Builder body(@Nullable String body) {
            this.body = body;
            return this;
        }

        public Builder attachments(@Nullable List<MailItemMovement> attachments) {
            this.attachments = attachments;
            return this;
        }

        public Builder codAdena(@Nullable Long codAdena) {
            this.codAdena = codAdena;
            return this;
        }

        public MailContent build() {
            return new MailContent(body, attachments, codAdena);
        }
    }
}
