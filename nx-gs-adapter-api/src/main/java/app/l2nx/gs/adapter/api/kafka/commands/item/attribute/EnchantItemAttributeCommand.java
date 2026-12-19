package app.l2nx.gs.adapter.api.kafka.commands.item.attribute;

import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Up to {@code count} attribute enchant attempts on one item with one stone stack; the host stops earlier at the cap or
 * when stones or fee run out. A refusal carries {@link EnchantItemAttributeRefusal#REASON} and means that nothing was
 * spent; a refusal of the game after stones were spent is {@code OUTCOME_UNKNOWN}.
 * Gson bypasses the constructor, so the host re-validates and refuses a malformed payload with {@code VALIDATION_FAILED}.
 */
public final class EnchantItemAttributeCommand implements OwnerVerified, NxCommand<EnchantItemAttributeResult> {

    private final long characterId;
    private final long itemId;
    private final long itemTemplateId;
    private final long stoneItemId;
    private final long stoneItemTemplateId;
    private final int count;
    private final boolean ownerVerified;
    private final Instant deadline;
    private final UUID idempotencyKey;
    private final CommandInitiator initiator;

    public EnchantItemAttributeCommand(
            long characterId,
            long itemId,
            long itemTemplateId,
            long stoneItemId,
            long stoneItemTemplateId,
            int count,
            boolean ownerVerified,
            Instant deadline,
            UUID idempotencyKey,
            CommandInitiator initiator) {
        AttributeArguments.requirePositive(characterId, "characterId");
        AttributeArguments.requirePositive(itemId, "itemId");
        AttributeArguments.requirePositive(itemTemplateId, "itemTemplateId");
        AttributeArguments.requirePositive(stoneItemId, "stoneItemId");
        AttributeArguments.requirePositive(stoneItemTemplateId, "stoneItemTemplateId");
        AttributeArguments.requirePositive(count, "count");
        AttributeArguments.requireDistinct(itemId, stoneItemId);
        this.characterId = characterId;
        this.itemId = itemId;
        this.itemTemplateId = itemTemplateId;
        this.stoneItemId = stoneItemId;
        this.stoneItemTemplateId = stoneItemTemplateId;
        this.count = count;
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

    public long getStoneItemId() {
        return stoneItemId;
    }

    /** Another template on the host is {@code MATERIAL_NOT_FOUND}. */
    public long getStoneItemTemplateId() {
        return stoneItemTemplateId;
    }

    /**
     * The most attempts to run. No expected power: the batch never lowers an attribute or exceeds the cap, so a stale
     * app view is harmless.
     */
    public int getCount() {
        return count;
    }

    /** {@code true} opens only the device-bound item lock, for this command, on a host whose engine checks it here. */
    @Override
    public boolean isOwnerVerified() {
        return ownerVerified;
    }

    /**
     * Checked only before the host acts; once the batch may have started the real outcome is answered even past the
     * deadline, never {@code COMMAND_EXPIRED}, since a retry would spend more stones.
     */
    public Instant getDeadline() {
        return deadline;
    }

    /** Stable across retries, unlike {@code correlationId}: a retry never runs a second batch. */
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
                .stoneItemId(stoneItemId)
                .stoneItemTemplateId(stoneItemTemplateId)
                .count(count)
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
        if (!(o instanceof EnchantItemAttributeCommand)) return false;
        EnchantItemAttributeCommand that = (EnchantItemAttributeCommand) o;
        return characterId == that.characterId
                && itemId == that.itemId
                && itemTemplateId == that.itemTemplateId
                && stoneItemId == that.stoneItemId
                && stoneItemTemplateId == that.stoneItemTemplateId
                && count == that.count
                && ownerVerified == that.ownerVerified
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
                stoneItemId,
                stoneItemTemplateId,
                count,
                ownerVerified,
                deadline,
                idempotencyKey,
                initiator);
    }

    @Override
    public String toString() {
        return "EnchantItemAttributeCommand[characterId=" + characterId
                + ", itemId=" + itemId
                + ", itemTemplateId=" + itemTemplateId
                + ", stoneItemId=" + stoneItemId
                + ", stoneItemTemplateId=" + stoneItemTemplateId
                + ", count=" + count
                + ", ownerVerified=" + ownerVerified
                + ", deadline=" + deadline
                + ", idempotencyKey=" + idempotencyKey
                + ", initiator=" + initiator + "]";
    }

    public static final class Builder {
        private long characterId;
        private long itemId;
        private long itemTemplateId;
        private long stoneItemId;
        private long stoneItemTemplateId;
        private int count;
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

        public Builder stoneItemId(long stoneItemId) {
            this.stoneItemId = stoneItemId;
            return this;
        }

        public Builder stoneItemTemplateId(long stoneItemTemplateId) {
            this.stoneItemTemplateId = stoneItemTemplateId;
            return this;
        }

        public Builder count(int count) {
            this.count = count;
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

        public EnchantItemAttributeCommand build() {
            return new EnchantItemAttributeCommand(
                    characterId,
                    itemId,
                    itemTemplateId,
                    stoneItemId,
                    stoneItemTemplateId,
                    count,
                    ownerVerified,
                    deadline,
                    idempotencyKey,
                    initiator);
        }
    }
}
