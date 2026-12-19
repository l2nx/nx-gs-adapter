package app.l2nx.gs.adapter.api.kafka.commands.mail;

import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import app.l2nx.gs.adapter.api.kafka.commands.mail.model.PlayerMailItem;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Mail from a character to another, optionally cash on delivery; all-or-nothing, idempotent per {@code idempotencyKey}.
 * The game decides its own limits; a list it would silently empty is refused before any packet. Refusals carry
 * {@link MailRefusal#REASON}. Gson bypasses the constructor, so the handler re-validates.
 */
public final class SendPlayerMailCommand implements OwnerVerified, NxCommand<SendPlayerMailResult> {

    private final long characterId;
    private final String receiverName;
    private final @Nullable Long receiverCharacterId;
    private final String title;
    private final @Nullable String body;
    private final List<PlayerMailItem> items;
    private final @Nullable Long adena;
    private final @Nullable Long codAdena;
    private final boolean ownerVerified;
    private final Instant deadline;
    private final UUID idempotencyKey;
    private final CommandInitiator initiator;

    public SendPlayerMailCommand(
            long characterId,
            String receiverName,
            @Nullable Long receiverCharacterId,
            String title,
            @Nullable String body,
            @Nullable List<PlayerMailItem> items,
            @Nullable Long adena,
            @Nullable Long codAdena,
            boolean ownerVerified,
            Instant deadline,
            UUID idempotencyKey,
            CommandInitiator initiator) {
        if (characterId <= 0) {
            throw new IllegalArgumentException("characterId must be positive (got " + characterId + ")");
        }
        if (receiverName == null || receiverName.trim().isEmpty()) {
            throw new IllegalArgumentException("receiverName must not be blank");
        }
        if (receiverCharacterId != null && receiverCharacterId <= 0) {
            throw new IllegalArgumentException(
                    "receiverCharacterId must be positive when present (got " + receiverCharacterId + ")");
        }
        if (title == null) {
            throw new IllegalArgumentException("title is required");
        }
        if (adena != null && adena <= 0) {
            throw new IllegalArgumentException("adena must be positive when present (got " + adena + ")");
        }
        if (codAdena != null && codAdena <= 0) {
            throw new IllegalArgumentException("codAdena must be positive when present (got " + codAdena + ")");
        }
        if (items != null) {
            requireDistinct(items);
        }
        this.characterId = characterId;
        this.receiverName = receiverName;
        this.receiverCharacterId = receiverCharacterId;
        this.title = title;
        this.body = body;
        this.items = MailLists.freeze(items);
        this.adena = adena;
        this.codAdena = codAdena;
        this.ownerVerified = ownerVerified;
        this.deadline = Objects.requireNonNull(deadline, "deadline");
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        this.initiator = Objects.requireNonNull(initiator, "initiator");
    }

    /** The sender: items and adena are taken from this character; it need not be online. */
    public long getCharacterId() {
        return characterId;
    }

    /** Names the receiver, as in the client's packet. */
    public String getReceiverName() {
        return receiverName;
    }

    /**
     * The character the player chose. A host that can resolve names answers {@code RECEIVER_NOT_FOUND} when
     * {@link #getReceiverName() receiverName} now belongs to another character; a host that sees only names ignores it.
     */
    public @Nullable Long getReceiverCharacterId() {
        return receiverCharacterId;
    }

    public String getTitle() {
        return title;
    }

    /** {@code null} is an empty body. */
    public @Nullable String getBody() {
        return body;
    }

    /** Empty for a mail without items; no instance is named twice, and adena is never listed here. */
    public List<PlayerMailItem> getItems() {
        return items;
    }

    /** Attached adena; counts as one attachment line for the game's limit and fee. */
    public @Nullable Long getAdena() {
        return adena;
    }

    /** Cash on delivery the receiver pays on accept; {@code null} = none. */
    public @Nullable Long getCodAdena() {
        return codAdena;
    }

    /** {@code true} relaxes only the device-bound item lock. */
    @Override
    public boolean isOwnerVerified() {
        return ownerVerified;
    }

    /**
     * Checked only before the host acts: past it the host refuses with {@code COMMAND_EXPIRED}; once the packet may
     * have been sent the real outcome is answered even past the deadline.
     */
    public Instant getDeadline() {
        return deadline;
    }

    /** Stable across retries, unlike {@code correlationId} (one attempt); the host deduplicates and replays by it. */
    public UUID getIdempotencyKey() {
        return idempotencyKey;
    }

    @Override
    public CommandInitiator getInitiator() {
        return initiator;
    }

    private static void requireDistinct(List<PlayerMailItem> items) {
        Set<Long> seenItemIds = new HashSet<>();
        for (PlayerMailItem item : items) {
            if (item == null) {
                throw new IllegalArgumentException("items must not contain null elements");
            }
            if (!seenItemIds.add(item.getItemId())) {
                throw new IllegalArgumentException("items must not repeat itemId (duplicate " + item.getItemId() + ")");
            }
        }
    }

    public Builder toBuilder() {
        return new Builder()
                .characterId(characterId)
                .receiverName(receiverName)
                .receiverCharacterId(receiverCharacterId)
                .title(title)
                .body(body)
                .items(items)
                .adena(adena)
                .codAdena(codAdena)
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
        if (!(o instanceof SendPlayerMailCommand)) return false;
        SendPlayerMailCommand that = (SendPlayerMailCommand) o;
        return characterId == that.characterId
                && ownerVerified == that.ownerVerified
                && Objects.equals(receiverName, that.receiverName)
                && Objects.equals(receiverCharacterId, that.receiverCharacterId)
                && Objects.equals(title, that.title)
                && Objects.equals(body, that.body)
                && Objects.equals(items, that.items)
                && Objects.equals(adena, that.adena)
                && Objects.equals(codAdena, that.codAdena)
                && Objects.equals(deadline, that.deadline)
                && Objects.equals(idempotencyKey, that.idempotencyKey)
                && Objects.equals(initiator, that.initiator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                characterId,
                receiverName,
                receiverCharacterId,
                title,
                body,
                items,
                adena,
                codAdena,
                ownerVerified,
                deadline,
                idempotencyKey,
                initiator);
    }

    @Override
    public String toString() {
        return "SendPlayerMailCommand[characterId=" + characterId + ", receiverName=" + receiverName
                + ", receiverCharacterId=" + receiverCharacterId + ", title=" + title + ", body=" + body + ", items="
                + items + ", adena=" + adena + ", codAdena=" + codAdena + ", ownerVerified=" + ownerVerified
                + ", deadline=" + deadline + ", idempotencyKey=" + idempotencyKey + ", initiator=" + initiator + "]";
    }

    public static final class Builder {
        private long characterId;
        private @Nullable String receiverName;
        private @Nullable Long receiverCharacterId;
        private @Nullable String title;
        private @Nullable String body;
        private @Nullable List<PlayerMailItem> items;
        private @Nullable Long adena;
        private @Nullable Long codAdena;
        private boolean ownerVerified;
        private @Nullable Instant deadline;
        private @Nullable UUID idempotencyKey;
        private @Nullable CommandInitiator initiator;

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder receiverName(@Nullable String receiverName) {
            this.receiverName = receiverName;
            return this;
        }

        public Builder receiverCharacterId(@Nullable Long receiverCharacterId) {
            this.receiverCharacterId = receiverCharacterId;
            return this;
        }

        public Builder title(@Nullable String title) {
            this.title = title;
            return this;
        }

        public Builder body(@Nullable String body) {
            this.body = body;
            return this;
        }

        public Builder items(@Nullable List<PlayerMailItem> items) {
            this.items = items;
            return this;
        }

        public Builder adena(@Nullable Long adena) {
            this.adena = adena;
            return this;
        }

        public Builder codAdena(@Nullable Long codAdena) {
            this.codAdena = codAdena;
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

        public SendPlayerMailCommand build() {
            return new SendPlayerMailCommand(
                    characterId,
                    receiverName,
                    receiverCharacterId,
                    title,
                    body,
                    items,
                    adena,
                    codAdena,
                    ownerVerified,
                    deadline,
                    idempotencyKey,
                    initiator);
        }
    }
}
