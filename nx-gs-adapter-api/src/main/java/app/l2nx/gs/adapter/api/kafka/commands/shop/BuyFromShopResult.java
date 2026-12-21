package app.l2nx.gs.adapter.api.kafka.commands.shop;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.PaidLine;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ReceivedLine;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** The item rows themselves reach the platform through db-sync as usual. */
public final class BuyFromShopResult {

    private final List<PaidLine> paid;
    private final List<Fee> appFee;
    private final List<ReceivedLine> received;

    public BuyFromShopResult(List<PaidLine> paid, List<Fee> appFee, List<ReceivedLine> received) {
        this.paid = ShopArguments.freeze(paid, "paid");
        this.appFee = ShopArguments.freeze(appFee, "appFee");
        this.received = ShopArguments.freeze(received, "received");
    }

    /** The game's tax included, the app fee excluded; empty when every ingredient is only held. */
    public List<PaidLine> getPaid() {
        return paid;
    }

    /** One per item template the fee was taken in; empty when none. */
    public List<Fee> getAppFee() {
        return appFee;
    }

    /** A product with a chance appears only when it was rolled. */
    public List<ReceivedLine> getReceived() {
        return received;
    }

    public Builder toBuilder() {
        return new Builder().paid(paid).appFee(appFee).received(received);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BuyFromShopResult)) return false;
        BuyFromShopResult that = (BuyFromShopResult) o;
        return Objects.equals(paid, that.paid)
                && Objects.equals(appFee, that.appFee)
                && Objects.equals(received, that.received);
    }

    @Override
    public int hashCode() {
        return Objects.hash(paid, appFee, received);
    }

    @Override
    public String toString() {
        return "BuyFromShopResult[paid=" + paid + ", appFee=" + appFee + ", received=" + received + "]";
    }

    public static final class Builder {
        private @Nullable List<PaidLine> paid;
        private @Nullable List<Fee> appFee;
        private @Nullable List<ReceivedLine> received;

        public Builder paid(@Nullable List<PaidLine> paid) {
            this.paid = paid;
            return this;
        }

        public Builder appFee(@Nullable List<Fee> appFee) {
            this.appFee = appFee;
            return this;
        }

        public Builder received(@Nullable List<ReceivedLine> received) {
            this.received = received;
            return this;
        }

        public BuyFromShopResult build() {
            return new BuyFromShopResult(paid, appFee, received);
        }
    }
}
