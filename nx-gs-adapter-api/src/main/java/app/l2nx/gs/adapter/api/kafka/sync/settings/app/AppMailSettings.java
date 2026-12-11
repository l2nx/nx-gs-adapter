package app.l2nx.gs.adapter.api.kafka.sync.settings.app;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Mail from the app: its fees. Not {@code MailSettings}: that is the game's own mail fee in adena of the
 * {@code gamesettings} snapshot, which these fees come on top of.
 */
public final class AppMailSettings {

    private final FeeSettings sendFee;
    private final FeeSettings acceptFee;

    public AppMailSettings(FeeSettings sendFee, FeeSettings acceptFee) {
        this.sendFee = Objects.requireNonNull(sendFee, "AppMailSettings.sendFee is required");
        this.acceptFee = Objects.requireNonNull(acceptFee, "AppMailSettings.acceptFee is required");
    }

    /** Fee of one mail a character sends from the app, with or without attachments. */
    public FeeSettings getSendFee() {
        return sendFee;
    }

    /** Fee of accepting the attachments of one mail from the app, on top of its cash on delivery. */
    public FeeSettings getAcceptFee() {
        return acceptFee;
    }

    public Builder toBuilder() {
        return new Builder().sendFee(sendFee).acceptFee(acceptFee);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AppMailSettings)) return false;
        AppMailSettings that = (AppMailSettings) o;
        return Objects.equals(sendFee, that.sendFee) && Objects.equals(acceptFee, that.acceptFee);
    }

    @Override
    public int hashCode() {
        return Objects.hash(sendFee, acceptFee);
    }

    @Override
    public String toString() {
        return "AppMailSettings[sendFee=" + sendFee + ", acceptFee=" + acceptFee + "]";
    }

    public static final class Builder {
        private @Nullable FeeSettings sendFee;
        private @Nullable FeeSettings acceptFee;

        public Builder sendFee(FeeSettings sendFee) {
            this.sendFee = sendFee;
            return this;
        }

        public Builder acceptFee(FeeSettings acceptFee) {
            this.acceptFee = acceptFee;
            return this;
        }

        public AppMailSettings build() {
            return new AppMailSettings(sendFee, acceptFee);
        }
    }
}
