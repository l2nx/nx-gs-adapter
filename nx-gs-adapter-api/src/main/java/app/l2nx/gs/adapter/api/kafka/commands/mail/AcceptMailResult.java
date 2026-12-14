package app.l2nx.gs.adapter.api.kafka.commands.mail;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.kafka.events.mail.MailItemMovement;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Reply payload of {@link AcceptMailCommand}, carried only on status {@code OK}; an unknown outcome is an
 * {@code INTERNAL_ERROR} with no payload, so the caller treats an accept as done only on {@code OK}.
 */
public final class AcceptMailResult {

    private final long mailId;
    private final List<MailItemMovement> items;
    private final long codPaidAdena;
    private final @Nullable Fee gameFee;
    private final @Nullable Fee appFee;

    public AcceptMailResult(
            long mailId,
            @Nullable List<MailItemMovement> items,
            long codPaidAdena,
            @Nullable Fee gameFee,
            @Nullable Fee appFee) {
        if (codPaidAdena < 0) {
            throw new IllegalArgumentException("codPaidAdena must be >= 0 (got " + codPaidAdena + ")");
        }
        this.mailId = mailId;
        this.items = MailLists.freeze(items);
        this.codPaidAdena = codPaidAdena;
        this.gameFee = gameFee;
        this.appFee = appFee;
    }

    public long getMailId() {
        return mailId;
    }

    /** Non-null; empty for a mail without item attachments. */
    public List<MailItemMovement> getItems() {
        return items;
    }

    /** Cash on delivery paid to the sender: a payment, not a fee. */
    public long getCodPaidAdena() {
        return codPaidAdena;
    }

    /** The game's own receive fee the host charged; {@code null} when the game took none. */
    public @Nullable Fee getGameFee() {
        return gameFee;
    }

    /** The app's accept fee taken with this accept; {@code null} when none was taken. */
    public @Nullable Fee getAppFee() {
        return appFee;
    }

    public Builder toBuilder() {
        return new Builder()
                .mailId(mailId)
                .items(items)
                .codPaidAdena(codPaidAdena)
                .gameFee(gameFee)
                .appFee(appFee);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AcceptMailResult)) return false;
        AcceptMailResult that = (AcceptMailResult) o;
        return mailId == that.mailId
                && codPaidAdena == that.codPaidAdena
                && Objects.equals(items, that.items)
                && Objects.equals(gameFee, that.gameFee)
                && Objects.equals(appFee, that.appFee);
    }

    @Override
    public int hashCode() {
        return Objects.hash(mailId, items, codPaidAdena, gameFee, appFee);
    }

    @Override
    public String toString() {
        return "AcceptMailResult[mailId=" + mailId
                + ", items=" + items
                + ", codPaidAdena=" + codPaidAdena
                + ", gameFee=" + gameFee
                + ", appFee=" + appFee + "]";
    }

    public static final class Builder {
        private long mailId;
        private @Nullable List<MailItemMovement> items;
        private long codPaidAdena;
        private @Nullable Fee gameFee;
        private @Nullable Fee appFee;

        public Builder mailId(long mailId) {
            this.mailId = mailId;
            return this;
        }

        public Builder items(@Nullable List<MailItemMovement> items) {
            this.items = items;
            return this;
        }

        public Builder codPaidAdena(long codPaidAdena) {
            this.codPaidAdena = codPaidAdena;
            return this;
        }

        public Builder gameFee(@Nullable Fee gameFee) {
            this.gameFee = gameFee;
            return this;
        }

        public Builder appFee(@Nullable Fee appFee) {
            this.appFee = appFee;
            return this;
        }

        public AcceptMailResult build() {
            return new AcceptMailResult(mailId, items, codPaidAdena, gameFee, appFee);
        }
    }
}
