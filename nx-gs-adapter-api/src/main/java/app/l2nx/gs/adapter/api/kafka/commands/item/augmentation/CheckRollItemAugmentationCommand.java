package app.l2nx.gs.adapter.api.kafka.commands.item.augmentation;

import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Roll-free pre-roll check for a life stone, an item or both (at least one), plus the character's pending candidate.
 * Read-only: no idempotency key, nothing spent. Gson bypasses the constructor, so the host re-validates and refuses a
 * malformed payload with {@code VALIDATION_FAILED}.
 */
public final class CheckRollItemAugmentationCommand
        implements OwnerVerified, NxCommand<CheckRollItemAugmentationResult> {

    private final long characterId;
    private final @Nullable Long lifeStoneItemId;
    private final @Nullable Long lifeStoneItemTemplateId;
    private final @Nullable Long itemId;
    private final @Nullable Long itemTemplateId;
    private final boolean ownerVerified;
    private final Instant deadline;
    private final CommandInitiator initiator;

    public CheckRollItemAugmentationCommand(
            long characterId,
            @Nullable Long lifeStoneItemId,
            @Nullable Long lifeStoneItemTemplateId,
            @Nullable Long itemId,
            @Nullable Long itemTemplateId,
            boolean ownerVerified,
            Instant deadline,
            CommandInitiator initiator) {
        AugmentationArguments.requirePositive(characterId, "characterId");
        AugmentationArguments.requirePair(
                lifeStoneItemId, lifeStoneItemTemplateId, "lifeStoneItemId", "lifeStoneItemTemplateId");
        AugmentationArguments.requirePair(itemId, itemTemplateId, "itemId", "itemTemplateId");
        if (lifeStoneItemId == null && itemId == null) {
            throw new IllegalArgumentException("a life stone, an item or both are named");
        }
        AugmentationArguments.requireDistinct(itemId, lifeStoneItemId);
        this.characterId = characterId;
        this.lifeStoneItemId = lifeStoneItemId;
        this.lifeStoneItemTemplateId = lifeStoneItemTemplateId;
        this.itemId = itemId;
        this.itemTemplateId = itemTemplateId;
        this.ownerVerified = ownerVerified;
        this.deadline = Objects.requireNonNull(deadline, "deadline");
        this.initiator = Objects.requireNonNull(initiator, "initiator");
    }

    public long getCharacterId() {
        return characterId;
    }

    /** {@code null}: no life stone named, the result lists the life stone stacks that fit the item. */
    public @Nullable Long getLifeStoneItemId() {
        return lifeStoneItemId;
    }

    public @Nullable Long getLifeStoneItemTemplateId() {
        return lifeStoneItemTemplateId;
    }

    /** {@code null}: no item named, the result lists the items the life stone fits. */
    public @Nullable Long getItemId() {
        return itemId;
    }

    public @Nullable Long getItemTemplateId() {
        return itemTemplateId;
    }

    /** On the wire only because the command is owner-scoped: it spends and unlocks nothing, the platform sends false. */
    @Override
    public boolean isOwnerVerified() {
        return ownerVerified;
    }

    public Instant getDeadline() {
        return deadline;
    }

    @Override
    public CommandInitiator getInitiator() {
        return initiator;
    }

    public Builder toBuilder() {
        return new Builder()
                .characterId(characterId)
                .lifeStoneItemId(lifeStoneItemId)
                .lifeStoneItemTemplateId(lifeStoneItemTemplateId)
                .itemId(itemId)
                .itemTemplateId(itemTemplateId)
                .ownerVerified(ownerVerified)
                .deadline(deadline)
                .initiator(initiator);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CheckRollItemAugmentationCommand)) return false;
        CheckRollItemAugmentationCommand that = (CheckRollItemAugmentationCommand) o;
        return characterId == that.characterId
                && ownerVerified == that.ownerVerified
                && Objects.equals(lifeStoneItemId, that.lifeStoneItemId)
                && Objects.equals(lifeStoneItemTemplateId, that.lifeStoneItemTemplateId)
                && Objects.equals(itemId, that.itemId)
                && Objects.equals(itemTemplateId, that.itemTemplateId)
                && Objects.equals(deadline, that.deadline)
                && Objects.equals(initiator, that.initiator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                characterId,
                lifeStoneItemId,
                lifeStoneItemTemplateId,
                itemId,
                itemTemplateId,
                ownerVerified,
                deadline,
                initiator);
    }

    @Override
    public String toString() {
        return "CheckRollItemAugmentationCommand[characterId=" + characterId
                + ", lifeStoneItemId=" + lifeStoneItemId
                + ", lifeStoneItemTemplateId=" + lifeStoneItemTemplateId
                + ", itemId=" + itemId
                + ", itemTemplateId=" + itemTemplateId
                + ", ownerVerified=" + ownerVerified
                + ", deadline=" + deadline
                + ", initiator=" + initiator + "]";
    }

    public static final class Builder {
        private long characterId;
        private @Nullable Long lifeStoneItemId;
        private @Nullable Long lifeStoneItemTemplateId;
        private @Nullable Long itemId;
        private @Nullable Long itemTemplateId;
        private boolean ownerVerified;
        private @Nullable Instant deadline;
        private @Nullable CommandInitiator initiator;

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder lifeStoneItemId(@Nullable Long lifeStoneItemId) {
            this.lifeStoneItemId = lifeStoneItemId;
            return this;
        }

        public Builder lifeStoneItemTemplateId(@Nullable Long lifeStoneItemTemplateId) {
            this.lifeStoneItemTemplateId = lifeStoneItemTemplateId;
            return this;
        }

        public Builder itemId(@Nullable Long itemId) {
            this.itemId = itemId;
            return this;
        }

        public Builder itemTemplateId(@Nullable Long itemTemplateId) {
            this.itemTemplateId = itemTemplateId;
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

        public Builder initiator(@Nullable CommandInitiator initiator) {
            this.initiator = initiator;
            return this;
        }

        public CheckRollItemAugmentationCommand build() {
            return new CheckRollItemAugmentationCommand(
                    characterId,
                    lifeStoneItemId,
                    lifeStoneItemTemplateId,
                    itemId,
                    itemTemplateId,
                    ownerVerified,
                    deadline,
                    initiator);
        }
    }
}
