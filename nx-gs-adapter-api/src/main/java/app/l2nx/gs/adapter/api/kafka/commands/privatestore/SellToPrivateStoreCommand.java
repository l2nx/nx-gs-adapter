package app.l2nx.gs.adapter.api.kafka.commands.privatestore;

import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import app.l2nx.gs.adapter.api.kafka.commands.privatestore.model.SellLine;
import app.l2nx.gs.adapter.api.kafka.events.privatestore.model.PrivateStoreMetadata;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Remote sale into another character's open buy-store, the mirror of {@link BuyFromPrivateStoreCommand}.
 * All-or-nothing: every line must match a store line by item template and exact price, or nothing is charged or moved.
 */
public final class SellToPrivateStoreCommand implements OwnerVerified, NxCommand<SellToPrivateStoreResult> {

    private final long sellerCharacterId;
    private final long buyerCharacterId;
    private final List<SellLine> lines;
    private final @Nullable Integer sellerAppFeePercent;
    private final Instant deadline;
    private final String mailSender;
    private final String mailSubject;
    private final String mailBody;
    private final boolean ownerVerified;
    private final CommandInitiator initiator;

    public SellToPrivateStoreCommand(
            long sellerCharacterId,
            long buyerCharacterId,
            List<SellLine> lines,
            @Nullable Integer sellerAppFeePercent,
            Instant deadline,
            String mailSender,
            String mailSubject,
            String mailBody,
            boolean ownerVerified,
            CommandInitiator initiator) {
        if (sellerCharacterId <= 0) {
            throw new IllegalArgumentException("sellerCharacterId must be positive (got " + sellerCharacterId + ")");
        }
        if (buyerCharacterId <= 0) {
            throw new IllegalArgumentException("buyerCharacterId must be positive (got " + buyerCharacterId + ")");
        }
        if (sellerCharacterId == buyerCharacterId) {
            throw new IllegalArgumentException(
                    "sellerCharacterId must differ from buyerCharacterId (got " + sellerCharacterId + ")");
        }
        if (lines == null || lines.isEmpty()) {
            throw new IllegalArgumentException("lines is required and must be non-empty");
        }
        for (SellLine line : lines) {
            if (line == null) {
                throw new IllegalArgumentException("lines must not contain null elements");
            }
        }
        Integer duplicateItemId = SellLine.firstDuplicateItemId(lines);
        if (duplicateItemId != null) {
            throw new IllegalArgumentException("lines must not repeat itemId (duplicate " + duplicateItemId + ")");
        }
        if (sellerAppFeePercent == null) {
            throw new IllegalArgumentException("sellerAppFeePercent is required");
        }
        if (sellerAppFeePercent < 0) {
            throw new IllegalArgumentException(
                    "sellerAppFeePercent must not be negative (got " + sellerAppFeePercent + ")");
        }
        if (sellerAppFeePercent > PrivateStoreMetadata.MAX_SELLER_APP_FEE_PERCENT) {
            throw new IllegalArgumentException("sellerAppFeePercent must not exceed "
                    + PrivateStoreMetadata.MAX_SELLER_APP_FEE_PERCENT + " (got " + sellerAppFeePercent + ")");
        }
        this.sellerCharacterId = sellerCharacterId;
        this.buyerCharacterId = buyerCharacterId;
        this.lines = PrivateStoreLists.freeze(lines);
        this.sellerAppFeePercent = sellerAppFeePercent;
        this.deadline = Objects.requireNonNull(deadline, "deadline");
        this.mailSender = requireText(mailSender, "mailSender");
        this.mailSubject = requireText(mailSubject, "mailSubject");
        this.mailBody = requireText(mailBody, "mailBody");
        this.ownerVerified = ownerVerified;
        this.initiator = Objects.requireNonNull(initiator, "initiator");
    }

