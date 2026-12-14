package app.l2nx.gs.adapter.api.kafka.commands.mail;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** Only on OK replies: the mail exists with every attachment and the fees are charged, so there is no partial shape. */
public final class SendPlayerMailResult {

    private final long mailId;
    private final @Nullable Fee gameFee;
    private final @Nullable Fee appFee;

    public SendPlayerMailResult(long mailId, @Nullable Fee gameFee, @Nullable Fee appFee) {
        this.mailId = mailId;
        this.gameFee = gameFee;
        this.appFee = appFee;
    }

    /** Eventually consistent: the mail-read API may 404 until the asynchronous mail-ingest catches up. */
    public long getMailId() {
        return mailId;
    }

    /** The game's own postage for this mail, on top of any attached adena; {@code null} when the game took none. */
    public @Nullable Fee getGameFee() {
        return gameFee;
    }

    /** The app's send fee taken with this mail; {@code null} when none was taken. */
    public @Nullable Fee getAppFee() {
        return appFee;
    }

    public Builder toBuilder() {
        return new Builder().mailId(mailId).gameFee(gameFee).appFee(appFee);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SendPlayerMailResult)) return false;
        SendPlayerMailResult that = (SendPlayerMailResult) o;
        return mailId == that.mailId && Objects.equals(gameFee, that.gameFee) && Objects.equals(appFee, that.appFee);
    }

    @Override
    public int hashCode() {
        return Objects.hash(mailId, gameFee, appFee);
    }

    @Override
    public String toString() {
        return "SendPlayerMailResult[mailId=" + mailId + ", gameFee=" + gameFee + ", appFee=" + appFee + "]";
    }

    public static final class Builder {
        private long mailId;
        private @Nullable Fee gameFee;
        private @Nullable Fee appFee;

        public Builder mailId(long mailId) {
            this.mailId = mailId;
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

        public SendPlayerMailResult build() {
            return new SendPlayerMailResult(mailId, gameFee, appFee);
        }
    }
}
