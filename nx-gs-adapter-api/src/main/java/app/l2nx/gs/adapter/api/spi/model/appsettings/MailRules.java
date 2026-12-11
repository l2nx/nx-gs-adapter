package app.l2nx.gs.adapter.api.spi.model.appsettings;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Fees of mail sent from the app only: game-client and system mail pay none, and the game's own adena mail fee is
 * unchanged.
 */
public final class MailRules {

    private final FeeRules sendFee;
    private final FeeRules acceptFee;

    private MailRules(Builder b) {
        this.sendFee = b.sendFee.build("mail.sendFee");
        this.acceptFee = b.acceptFee.build("mail.acceptFee");
    }

    /** Fee of one mail a character sends from the app, with or without attachments. */
    public FeeRules sendFee() {
        return sendFee;
    }

    /** Fee of accepting the attachments of one mail from the app, on top of its cash on delivery. */
    public FeeRules acceptFee() {
        return acceptFee;
    }

    Builder toBuilder() {
        return new Builder(sendFee.toBuilder(), acceptFee.toBuilder());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MailRules)) return false;
        MailRules that = (MailRules) o;
        return sendFee.equals(that.sendFee) && acceptFee.equals(that.acceptFee);
    }

    @Override
    public int hashCode() {
        return Objects.hash(sendFee, acceptFee);
    }

    @Override
    public String toString() {
        return "MailRules[sendFee=" + sendFee + ", acceptFee=" + acceptFee + "]";
    }

    public static final class Builder {
        private final FeeRules.Builder sendFee;
        private final FeeRules.Builder acceptFee;

        Builder() {
            this(new FeeRules.Builder(), new FeeRules.Builder());
        }

        private Builder(FeeRules.Builder sendFee, FeeRules.Builder acceptFee) {
            this.sendFee = sendFee;
            this.acceptFee = acceptFee;
        }

        public Builder sendFee(Consumer<FeeRules.Builder> change) {
            change.accept(sendFee);
            return this;
        }

        public Builder acceptFee(Consumer<FeeRules.Builder> change) {
            change.accept(acceptFee);
            return this;
        }

        MailRules build() {
            return new MailRules(this);
        }
    }
}
