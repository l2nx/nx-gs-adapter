package app.l2nx.gs.adapter.api.kafka.commands.item.use;

import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Names the wanted state: a host answers {@code OK} and sends no packet when the item is already in it, so a retry is
 * safe. Gson bypasses the constructor, so the host re-validates and refuses a malformed payload with
 * {@code VALIDATION_FAILED}.
 */
public final class SetItemEquippedCommand implements OwnerVerified, NxCommand<SetItemEquippedResult> {

    private final long characterId;
    private final long itemId;
    private final long itemTemplateId;
    private final boolean equipped;
    private final boolean ownerVerified;
    private final Instant deadline;
    private final UUID idempotencyKey;
    private final CommandInitiator initiator;

    public SetItemEquippedCommand(
            long characterId,
            long itemId,
            long itemTemplateId,
            boolean equipped,
            boolean ownerVerified,
            Instant deadline,
            UUID idempotencyKey,
            CommandInitiator initiator) {
        ItemUseArguments.requirePositive(characterId, "characterId");
        ItemUseArguments.requirePositive(itemId, "itemId");
        ItemUseArguments.requirePositive(itemTemplateId, "itemTemplateId");
        this.characterId = characterId;
        this.itemId = itemId;
        this.itemTemplateId = itemTemplateId;
        this.equipped = equipped;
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

    public boolean isEquipped() {
        return equipped;
    }

    /** Opens nothing: as in the game client, an item lock does not stop this command. */
    @Override
    public boolean isOwnerVerified() {
        return ownerVerified;
    }

    /** Checked only before the host acts; later it answers the real outcome even past the deadline. */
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
                .equipped(equipped)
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
        if (!(o instanceof SetItemEquippedCommand)) return false;
        SetItemEquippedCommand that = (SetItemEquippedCommand) o;
        return characterId == that.characterId
                && itemId == that.itemId
                && itemTemplateId == that.itemTemplateId
                && equipped == that.equipped
                && ownerVerified == that.ownerVerified
                && Objects.equals(deadline, that.deadline)
                && Objects.equals(idempotencyKey, that.idempotencyKey)
                && Objects.equals(initiator, that.initiator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                characterId, itemId, itemTemplateId, equipped, ownerVerified, deadline, idempotencyKey, initiator);
    }

    @Override
    public String toString() {
        return "SetItemEquippedCommand[characterId=" + characterId
                + ", itemId=" + itemId
                + ", itemTemplateId=" + itemTemplateId
                + ", equipped=" + equipped
                + ", ownerVerified=" + ownerVerified
                + ", deadline=" + deadline
                + ", idempotencyKey=" + idempotencyKey
                + ", initiator=" + initiator + "]";
    }

    public static final class Builder {
        private long characterId;
        private long itemId;
        private long itemTemplateId;
        private boolean equipped;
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

        public Builder equipped(boolean equipped) {
            this.equipped = equipped;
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

        public SetItemEquippedCommand build() {
            return new SetItemEquippedCommand(
                    characterId, itemId, itemTemplateId, equipped, ownerVerified, deadline, idempotencyKey, initiator);
        }
    }
}
