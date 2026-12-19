package app.l2nx.gs.adapter.api.domain.mail;

import java.time.Instant;
import java.util.Objects;

/**
 * Names one mail of a server. The server may give the id of a removed mail to a new one, whose expiry differs, so both
 * together are the identity. Gson bypasses the constructor, so a consumer re-checks a received ref.
 */
public final class MailRef {

    private final long mailId;
    private final Instant expiresAt;

    public MailRef(long mailId, Instant expiresAt) {
        if (mailId <= 0) {
            throw new IllegalArgumentException("mailId must be positive (got " + mailId + ")");
        }
        this.mailId = mailId;
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
    }

    /** The server's id of the mail; must stay the same for the whole life of the mail. */
    public long getMailId() {
        return mailId;
    }

    /** Never changes. Compare refs, not this value: a client packet carries whole seconds in a signed 32-bit field. */
    public Instant getExpiresAt() {
        return expiresAt;
    }

    private long expirySecond() {
        return Math.min(expiresAt.getEpochSecond(), Integer.MAX_VALUE);
    }

    /**
     * The only comparison of two mails: the id and the Unix second of the expiry, capped at {@link Integer#MAX_VALUE},
     * so a ref read from a packet matches the one with the real expiry after 2038.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MailRef)) return false;
        MailRef that = (MailRef) o;
        return mailId == that.mailId && expirySecond() == that.expirySecond();
    }

    @Override
    public int hashCode() {
        return Objects.hash(mailId, expirySecond());
    }

    @Override
    public String toString() {
        return "MailRef[mailId=" + mailId + ", expiresAt=" + expiresAt + "]";
    }
}
