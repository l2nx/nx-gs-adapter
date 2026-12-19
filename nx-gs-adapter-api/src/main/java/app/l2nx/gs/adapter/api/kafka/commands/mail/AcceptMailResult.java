package app.l2nx.gs.adapter.api.kafka.commands.mail;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.kafka.events.mail.model.MailItemMovement;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Reply payload of {@link AcceptMailCommand}, carried only on status {@code OK}; an unknown outcome is an
 * {@code INTERNAL_ERROR} with no payload, so the caller treats an accept as done only on {@code OK}.
 */
public final class AcceptMailResult {

    private final List<MailItemMovement> items;
    private final @Nullable Fee gameFee;
    private final @Nullable Fee appFee;

    public AcceptMailResult(@Nullable List<MailItemMovement> items, @Nullable Fee gameFee, @Nullable Fee appFee) {
        this.items = MailLists.freeze(items);
        this.gameFee = gameFee;
        this.appFee = appFee;
    }

    /** Non-null; empty for a mail without item attachments. */
    public List<MailItemMovement> getItems() {
        return items;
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
        return new Builder().items(items).gameFee(gameFee).appFee(appFee);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AcceptMailResult)) return false;
        AcceptMailResult that = (AcceptMailResult) o;
        return Objects.equals(items, that.items)
                && Objects.equals(gameFee, that.gameFee)
                && Objects.equals(appFee, that.appFee);
    }

    @Override
    public int hashCode() {
        return Objects.hash(items, gameFee, appFee);
    }

    @Override
    public String toString() {
        return "AcceptMailResult[items=" + items + ", gameFee=" + gameFee + ", appFee=" + appFee + "]";
    }

    public static final class Builder {
        private @Nullable List<MailItemMovement> items;
        private @Nullable Fee gameFee;
        private @Nullable Fee appFee;

        public Builder items(@Nullable List<MailItemMovement> items) {
            this.items = items;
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
            return new AcceptMailResult(items, gameFee, appFee);
        }
    }
}
