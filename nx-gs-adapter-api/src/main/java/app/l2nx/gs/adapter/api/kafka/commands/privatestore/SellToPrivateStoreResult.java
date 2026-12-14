package app.l2nx.gs.adapter.api.kafka.commands.privatestore;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.kafka.commands.privatestore.model.SoldLine;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Only on OK replies. The seller is credited
 * {@code receivedTotalAdena = itemsTotalAdena - sellerAppFee} by mail; the store owner pays
 * {@code itemsTotalAdena + buyerAppFee}; a {@code null} fee counts as {@code 0}. The constructor enforces the credit
 * and {@code sellerAppFee <= itemsTotalAdena}.
 */
public final class SellToPrivateStoreResult {

    private final long itemsTotalAdena;
    private final @Nullable Fee sellerAppFee;
    private final long receivedTotalAdena;
    private final @Nullable Fee buyerAppFee;
    private final List<SoldLine> sold;
    private final boolean storeClosed;
    private final long mailId;

    public SellToPrivateStoreResult(
            long itemsTotalAdena,
            @Nullable Fee sellerAppFee,
            long receivedTotalAdena,
            @Nullable Fee buyerAppFee,
            List<SoldLine> sold,
            boolean storeClosed,
            long mailId) {
        long sellerFeeAdena = sellerAppFee == null ? 0L : sellerAppFee.getItemTemplateCount();
        if (sellerFeeAdena > itemsTotalAdena) {
            throw new IllegalArgumentException(
                    "sellerAppFee (" + sellerFeeAdena + ") must not exceed itemsTotalAdena (" + itemsTotalAdena + ")");
        }
        if (receivedTotalAdena != itemsTotalAdena - sellerFeeAdena) {
            throw new IllegalArgumentException("receivedTotalAdena (" + receivedTotalAdena
                    + ") must equal itemsTotalAdena - sellerAppFee (" + (itemsTotalAdena - sellerFeeAdena) + ")");
        }
        this.itemsTotalAdena = itemsTotalAdena;
        this.sellerAppFee = sellerAppFee;
        this.receivedTotalAdena = receivedTotalAdena;
        this.buyerAppFee = buyerAppFee;
        this.sold = PrivateStoreLists.freeze(sold);
        this.storeClosed = storeClosed;
        this.mailId = mailId;
    }

    public long getItemsTotalAdena() {
        return itemsTotalAdena;
    }

    /** Withheld from the seller's proceeds, not paid by the store owner; {@code null} when the rate is {@code 0}. */
    public @Nullable Fee getSellerAppFee() {
        return sellerAppFee;
    }

    public long getReceivedTotalAdena() {
        return receivedTotalAdena;
    }

    /** Debited from the store owner on top of the lots; {@code null} when none, as for a store opened in game. */
    public @Nullable Fee getBuyerAppFee() {
        return buyerAppFee;
    }

    public List<SoldLine> getSold() {
        return sold;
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
                .sellerAppFee(sellerAppFee)
                .receivedTotalAdena(receivedTotalAdena)
                .buyerAppFee(buyerAppFee)
                .sold(sold)
                .storeClosed(storeClosed)
                .mailId(mailId);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SellToPrivateStoreResult)) return false;
        SellToPrivateStoreResult that = (SellToPrivateStoreResult) o;
        return itemsTotalAdena == that.itemsTotalAdena
                && receivedTotalAdena == that.receivedTotalAdena
                && storeClosed == that.storeClosed
                && mailId == that.mailId
                && Objects.equals(sellerAppFee, that.sellerAppFee)
                && Objects.equals(buyerAppFee, that.buyerAppFee)
                && Objects.equals(sold, that.sold);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                itemsTotalAdena,
                sellerAppFee,
                receivedTotalAdena,
                buyerAppFee,
                sold,
                Boolean.valueOf(storeClosed),
                mailId);
    }

    @Override
    public String toString() {
        return "SellToPrivateStoreResult[itemsTotalAdena=" + itemsTotalAdena
                + ", sellerAppFee=" + sellerAppFee
                + ", receivedTotalAdena=" + receivedTotalAdena
                + ", buyerAppFee=" + buyerAppFee
                + ", sold=" + sold
                + ", storeClosed=" + storeClosed
                + ", mailId=" + mailId + "]";
    }

    public static final class Builder {
        private long itemsTotalAdena;
        private @Nullable Fee sellerAppFee;
        private long receivedTotalAdena;
        private @Nullable Fee buyerAppFee;
        private List<SoldLine> sold;
        private boolean storeClosed;
        private long mailId;

        public Builder itemsTotalAdena(long itemsTotalAdena) {
            this.itemsTotalAdena = itemsTotalAdena;
            return this;
        }

        public Builder sellerAppFee(@Nullable Fee sellerAppFee) {
            this.sellerAppFee = sellerAppFee;
            return this;
        }

        public Builder receivedTotalAdena(long receivedTotalAdena) {
            this.receivedTotalAdena = receivedTotalAdena;
            return this;
        }

        public Builder buyerAppFee(@Nullable Fee buyerAppFee) {
            this.buyerAppFee = buyerAppFee;
            return this;
        }

        public Builder sold(List<SoldLine> sold) {
            this.sold = sold;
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

        public SellToPrivateStoreResult build() {
            return new SellToPrivateStoreResult(
                    itemsTotalAdena, sellerAppFee, receivedTotalAdena, buyerAppFee, sold, storeClosed, mailId);
        }
    }
}
