package app.l2nx.gs.adapter.api.domain.command.channel;

import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * {@code commandChannelId} (host UUIDv7) is stable across leader changes, new after a disband or a restart;
 * {@code leaderCharacterId} {@code null} = unknown. Gson bypasses the constructor, so a consumer re-checks.
 */
public final class CommandChannelSnapshot {

    private final UUID commandChannelId;
    private final @Nullable Long leaderCharacterId;

    public CommandChannelSnapshot(UUID commandChannelId, @Nullable Long leaderCharacterId) {
        if (leaderCharacterId != null && leaderCharacterId <= 0L) {
            throw new IllegalArgumentException("leaderCharacterId must be positive, got " + leaderCharacterId);
        }
        this.commandChannelId =
                Objects.requireNonNull(commandChannelId, "CommandChannelSnapshot.commandChannelId is required");
        this.leaderCharacterId = leaderCharacterId;
    }

    public UUID getCommandChannelId() {
        return commandChannelId;
    }

    public @Nullable Long getLeaderCharacterId() {
        return leaderCharacterId;
    }

    public Builder toBuilder() {
        return new Builder().commandChannelId(commandChannelId).leaderCharacterId(leaderCharacterId);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CommandChannelSnapshot)) return false;
        CommandChannelSnapshot that = (CommandChannelSnapshot) o;
        return commandChannelId.equals(that.commandChannelId)
                && Objects.equals(leaderCharacterId, that.leaderCharacterId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(commandChannelId, leaderCharacterId);
    }

    @Override
    public String toString() {
        return "CommandChannelSnapshot[commandChannelId=" + commandChannelId + ", leaderCharacterId="
                + leaderCharacterId + "]";
    }

    public static final class Builder {
        private @Nullable UUID commandChannelId;
        private @Nullable Long leaderCharacterId;

        public Builder commandChannelId(UUID commandChannelId) {
            this.commandChannelId = commandChannelId;
            return this;
        }

        public Builder leaderCharacterId(@Nullable Long leaderCharacterId) {
            this.leaderCharacterId = leaderCharacterId;
            return this;
        }

        public CommandChannelSnapshot build() {
            return new CommandChannelSnapshot(commandChannelId, leaderCharacterId);
        }
    }
}
