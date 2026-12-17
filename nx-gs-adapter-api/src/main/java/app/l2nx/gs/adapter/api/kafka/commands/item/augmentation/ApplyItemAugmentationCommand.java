package app.l2nx.gs.adapter.api.kafka.commands.item.augmentation;

import app.l2nx.gs.adapter.api.domain.item.ItemAugmentation;
import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Applies the character's pending candidate; charges no fee. Refusals precede any change and carry
 * {@link ItemAugmentationRefusal#REASON}. Gson bypasses the constructor, so the host re-validates and refuses a
 * malformed payload with {@code VALIDATION_FAILED}.
 */
public final class ApplyItemAugmentationCommand implements OwnerVerified, NxCommand<ApplyItemAugmentationResult> {

    private final long characterId;
    private final long itemId;
    private final long itemTemplateId;
    private final ItemAugmentation candidate;
    private final boolean ownerVerified;
    private final Instant deadline;
    private final UUID idempotencyKey;
    private final CommandInitiator initiator;

    public ApplyItemAugmentationCommand(
            long characterId,
            long itemId,
            long itemTemplateId,
            ItemAugmentation candidate,
            boolean ownerVerified,
            Instant deadline,
            UUID idempotencyKey,
            CommandInitiator initiator) {
        AugmentationArguments.requirePositive(characterId, "characterId");
        AugmentationArguments.requirePositive(itemId, "itemId");
        AugmentationArguments.requirePositive(itemTemplateId, "itemTemplateId");
        this.characterId = characterId;
        this.itemId = itemId;
        this.itemTemplateId = itemTemplateId;
        this.candidate = Objects.requireNonNull(candidate, "candidate");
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

    /**
     * The candidate the player saw; one other than the character's valid candidate is {@code CANDIDATE_CHANGED}, and the
     * valid one stays. The host never takes a candidate from the wire.
     */
    public ItemAugmentation getCandidate() {
        return candidate;
    }

    /** {@code true} relaxes only the device-bound item lock. */
    @Override
    public boolean isOwnerVerified() {
        return ownerVerified;
    }

    /**
     * Checked only before the host acts; once the apply may have started the real outcome is answered even past the
     * deadline, never {@code COMMAND_EXPIRED}.
     */
    public Instant getDeadline() {
        return deadline;
    }

    /** Stable across retries, unlike {@code correlationId}. */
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
                .candidate(candidate)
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
        if (!(o instanceof ApplyItemAugmentationCommand)) return false;
        ApplyItemAugmentationCommand that = (ApplyItemAugmentationCommand) o;
        return characterId == that.characterId
                && itemId == that.itemId
                && itemTemplateId == that.itemTemplateId
                && ownerVerified == that.ownerVerified
                && Objects.equals(candidate, that.candidate)
                && Objects.equals(deadline, that.deadline)
                && Objects.equals(idempotencyKey, that.idempotencyKey)
                && Objects.equals(initiator, that.initiator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                characterId, itemId, itemTemplateId, candidate, ownerVerified, deadline, idempotencyKey, initiator);
    }

    @Override
    public String toString() {
        return "ApplyItemAugmentationCommand[characterId=" + characterId
                + ", itemId=" + itemId
                + ", itemTemplateId=" + itemTemplateId
                + ", candidate=" + candidate
                + ", ownerVerified=" + ownerVerified
                + ", deadline=" + deadline
                + ", idempotencyKey=" + idempotencyKey
                + ", initiator=" + initiator + "]";
    }

    public static final class Builder {
        private long characterId;
        private long itemId;
        private long itemTemplateId;
        private @Nullable ItemAugmentation candidate;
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

        public Builder candidate(@Nullable ItemAugmentation candidate) {
            this.candidate = candidate;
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

        public ApplyItemAugmentationCommand build() {
            return new ApplyItemAugmentationCommand(
                    characterId, itemId, itemTemplateId, candidate, ownerVerified, deadline, idempotencyKey, initiator);
        }
    }
}
