package app.l2nx.gs.adapter.api.kafka.commands.privatestore;

import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.privatestore.model.SellLine;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public final class StartPrivateStoreSellCommand extends StartPrivateStoreSellingCommand {

    public StartPrivateStoreSellCommand(
            long characterId,
            @Nullable String title,
            List<SellLine> lines,
            @Nullable Integer sellerAppFeePercent,
            @Nullable Boolean offlineAllowed,
            boolean ownerVerified,
            @Nullable Instant deadline,
            UUID idempotencyKey,
            CommandInitiator initiator) {
        super(
                characterId,
                title,
                lines,
                sellerAppFeePercent,
                offlineAllowed,
                ownerVerified,
                deadline,
                idempotencyKey,
                initiator);
    }

    public Builder toBuilder() {
        return new Builder()
                .characterId(getCharacterId())
                .title(getTitle())
                .lines(getLines())
                .sellerAppFeePercent(getSellerAppFeePercent())
                .offlineAllowed(getOfflineAllowed())
                .ownerVerified(isOwnerVerified())
                .deadline(getDeadline())
                .idempotencyKey(getIdempotencyKey())
                .initiator(getInitiator());
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private long characterId;
        private @Nullable String title;
        private @Nullable List<SellLine> lines;
        private @Nullable Integer sellerAppFeePercent;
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

        public Builder lines(List<SellLine> lines) {
            this.lines = lines;
            return this;
        }

        public Builder sellerAppFeePercent(@Nullable Integer sellerAppFeePercent) {
            this.sellerAppFeePercent = sellerAppFeePercent;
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

        public StartPrivateStoreSellCommand build() {
            return new StartPrivateStoreSellCommand(
                    characterId,
                    title,
                    lines,
                    sellerAppFeePercent,
                    offlineAllowed,
                    ownerVerified,
                    deadline,
                    idempotencyKey,
                    initiator);
        }
    }
}
