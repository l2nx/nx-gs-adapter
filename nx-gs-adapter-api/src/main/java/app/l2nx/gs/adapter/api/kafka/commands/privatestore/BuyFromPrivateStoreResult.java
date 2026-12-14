package app.l2nx.gs.adapter.api.kafka.commands.privatestore;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.kafka.commands.privatestore.model.BoughtLine;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Only on OK replies. {@code paidTotalAdena = itemsTotalAdena + buyerAppFee}; the
 * seller is credited {@code itemsTotalAdena - sellerAppFee}, a {@code null} fee counting as {@code 0}. The constructor
 * enforces both and {@code sellerAppFee <= itemsTotalAdena}.
 */
public final class BuyFromPrivateStoreResult {

    private final long itemsTotalAdena;
    private final @Nullable Fee buyerAppFee;
    private final @Nullable Fee sellerAppFee;
    private final long paidTotalAdena;
    private final List<BoughtLine> bought;
    private final boolean storeClosed;
    private final long mailId;

    public BuyFromPrivateStoreResult(
            long itemsTotalAdena,
            @Nullable Fee buyerAppFee,
            @Nullable Fee sellerAppFee,
            long paidTotalAdena,
            List<BoughtLine> bought,
            boolean storeClosed,
            long mailId) {
        long buyerFeeAdena = buyerAppFee == null ? 0L : buyerAppFee.getItemTemplateCount();
        long sellerFeeAdena = sellerAppFee == null ? 0L : sellerAppFee.getItemTemplateCount();
        if (paidTotalAdena != itemsTotalAdena + buyerFeeAdena) {
            throw new IllegalArgumentException("paidTotalAdena (" + paidTotalAdena
                    + ") must equal itemsTotalAdena + buyerAppFee (" + (itemsTotalAdena + buyerFeeAdena) + ")");
        }
        if (sellerFeeAdena > itemsTotalAdena) {
            throw new IllegalArgumentException(
                    "sellerAppFee (" + sellerFeeAdena + ") must not exceed itemsTotalAdena (" + itemsTotalAdena + ")");
        }
        this.itemsTotalAdena = itemsTotalAdena;
        this.buyerAppFee = buyerAppFee;
        this.sellerAppFee = sellerAppFee;
        this.paidTotalAdena = paidTotalAdena;
        this.bought = PrivateStoreLists.freeze(bought);
        this.storeClosed = storeClosed;
        this.mailId = mailId;
    }

    public long getItemsTotalAdena() {
        return itemsTotalAdena;
    }

    /** Debited from the buyer on top of the lots, credited to nobody; {@code null} when the deal has no buyer fee. */
    public @Nullable Fee getBuyerAppFee() {
        return buyerAppFee;
    }

    /** Withheld from the seller's proceeds, not paid by the buyer; {@code null} when the store has no seller fee. */
    public @Nullable Fee getSellerAppFee() {
        return sellerAppFee;
    }

    public long getPaidTotalAdena() {
        return paidTotalAdena;
    }

    public List<BoughtLine> getBought() {
        return bought;
    }

    public boolean isStoreClosed() {
        return storeClosed;
    }

    /** Eventually consistent: the mail-read API may 404 until the asynchronous mail-ingest catches up. */
    public long getMailId() {
        return mailId;
    }

    public Builder toBuilder() {
        return new Builder()
                .itemsTotalAdena(itemsTotalAdena)
                .buyerAppFee(buyerAppFee)
                .sellerAppFee(sellerAppFee)
                .paidTotalAdena(paidTotalAdena)
                .bought(bought)
                .storeClosed(storeClosed)
                .mailId(mailId);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BuyFromPrivateStoreResult)) return false;
        BuyFromPrivateStoreResult that = (BuyFromPrivateStoreResult) o;
        return itemsTotalAdena == that.itemsTotalAdena
                && paidTotalAdena == that.paidTotalAdena
                && storeClosed == that.storeClosed
                && mailId == that.mailId
                && Objects.equals(buyerAppFee, that.buyerAppFee)
                && Objects.equals(sellerAppFee, that.sellerAppFee)
                && Objects.equals(bought, that.bought);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                itemsTotalAdena,
                buyerAppFee,
                sellerAppFee,
                paidTotalAdena,
                bought,
                Boolean.valueOf(storeClosed),
                mailId);
    }

    @Override
    public String toString() {
        return "BuyFromPrivateStoreResult[itemsTotalAdena=" + itemsTotalAdena
                + ", buyerAppFee=" + buyerAppFee
                + ", sellerAppFee=" + sellerAppFee
                + ", paidTotalAdena=" + paidTotalAdena
                + ", bought=" + bought
                + ", storeClosed=" + storeClosed
                + ", mailId=" + mailId + "]";
    }

    public static final class Builder {
        private long itemsTotalAdena;
        private @Nullable Fee buyerAppFee;
        private @Nullable Fee sellerAppFee;
        private long paidTotalAdena;
        private List<BoughtLine> bought;
        private boolean storeClosed;
        private long mailId;

        public Builder itemsTotalAdena(long itemsTotalAdena) {
            this.itemsTotalAdena = itemsTotalAdena;
            return this;
        }

        public Builder buyerAppFee(@Nullable Fee buyerAppFee) {
            this.buyerAppFee = buyerAppFee;
            return this;
        }

        public Builder sellerAppFee(@Nullable Fee sellerAppFee) {
            this.sellerAppFee = sellerAppFee;
            return this;
        }

        public Builder paidTotalAdena(long paidTotalAdena) {
            this.paidTotalAdena = paidTotalAdena;
            return this;
        }

        public Builder bought(List<BoughtLine> bought) {
            this.bought = bought;
            return this;
        }

        public Builder storeClosed(boolean storeClosed) {
            this.storeClosed = storeClosed;
            return this;
        }

        public Builder mailId(long mailId) {
            this.mailId = mailId;
            return this;
        }

        public BuyFromPrivateStoreResult build() {
            return new BuyFromPrivateStoreResult(
                    itemsTotalAdena, buyerAppFee, sellerAppFee, paidTotalAdena, bought, storeClosed, mailId);
        }
    }
}
