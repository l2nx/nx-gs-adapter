package app.l2nx.gs.adapter.api.kafka.commands.item.enchant;

import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Which items of the character the chosen scroll (and support item) can enchant now, and with what chance: the
 * engine's own pre-attempt check and chance calculation, without a roll. Read-only: no idempotency key, nothing
 * stored, a retry asks again. Refusals carry an {@link EnchantItemRefusal#REASON}. The named instance ids are pairwise
 * distinct. Gson bypasses the constructor, so the host re-validates and refuses a malformed payload with
 * {@code VALIDATION_FAILED}.
 */
public final class ListEnchantTargetsCommand implements OwnerVerified, NxCommand<ListEnchantTargetsResult> {

    private final long characterId;
    private final long scrollItemId;
    private final long scrollItemTemplateId;
    private final @Nullable Long supportItemId;
    private final @Nullable Long supportItemTemplateId;
    private final @Nullable Long itemId;
    private final @Nullable Long itemTemplateId;
    private final boolean ownerVerified;
    private final Instant deadline;
    private final CommandInitiator initiator;

    public ListEnchantTargetsCommand(
            long characterId,
            long scrollItemId,
            long scrollItemTemplateId,
            @Nullable Long supportItemId,
            @Nullable Long supportItemTemplateId,
            @Nullable Long itemId,
            @Nullable Long itemTemplateId,
            boolean ownerVerified,
            Instant deadline,
            CommandInitiator initiator) {
        EnchantArguments.requirePositive(characterId, "characterId");
        EnchantArguments.requirePositive(scrollItemId, "scrollItemId");
        EnchantArguments.requirePositive(scrollItemTemplateId, "scrollItemTemplateId");
        EnchantArguments.requirePair(supportItemId, supportItemTemplateId, "supportItemId", "supportItemTemplateId");
        EnchantArguments.requirePair(itemId, itemTemplateId, "itemId", "itemTemplateId");
        EnchantArguments.requireDistinct(itemId, scrollItemId, supportItemId);
        this.characterId = characterId;
        this.scrollItemId = scrollItemId;
        this.scrollItemTemplateId = scrollItemTemplateId;
        this.supportItemId = supportItemId;
        this.supportItemTemplateId = supportItemTemplateId;
        this.itemId = itemId;
        this.itemTemplateId = itemTemplateId;
        this.ownerVerified = ownerVerified;
        this.deadline = Objects.requireNonNull(deadline, "deadline");
        this.initiator = Objects.requireNonNull(initiator, "initiator");
    }

    public long getCharacterId() {
        return characterId;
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

    /**
     * The item the player picked, set exactly with {@link #getItemTemplateId()}: the result then holds at most that
     * item. {@code null}: every target.
     */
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
                .scrollItemId(scrollItemId)
                .scrollItemTemplateId(scrollItemTemplateId)
                .supportItemId(supportItemId)
                .supportItemTemplateId(supportItemTemplateId)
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
        if (!(o instanceof ListEnchantTargetsCommand)) return false;
        ListEnchantTargetsCommand that = (ListEnchantTargetsCommand) o;
        return characterId == that.characterId
                && scrollItemId == that.scrollItemId
                && scrollItemTemplateId == that.scrollItemTemplateId
                && ownerVerified == that.ownerVerified
                && Objects.equals(supportItemId, that.supportItemId)
                && Objects.equals(supportItemTemplateId, that.supportItemTemplateId)
                && Objects.equals(itemId, that.itemId)
                && Objects.equals(itemTemplateId, that.itemTemplateId)
                && Objects.equals(deadline, that.deadline)
                && Objects.equals(initiator, that.initiator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                characterId,
                scrollItemId,
                scrollItemTemplateId,
                supportItemId,
                supportItemTemplateId,
                itemId,
                itemTemplateId,
                ownerVerified,
                deadline,
                initiator);
    }

    @Override
    public String toString() {
        return "ListEnchantTargetsCommand[characterId=" + characterId
                + ", scrollItemId=" + scrollItemId
                + ", scrollItemTemplateId=" + scrollItemTemplateId
                + ", supportItemId=" + supportItemId
                + ", supportItemTemplateId=" + supportItemTemplateId
                + ", itemId=" + itemId
                + ", itemTemplateId=" + itemTemplateId
                + ", ownerVerified=" + ownerVerified
                + ", deadline=" + deadline
                + ", initiator=" + initiator + "]";
    }

    public static final class Builder {
        private long characterId;
        private long scrollItemId;
        private long scrollItemTemplateId;
        private @Nullable Long supportItemId;
        private @Nullable Long supportItemTemplateId;
        private @Nullable Long itemId;
        private @Nullable Long itemTemplateId;
        private boolean ownerVerified;
        private @Nullable Instant deadline;
        private @Nullable CommandInitiator initiator;

        public Builder characterId(long characterId) {
            this.characterId = characterId;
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

        public ListEnchantTargetsCommand build() {
            return new ListEnchantTargetsCommand(
                    characterId,
                    scrollItemId,
                    scrollItemTemplateId,
                    supportItemId,
                    supportItemTemplateId,
                    itemId,
                    itemTemplateId,
                    ownerVerified,
                    deadline,
                    initiator);
        }
    }
}
