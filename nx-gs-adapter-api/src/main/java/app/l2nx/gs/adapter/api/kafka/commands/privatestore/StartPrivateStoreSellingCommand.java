package app.l2nx.gs.adapter.api.kafka.commands.privatestore;

import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.privatestore.model.SellLine;
import app.l2nx.gs.adapter.api.kafka.events.privatestore.model.PrivateStoreMetadata;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public abstract class StartPrivateStoreSellingCommand extends StartPrivateStoreCommand {

    private final List<SellLine> lines;
    private final @Nullable Integer sellerAppFeePercent;

    StartPrivateStoreSellingCommand(
            long characterId,
            @Nullable String title,
            List<SellLine> lines,
            @Nullable Integer sellerAppFeePercent,
            @Nullable Boolean offlineAllowed,
            boolean ownerVerified,
            @Nullable Instant deadline,
            UUID idempotencyKey,
            CommandInitiator initiator) {
        super(characterId, title, offlineAllowed, ownerVerified, deadline, idempotencyKey, initiator);
        if (sellerAppFeePercent != null
                && (sellerAppFeePercent < 0 || sellerAppFeePercent > PrivateStoreMetadata.MAX_SELLER_APP_FEE_PERCENT)) {
            throw new IllegalArgumentException("sellerAppFeePercent must be within 0.."
                    + PrivateStoreMetadata.MAX_SELLER_APP_FEE_PERCENT + " (got " + sellerAppFeePercent + ")");
        }
        this.lines = PrivateStoreLists.requireDistinctLines(lines);
        this.sellerAppFeePercent = sellerAppFeePercent;
    }

    public List<SellLine> getLines() {
        return lines;
    }

    /**
     * Whole percent withheld from proceeds and burned on every sale, rounded up; {@code null} or {@code 0} = no fee.
     * The host rejects a negative percent or one above 100 as {@code VALIDATION_FAILED}.
     */
    public @Nullable Integer getSellerAppFeePercent() {
        return sellerAppFeePercent;
    }

    @Override
    String storeFieldsToString() {
        return "lines=" + lines + ", sellerAppFeePercent=" + sellerAppFeePercent;
    }

    @Override
    public boolean equals(Object o) {
        if (!super.equals(o)) return false;
        StartPrivateStoreSellingCommand that = (StartPrivateStoreSellingCommand) o;
        return Objects.equals(lines, that.lines) && Objects.equals(sellerAppFeePercent, that.sellerAppFeePercent);
    }

    @Override
    public int hashCode() {
        return 31 * super.hashCode() + Objects.hash(lines, sellerAppFeePercent);
    }
}
