package app.l2nx.gs.adapter.api.kafka.commands.item.attribute;

import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Roll-free pre-attempt check for a stone, an item or both (at least one). Read-only: no idempotency key, a retry asks
 * again. Gson bypasses the constructor, so the host re-validates and refuses a malformed payload with {@code VALIDATION_FAILED}.
 */
public final class CheckEnchantItemAttributeCommand
        implements OwnerVerified, NxCommand<CheckEnchantItemAttributeResult> {

    private final long characterId;
    private final @Nullable Long stoneItemId;
    private final @Nullable Long stoneItemTemplateId;
    private final @Nullable Long itemId;
    private final @Nullable Long itemTemplateId;
    private final boolean ownerVerified;
    private final Instant deadline;
    private final CommandInitiator initiator;

    public CheckEnchantItemAttributeCommand(
            long characterId,
            @Nullable Long stoneItemId,
            @Nullable Long stoneItemTemplateId,
            @Nullable Long itemId,
            @Nullable Long itemTemplateId,
            boolean ownerVerified,
            Instant deadline,
            CommandInitiator initiator) {
        AttributeArguments.requirePositive(characterId, "characterId");
        AttributeArguments.requirePair(stoneItemId, stoneItemTemplateId, "stoneItemId", "stoneItemTemplateId");
        AttributeArguments.requirePair(itemId, itemTemplateId, "itemId", "itemTemplateId");
        if (stoneItemId == null && itemId == null) {
            throw new IllegalArgumentException("a stone, an item or both are named");
        }
        AttributeArguments.requireDistinct(itemId, stoneItemId);
        this.characterId = characterId;
        this.stoneItemId = stoneItemId;
        this.stoneItemTemplateId = stoneItemTemplateId;
        this.itemId = itemId;
        this.itemTemplateId = itemTemplateId;
        this.ownerVerified = ownerVerified;
        this.deadline = Objects.requireNonNull(deadline, "deadline");
        this.initiator = Objects.requireNonNull(initiator, "initiator");
    }

    public long getCharacterId() {
        return characterId;
    }

    /** {@code null}: no stone named, the result lists the stones that fit the item. */
    public @Nullable Long getStoneItemId() {
        return stoneItemId;
    }

    public @Nullable Long getStoneItemTemplateId() {
        return stoneItemTemplateId;
    }

    /** {@code null}: no item named, the result lists the items the stone fits. */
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
                .stoneItemId(stoneItemId)
                .stoneItemTemplateId(stoneItemTemplateId)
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
        if (!(o instanceof CheckEnchantItemAttributeCommand)) return false;
        CheckEnchantItemAttributeCommand that = (CheckEnchantItemAttributeCommand) o;
        return characterId == that.characterId
                && ownerVerified == that.ownerVerified
                && Objects.equals(stoneItemId, that.stoneItemId)
                && Objects.equals(stoneItemTemplateId, that.stoneItemTemplateId)
                && Objects.equals(itemId, that.itemId)
                && Objects.equals(itemTemplateId, that.itemTemplateId)
                && Objects.equals(deadline, that.deadline)
                && Objects.equals(initiator, that.initiator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                characterId,
                stoneItemId,
                stoneItemTemplateId,
                itemId,
                itemTemplateId,
                ownerVerified,
                deadline,
                initiator);
    }

    @Override
    public String toString() {
        return "CheckEnchantItemAttributeCommand[characterId=" + characterId
                + ", stoneItemId=" + stoneItemId
                + ", stoneItemTemplateId=" + stoneItemTemplateId
                + ", itemId=" + itemId
                + ", itemTemplateId=" + itemTemplateId
                + ", ownerVerified=" + ownerVerified
                + ", deadline=" + deadline
                + ", initiator=" + initiator + "]";
    }

    public static final class Builder {
        private long characterId;
        private @Nullable Long stoneItemId;
        private @Nullable Long stoneItemTemplateId;
        private @Nullable Long itemId;
        private @Nullable Long itemTemplateId;
        private boolean ownerVerified;
        private @Nullable Instant deadline;
        private @Nullable CommandInitiator initiator;

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder stoneItemId(@Nullable Long stoneItemId) {
            this.stoneItemId = stoneItemId;
            return this;
        }

        public Builder stoneItemTemplateId(@Nullable Long stoneItemTemplateId) {
            this.stoneItemTemplateId = stoneItemTemplateId;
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

        public CheckEnchantItemAttributeCommand build() {
            return new CheckEnchantItemAttributeCommand(
                    characterId,
                    stoneItemId,
                    stoneItemTemplateId,
                    itemId,
                    itemTemplateId,
                    ownerVerified,
                    deadline,
                    initiator);
        }
    }
}
