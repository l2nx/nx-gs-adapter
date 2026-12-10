package app.l2nx.gs.adapter.api.kafka.commands.item.enchant;

import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * One enchant attempt on an item of the character with an enchant scroll and, optionally, an enchant support item, by
 * the engine's own enchant code. Every refusal comes before anything is spent and carries an
 * {@link EnchantItemRefusal#REASON}. The three instance ids are pairwise distinct. Gson bypasses the constructor, so
 * the host re-validates and refuses a malformed payload with {@code VALIDATION_FAILED}.
 */
public final class EnchantItemCommand implements OwnerVerified, NxCommand<EnchantItemResult> {

    private final long characterId;
    private final long itemId;
    private final long itemTemplateId;
    private final int expectedEnchantLevel;
    private final long scrollItemId;
    private final long scrollItemTemplateId;
    private final @Nullable Long supportItemId;
    private final @Nullable Long supportItemTemplateId;
    private final boolean ownerVerified;
    private final Instant deadline;
    private final UUID idempotencyKey;
    private final CommandInitiator initiator;

    public EnchantItemCommand(
            long characterId,
            long itemId,
            long itemTemplateId,
            int expectedEnchantLevel,
            long scrollItemId,
            long scrollItemTemplateId,
            @Nullable Long supportItemId,
            @Nullable Long supportItemTemplateId,
            boolean ownerVerified,
            Instant deadline,
            UUID idempotencyKey,
            CommandInitiator initiator) {
        EnchantArguments.requirePositive(characterId, "characterId");
        EnchantArguments.requirePositive(itemId, "itemId");
        EnchantArguments.requirePositive(itemTemplateId, "itemTemplateId");
        if (expectedEnchantLevel < 0) {
            throw new IllegalArgumentException(
                    "expectedEnchantLevel must not be negative (got " + expectedEnchantLevel + ")");
        }
        EnchantArguments.requirePositive(scrollItemId, "scrollItemId");
        EnchantArguments.requirePositive(scrollItemTemplateId, "scrollItemTemplateId");
        EnchantArguments.requirePair(supportItemId, supportItemTemplateId, "supportItemId", "supportItemTemplateId");
        EnchantArguments.requireDistinct(itemId, scrollItemId, supportItemId);
        this.characterId = characterId;
        this.itemId = itemId;
        this.itemTemplateId = itemTemplateId;
        this.expectedEnchantLevel = expectedEnchantLevel;
        this.scrollItemId = scrollItemId;
        this.scrollItemTemplateId = scrollItemTemplateId;
        this.supportItemId = supportItemId;
        this.supportItemTemplateId = supportItemTemplateId;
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

    /** As the app saw it; another template on the host is {@code ITEM_CHANGED}. */
    public long getItemTemplateId() {
        return itemTemplateId;
    }

    /** As the app saw it; another level on the host is {@code ITEM_CHANGED}. */
    public int getExpectedEnchantLevel() {
        return expectedEnchantLevel;
    }

    public long getScrollItemId() {
        return scrollItemId;
    }

    /** Another template on the host is {@code MATERIAL_NOT_FOUND}. */
    public long getScrollItemTemplateId() {
        return scrollItemTemplateId;
    }

    /** {@code null}: no support item; set exactly with {@link #getSupportItemTemplateId()}. */
    public @Nullable Long getSupportItemId() {
        return supportItemId;
    }

    public @Nullable Long getSupportItemTemplateId() {
        return supportItemTemplateId;
    }

    /** {@code true} relaxes only the device-bound item lock on an embedded host; a headless host ignores it. */
    @Override
    public boolean isOwnerVerified() {
        return ownerVerified;
    }

    /**
     * Checked only before the host acts; once the attempt may have started, it answers the real outcome even past the
     * deadline, never {@code COMMAND_EXPIRED}, since a retry would spend a second scroll.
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
                .expectedEnchantLevel(expectedEnchantLevel)
                .scrollItemId(scrollItemId)
                .scrollItemTemplateId(scrollItemTemplateId)
                .supportItemId(supportItemId)
                .supportItemTemplateId(supportItemTemplateId)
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
        if (!(o instanceof EnchantItemCommand)) return false;
        EnchantItemCommand that = (EnchantItemCommand) o;
        return characterId == that.characterId
                && itemId == that.itemId
                && itemTemplateId == that.itemTemplateId
                && expectedEnchantLevel == that.expectedEnchantLevel
                && scrollItemId == that.scrollItemId
                && scrollItemTemplateId == that.scrollItemTemplateId
                && ownerVerified == that.ownerVerified
                && Objects.equals(supportItemId, that.supportItemId)
                && Objects.equals(supportItemTemplateId, that.supportItemTemplateId)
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
                expectedEnchantLevel,
                scrollItemId,
                scrollItemTemplateId,
                supportItemId,
                supportItemTemplateId,
                ownerVerified,
                deadline,
                idempotencyKey,
                initiator);
    }

    @Override
    public String toString() {
        return "EnchantItemCommand[characterId=" + characterId
                + ", itemId=" + itemId
                + ", itemTemplateId=" + itemTemplateId
                + ", expectedEnchantLevel=" + expectedEnchantLevel
                + ", scrollItemId=" + scrollItemId
                + ", scrollItemTemplateId=" + scrollItemTemplateId
                + ", supportItemId=" + supportItemId
                + ", supportItemTemplateId=" + supportItemTemplateId
                + ", ownerVerified=" + ownerVerified
                + ", deadline=" + deadline
                + ", idempotencyKey=" + idempotencyKey
                + ", initiator=" + initiator + "]";
    }

    public static final class Builder {
        private long characterId;
        private long itemId;
        private long itemTemplateId;
        private int expectedEnchantLevel;
        private long scrollItemId;
        private long scrollItemTemplateId;
        private @Nullable Long supportItemId;
        private @Nullable Long supportItemTemplateId;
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

        public Builder expectedEnchantLevel(int expectedEnchantLevel) {
            this.expectedEnchantLevel = expectedEnchantLevel;
            return this;
        }

        public Builder scrollItemId(long scrollItemId) {
            this.scrollItemId = scrollItemId;
            return this;
        }

        public Builder scrollItemTemplateId(long scrollItemTemplateId) {
            this.scrollItemTemplateId = scrollItemTemplateId;
            return this;
        }

        public Builder supportItemId(@Nullable Long supportItemId) {
            this.supportItemId = supportItemId;
            return this;
        }

        public Builder supportItemTemplateId(@Nullable Long supportItemTemplateId) {
            this.supportItemTemplateId = supportItemTemplateId;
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

        public EnchantItemCommand build() {
            return new EnchantItemCommand(
                    characterId,
                    itemId,
                    itemTemplateId,
                    expectedEnchantLevel,
                    scrollItemId,
                    scrollItemTemplateId,
                    supportItemId,
                    supportItemTemplateId,
                    ownerVerified,
                    deadline,
                    idempotencyKey,
                    initiator);
        }
    }
}
