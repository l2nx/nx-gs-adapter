package app.l2nx.gs.adapter.api.kafka.sync.settings.game;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * {@code null} = the host does not know the value; an all-{@code null} group still says mail works. Sender fee per
 * mail: {@code feeAdena + feeAdenaPerAttachment * attachedLines}, each item line counted once whatever its quantity.
 */
public final class MailSettings {

    private final @Nullable Long feeAdena;
    private final @Nullable Long feeAdenaPerAttachment;
    private final @Nullable Integer maxTitleLength;
    private final @Nullable Integer maxBodyLength;
    private final @Nullable Integer maxAttachments;

    public MailSettings(
            @Nullable Long feeAdena,
            @Nullable Long feeAdenaPerAttachment,
            @Nullable Integer maxTitleLength,
            @Nullable Integer maxBodyLength,
            @Nullable Integer maxAttachments) {
        requireNotNegative(feeAdena, "feeAdena");
        requireNotNegative(feeAdenaPerAttachment, "feeAdenaPerAttachment");
        requireNotNegative(maxTitleLength, "maxTitleLength");
        requireNotNegative(maxBodyLength, "maxBodyLength");
        requireNotNegative(maxAttachments, "maxAttachments");
        this.feeAdena = feeAdena;
        this.feeAdenaPerAttachment = feeAdenaPerAttachment;
        this.maxTitleLength = maxTitleLength;
        this.maxBodyLength = maxBodyLength;
        this.maxAttachments = maxAttachments;
    }

    public @Nullable Long getFeeAdena() {
        return feeAdena;
    }

    public @Nullable Long getFeeAdenaPerAttachment() {
        return feeAdenaPerAttachment;
    }

    public @Nullable Integer getMaxTitleLength() {
        return maxTitleLength;
    }

    public @Nullable Integer getMaxBodyLength() {
        return maxBodyLength;
    }

    public @Nullable Integer getMaxAttachments() {
        return maxAttachments;
    }

    private static void requireNotNegative(@Nullable Number value, String field) {
        if (value != null && value.longValue() < 0) {
            throw new IllegalArgumentException("MailSettings." + field + " must not be negative (got " + value + ")");
        }
    }

    public Builder toBuilder() {
        return new Builder()
                .feeAdena(feeAdena)
                .feeAdenaPerAttachment(feeAdenaPerAttachment)
                .maxTitleLength(maxTitleLength)
                .maxBodyLength(maxBodyLength)
                .maxAttachments(maxAttachments);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MailSettings)) return false;
        MailSettings that = (MailSettings) o;
        return Objects.equals(feeAdena, that.feeAdena)
                && Objects.equals(feeAdenaPerAttachment, that.feeAdenaPerAttachment)
                && Objects.equals(maxTitleLength, that.maxTitleLength)
                && Objects.equals(maxBodyLength, that.maxBodyLength)
                && Objects.equals(maxAttachments, that.maxAttachments);
    }

    @Override
    public int hashCode() {
        return Objects.hash(feeAdena, feeAdenaPerAttachment, maxTitleLength, maxBodyLength, maxAttachments);
    }

    @Override
    public String toString() {
        return "MailSettings[feeAdena=" + feeAdena + ", feeAdenaPerAttachment=" + feeAdenaPerAttachment
                + ", maxTitleLength=" + maxTitleLength + ", maxBodyLength=" + maxBodyLength + ", maxAttachments="
                + maxAttachments + "]";
    }

    public static final class Builder {
        private @Nullable Long feeAdena;
        private @Nullable Long feeAdenaPerAttachment;
        private @Nullable Integer maxTitleLength;
        private @Nullable Integer maxBodyLength;
        private @Nullable Integer maxAttachments;

        public Builder feeAdena(@Nullable Long feeAdena) {
            this.feeAdena = feeAdena;
            return this;
        }

        public Builder feeAdenaPerAttachment(@Nullable Long feeAdenaPerAttachment) {
            this.feeAdenaPerAttachment = feeAdenaPerAttachment;
            return this;
        }

        public Builder maxTitleLength(@Nullable Integer maxTitleLength) {
            this.maxTitleLength = maxTitleLength;
            return this;
        }

        public Builder maxBodyLength(@Nullable Integer maxBodyLength) {
            this.maxBodyLength = maxBodyLength;
            return this;
        }

        public Builder maxAttachments(@Nullable Integer maxAttachments) {
            this.maxAttachments = maxAttachments;
            return this;
        }

        public MailSettings build() {
            return new MailSettings(feeAdena, feeAdenaPerAttachment, maxTitleLength, maxBodyLength, maxAttachments);
        }
    }
}
