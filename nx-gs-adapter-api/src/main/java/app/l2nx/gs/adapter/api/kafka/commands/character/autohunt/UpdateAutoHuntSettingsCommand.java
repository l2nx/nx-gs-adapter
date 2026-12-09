package app.l2nx.gs.adapter.api.kafka.commands.character.autohunt;

import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.NxCommand;
import app.l2nx.gs.adapter.api.kafka.commands.OwnerVerified;
import app.l2nx.gs.adapter.api.kafka.sync.db.character.model.AutoHuntSettings;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Replaces the character's auto hunt settings as a whole, running or not; a {@code null} concept must be one the server
 * lacks. The reply comes once the game reported the new state.
 */
public final class UpdateAutoHuntSettingsCommand implements OwnerVerified, NxCommand<AutoHuntResult> {

    private final long characterId;
    private final AutoHuntSettings settings;
    private final boolean ownerVerified;
    private final Instant deadline;
    private final UUID idempotencyKey;
    private final CommandInitiator initiator;

    public UpdateAutoHuntSettingsCommand(
            long characterId,
            AutoHuntSettings settings,
            boolean ownerVerified,
            Instant deadline,
            UUID idempotencyKey,
            CommandInitiator initiator) {
        this.characterId = characterId;
        this.settings = Objects.requireNonNull(settings, "settings");
        this.ownerVerified = ownerVerified;
        this.deadline = Objects.requireNonNull(deadline, "deadline");
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        this.initiator = Objects.requireNonNull(initiator, "initiator");
    }

    public long getCharacterId() {
        return characterId;
    }

    public AutoHuntSettings getSettings() {
        return settings;
    }

    @Override
    public boolean isOwnerVerified() {
        return ownerVerified;
    }

    public Instant getDeadline() {
        return deadline;
    }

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
                .settings(settings)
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
        if (!(o instanceof UpdateAutoHuntSettingsCommand)) return false;
        UpdateAutoHuntSettingsCommand that = (UpdateAutoHuntSettingsCommand) o;
        return characterId == that.characterId
                && Objects.equals(settings, that.settings)
                && ownerVerified == that.ownerVerified
                && Objects.equals(deadline, that.deadline)
                && Objects.equals(idempotencyKey, that.idempotencyKey)
                && Objects.equals(initiator, that.initiator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(characterId, settings, ownerVerified, deadline, idempotencyKey, initiator);
    }

    @Override
    public String toString() {
        return "UpdateAutoHuntSettingsCommand[characterId=" + characterId
                + ", settings=" + settings
                + ", ownerVerified=" + ownerVerified
                + ", deadline=" + deadline
                + ", idempotencyKey=" + idempotencyKey + ", initiator=" + initiator + "]";
    }

    public static final class Builder {
        private long characterId;
        private @Nullable AutoHuntSettings settings;
        private boolean ownerVerified;
        private @Nullable Instant deadline;
        private @Nullable UUID idempotencyKey;
        private @Nullable CommandInitiator initiator;

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder settings(@Nullable AutoHuntSettings settings) {
            this.settings = settings;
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

        public UpdateAutoHuntSettingsCommand build() {
            return new UpdateAutoHuntSettingsCommand(
                    characterId, settings, ownerVerified, deadline, idempotencyKey, initiator);
        }
    }
}
