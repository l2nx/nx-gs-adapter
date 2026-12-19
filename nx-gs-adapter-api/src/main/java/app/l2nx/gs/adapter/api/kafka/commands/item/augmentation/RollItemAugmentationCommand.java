package app.l2nx.gs.adapter.api.kafka.commands.item.augmentation;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Every roll that spends replaces or clears the character's pending candidate; on a headless host a refused one does
 * too. Refusals carry {@link ItemAugmentationRefusal#REASON}. Gson bypasses the constructor, so the host re-validates
 * and refuses a malformed payload with {@code VALIDATION_FAILED}.
 */
public final class RollItemAugmentationCommand implements OwnerVerified, NxCommand<RollItemAugmentationResult> {

    private final long characterId;
    private final long itemId;
    private final long itemTemplateId;
    private final long lifeStoneItemId;
    private final long lifeStoneItemTemplateId;
    private final @Nullable Fee acceptedGameFee;
    private final boolean ownerVerified;
    private final Instant deadline;
    private final UUID idempotencyKey;
    private final CommandInitiator initiator;

    public RollItemAugmentationCommand(
            long characterId,
            long itemId,
            long itemTemplateId,
            long lifeStoneItemId,
            long lifeStoneItemTemplateId,
            @Nullable Fee acceptedGameFee,
            boolean ownerVerified,
            Instant deadline,
            UUID idempotencyKey,
            CommandInitiator initiator) {
        AugmentationArguments.requirePositive(characterId, "characterId");
        AugmentationArguments.requirePositive(itemId, "itemId");
        AugmentationArguments.requirePositive(itemTemplateId, "itemTemplateId");
        AugmentationArguments.requirePositive(lifeStoneItemId, "lifeStoneItemId");
        AugmentationArguments.requirePositive(lifeStoneItemTemplateId, "lifeStoneItemTemplateId");
        AugmentationArguments.requireDistinct(itemId, lifeStoneItemId);
        this.characterId = characterId;
        this.itemId = itemId;
        this.itemTemplateId = itemTemplateId;
        this.lifeStoneItemId = lifeStoneItemId;
        this.lifeStoneItemTemplateId = lifeStoneItemTemplateId;
        this.acceptedGameFee = acceptedGameFee;
        this.ownerVerified = ownerVerified;
        this.deadline = Objects.requireNonNull(deadline, "deadline");
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        this.initiator = Objects.requireNonNull(initiator, "initiator");
    }

    public long getCharacterId() {
        return characterId;
    }

    public long getItemId() {
        return itemId;
    }

    /** As the app saw it; another template on the host is {@code ITEM_NOT_FOUND}. */
    public long getItemTemplateId() {
        return itemTemplateId;
    }

    public long getLifeStoneItemId() {
        return lifeStoneItemId;
    }

    /** Another template on the host is {@code MATERIAL_NOT_FOUND}. */
    public long getLifeStoneItemTemplateId() {
        return lifeStoneItemTemplateId;
    }

    /**
     * The {@code gameFee} the player agreed to; {@code null} when the app showed none. The engine's fee is charged only
     * when this names the same item template with a count not below it, else {@code GAME_FEE_REQUIRED}.
     */
    public @Nullable Fee getAcceptedGameFee() {
        return acceptedGameFee;
    }

    /** {@code true} relaxes only the device-bound item lock. */
    @Override
    public boolean isOwnerVerified() {
        return ownerVerified;
    }

    /**
     * Checked only before the host acts; once the roll may have started the real outcome is answered even past the
     * deadline, never {@code COMMAND_EXPIRED}.
     */
    public Instant getDeadline() {
        return deadline;
    }

    /** Stable across retries, unlike {@code correlationId}: a retry never rolls twice. */
    public UUID getIdempotencyKey() {
        return idempotencyKey;
    }

    @Override
    public CommandInitiator getInitiator() {
        return initiator;
    }

    public Builder toBuilder() {
        return new Builder()
                .characterId(characterId)
                .itemId(itemId)
                .itemTemplateId(itemTemplateId)
                .lifeStoneItemId(lifeStoneItemId)
                .lifeStoneItemTemplateId(lifeStoneItemTemplateId)
                .acceptedGameFee(acceptedGameFee)
                .ownerVerified(ownerVerified)
                .deadline(deadline)
                .idempotencyKey(idempotencyKey)
                .initiator(initiator);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RollItemAugmentationCommand)) return false;
        RollItemAugmentationCommand that = (RollItemAugmentationCommand) o;
        return characterId == that.characterId
                && itemId == that.itemId
                && itemTemplateId == that.itemTemplateId
                && lifeStoneItemId == that.lifeStoneItemId
                && lifeStoneItemTemplateId == that.lifeStoneItemTemplateId
                && ownerVerified == that.ownerVerified
                && Objects.equals(acceptedGameFee, that.acceptedGameFee)
                && Objects.equals(deadline, that.deadline)
                && Objects.equals(idempotencyKey, that.idempotencyKey)
                && Objects.equals(initiator, that.initiator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                characterId,
                itemId,
                itemTemplateId,
                lifeStoneItemId,
                lifeStoneItemTemplateId,
                acceptedGameFee,
                ownerVerified,
                deadline,
                idempotencyKey,
                initiator);
    }

    @Override
    public String toString() {
        return "RollItemAugmentationCommand[characterId=" + characterId
                + ", itemId=" + itemId
                + ", itemTemplateId=" + itemTemplateId
                + ", lifeStoneItemId=" + lifeStoneItemId
                + ", lifeStoneItemTemplateId=" + lifeStoneItemTemplateId
                + ", acceptedGameFee=" + acceptedGameFee
                + ", ownerVerified=" + ownerVerified
                + ", deadline=" + deadline
                + ", idempotencyKey=" + idempotencyKey
                + ", initiator=" + initiator + "]";
    }

    public static final class Builder {
        private long characterId;
        private long itemId;
        private long itemTemplateId;
        private long lifeStoneItemId;
        private long lifeStoneItemTemplateId;
        private @Nullable Fee acceptedGameFee;
        private boolean ownerVerified;
        private @Nullable Instant deadline;
        private @Nullable UUID idempotencyKey;
        private @Nullable CommandInitiator initiator;

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder itemId(long itemId) {
            this.itemId = itemId;
            return this;
        }

        public Builder itemTemplateId(long itemTemplateId) {
            this.itemTemplateId = itemTemplateId;
            return this;
        }

        public Builder lifeStoneItemId(long lifeStoneItemId) {
            this.lifeStoneItemId = lifeStoneItemId;
            return this;
        }

        public Builder lifeStoneItemTemplateId(long lifeStoneItemTemplateId) {
            this.lifeStoneItemTemplateId = lifeStoneItemTemplateId;
            return this;
        }

        public Builder acceptedGameFee(@Nullable Fee acceptedGameFee) {
            this.acceptedGameFee = acceptedGameFee;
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

        public Builder idempotencyKey(@Nullable UUID idempotencyKey) {
            this.idempotencyKey = idempotencyKey;
            return this;
        }

        public Builder initiator(@Nullable CommandInitiator initiator) {
            this.initiator = initiator;
            return this;
        }

        public RollItemAugmentationCommand build() {
            return new RollItemAugmentationCommand(
                    characterId,
                    itemId,
                    itemTemplateId,
                    lifeStoneItemId,
                    lifeStoneItemTemplateId,
                    acceptedGameFee,
                    ownerVerified,
                    deadline,
                    idempotencyKey,
                    initiator);
        }
    }
}