    private static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }

    /** Acts from the app; need not be online, in range or in the store owner's instance, the host loads an offline character. */
    public long getSellerCharacterId() {
        return sellerCharacterId;
    }

    /** Owner of the buy-store; must be in the world (online or offline-trading) with a buy-store open. */
    public long getBuyerCharacterId() {
        return buyerCharacterId;
    }

    /**
     * {@code itemId} is the instance in the seller's inventory, {@code priceAdena} the unit price the seller saw. Other
     * fields are an optimistic lock, not a search filter: a mismatch with the live store fails the whole command.
     */
    public List<SellLine> getLines() {
        return lines;
    }

    /**
     * Whole percent withheld and burned, {@code 0} = no fee, at most
     * {@link PrivateStoreMetadata#MAX_SELLER_APP_FEE_PERCENT}. Missing (Gson bypasses the constructor), negative or above
     * the cap is {@code VALIDATION_FAILED}.
     */
    public @Nullable Integer getSellerAppFeePercent() {
        return sellerAppFeePercent;
    }

    /** Past this the host refuses with {@code COMMAND_EXPIRED}; guards against stale Kafka backlog (retention ~3h). */
    public Instant getDeadline() {
        return deadline;
    }

    /** Final, already-localized text with no placeholders; no locale travels on the wire. */
    public String getMailSender() {
        return mailSender;
    }

    public String getMailSubject() {
        return mailSubject;
    }

    public String getMailBody() {
        return mailBody;
    }

    @Override
    public boolean isOwnerVerified() {
        return ownerVerified;
    }

    @Override
    public CommandInitiator getInitiator() {
        return initiator;
    }

    public Builder toBuilder() {
        return new Builder()
                .sellerCharacterId(sellerCharacterId)
                .buyerCharacterId(buyerCharacterId)
                .lines(lines)
                .sellerAppFeePercent(sellerAppFeePercent)
                .deadline(deadline)
                .mailSender(mailSender)
                .mailSubject(mailSubject)
                .mailBody(mailBody)
                .ownerVerified(ownerVerified)
                .initiator(initiator);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SellToPrivateStoreCommand)) return false;
        SellToPrivateStoreCommand that = (SellToPrivateStoreCommand) o;
        return sellerCharacterId == that.sellerCharacterId
                && buyerCharacterId == that.buyerCharacterId
                && Objects.equals(sellerAppFeePercent, that.sellerAppFeePercent)
                && Objects.equals(lines, that.lines)
                && Objects.equals(deadline, that.deadline)
                && Objects.equals(mailSender, that.mailSender)
                && Objects.equals(mailSubject, that.mailSubject)
                && Objects.equals(mailBody, that.mailBody)
                && ownerVerified == that.ownerVerified
                && Objects.equals(initiator, that.initiator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                sellerCharacterId,
                buyerCharacterId,
                lines,
                sellerAppFeePercent,
                deadline,
                mailSender,
                mailSubject,
                mailBody,
                ownerVerified,
                initiator);
    }

    @Override
    public String toString() {
        return "SellToPrivateStoreCommand[sellerCharacterId=" + sellerCharacterId
                + ", buyerCharacterId=" + buyerCharacterId
                + ", lines=" + lines
                + ", sellerAppFeePercent=" + sellerAppFeePercent
                + ", deadline=" + deadline
                + ", mailSender=" + mailSender
                + ", mailSubject=" + mailSubject
                + ", mailBody=" + mailBody
                + ", ownerVerified=" + ownerVerified + ", initiator=" + initiator + "]";
    }

    public static final class Builder {
        private long sellerCharacterId;
        private long buyerCharacterId;
        private List<SellLine> lines;
        private @Nullable Integer sellerAppFeePercent;
        private Instant deadline;
        private String mailSender;
        private String mailSubject;
        private String mailBody;
        private boolean ownerVerified;
        private CommandInitiator initiator;

        public Builder sellerCharacterId(long sellerCharacterId) {
            this.sellerCharacterId = sellerCharacterId;
            return this;
        }

        public Builder buyerCharacterId(long buyerCharacterId) {
            this.buyerCharacterId = buyerCharacterId;
            return this;
        }

        public Builder lines(List<SellLine> lines) {
            this.lines = lines;
            return this;
        }

        public Builder sellerAppFeePercent(@Nullable Integer sellerAppFeePercent) {
            this.sellerAppFeePercent = sellerAppFeePercent;
            return this;
        }

        public Builder deadline(Instant deadline) {
            this.deadline = deadline;
            return this;
        }

        public Builder mailSender(String mailSender) {
            this.mailSender = mailSender;
            return this;
        }

        public Builder mailSubject(String mailSubject) {
            this.mailSubject = mailSubject;
            return this;
        }

        public Builder mailBody(String mailBody) {
            this.mailBody = mailBody;
            return this;
        }

        public Builder ownerVerified(boolean ownerVerified) {
            this.ownerVerified = ownerVerified;
            return this;
        }

        public Builder initiator(CommandInitiator initiator) {
            this.initiator = initiator;
            return this;
        }

        public SellToPrivateStoreCommand build() {
            return new SellToPrivateStoreCommand(
                    sellerCharacterId,
                    buyerCharacterId,
                    lines,
                    sellerAppFeePercent,
                    deadline,
                    mailSender,
                    mailSubject,
                    mailBody,
                    ownerVerified,
                    initiator);
        }
    }
}
