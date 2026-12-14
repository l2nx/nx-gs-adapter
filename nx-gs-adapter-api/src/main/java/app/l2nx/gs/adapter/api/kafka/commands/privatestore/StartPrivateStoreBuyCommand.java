package app.l2nx.gs.adapter.api.kafka.commands.privatestore;

import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.privatestore.model.WantedLine;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Buy store ("wanted" list): the owner buys the templates of {@link #getLines()} from any seller. Adena is not reserved;
 * the host checks it at start and on every fill. A repeated {@code itemTemplateId} is
 * {@code DUPLICATE_ITEM_TEMPLATE_ID}; a total beyond the host's adena limit is {@code ADENA_OVERFLOW}.
 */
public final class StartPrivateStoreBuyCommand extends StartPrivateStoreCommand {

    private final List<WantedLine> lines;
    private final @Nullable Integer buyerAppFeePercent;

    public StartPrivateStoreBuyCommand(
            long characterId,
            @Nullable String title,
            List<WantedLine> lines,
            @Nullable Integer buyerAppFeePercent,
            @Nullable Boolean offlineAllowed,
            boolean ownerVerified,
            @Nullable Instant deadline,
            UUID idempotencyKey,
            CommandInitiator initiator) {
        super(characterId, title, offlineAllowed, ownerVerified, deadline, idempotencyKey, initiator);
        if (buyerAppFeePercent != null && buyerAppFeePercent < 0) {
            throw new IllegalArgumentException(
                    "buyerAppFeePercent must not be negative (got " + buyerAppFeePercent + ")");
        }
        this.lines = PrivateStoreLists.requireDistinctWantedLines(lines);
        this.buyerAppFeePercent = buyerAppFeePercent;
    }

    public List<WantedLine> getLines() {
        return lines;
    }

    /**
     * Whole percent the owner pays on top of every fill, rounded up and burned; the seller gets the listed price.
     * {@code null} or {@code 0} = no fee; negative is {@code VALIDATION_FAILED}.
     */
    public @Nullable Integer getBuyerAppFeePercent() {
        return buyerAppFeePercent;
    }

    public Builder toBuilder() {
        return new Builder()
                .characterId(getCharacterId())
                .title(getTitle())
                .lines(getLines())
                .buyerAppFeePercent(getBuyerAppFeePercent())
                .offlineAllowed(getOfflineAllowed())
                .ownerVerified(isOwnerVerified())
                .deadline(getDeadline())
                .idempotencyKey(getIdempotencyKey())
                .initiator(getInitiator());
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    String storeFieldsToString() {
        return "lines=" + lines + ", buyerAppFeePercent=" + buyerAppFeePercent;
    }

    @Override
    public boolean equals(Object o) {
        if (!super.equals(o)) return false;
        StartPrivateStoreBuyCommand that = (StartPrivateStoreBuyCommand) o;
        return Objects.equals(lines, that.lines) && Objects.equals(buyerAppFeePercent, that.buyerAppFeePercent);
    }

    @Override
    public int hashCode() {
        return 31 * super.hashCode() + Objects.hash(lines, buyerAppFeePercent);
    }

    public static final class Builder {
        private long characterId;
        private @Nullable String title;
        private @Nullable List<WantedLine> lines;
        private @Nullable Integer buyerAppFeePercent;
        private @Nullable Boolean offlineAllowed;
        private boolean ownerVerified;
        private @Nullable Instant deadline;
        private @Nullable UUID idempotencyKey;
        private CommandInitiator initiator;

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder title(@Nullable String title) {
            this.title = title;
            return this;
        }

        public Builder lines(List<WantedLine> lines) {
            this.lines = lines;
            return this;
        }

        public Builder buyerAppFeePercent(@Nullable Integer buyerAppFeePercent) {
            this.buyerAppFeePercent = buyerAppFeePercent;
            return this;
        }

        public Builder offlineAllowed(@Nullable Boolean offlineAllowed) {
            this.offlineAllowed = offlineAllowed;
            return this;
        }

        public Builder ownerVerified(boolean ownerVerified) {
            this.ownerVerified = ownerVerified;
            return this;
        }

        public Builder deadline(@Nullable Instant deadline) {
            this.deadline = deadline;
            return this;
        }

        public Builder idempotencyKey(UUID idempotencyKey) {
            this.idempotencyKey = idempotencyKey;
            return this;
        }

        public Builder initiator(CommandInitiator initiator) {
            this.initiator = initiator;
            return this;
        }

        public StartPrivateStoreBuyCommand build() {
            return new StartPrivateStoreBuyCommand(
                    characterId,
                    title,
                    lines,
                    buyerAppFeePercent,
                    offlineAllowed,
                    ownerVerified,
                    deadline,
                    idempotencyKey,
                    initiator);
        }
    }
}
