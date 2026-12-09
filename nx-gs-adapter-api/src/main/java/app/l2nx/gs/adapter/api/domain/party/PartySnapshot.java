package app.l2nx.gs.adapter.api.domain.party;

import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * {@code partyId} (host UUIDv7) is stable across leader changes, new after a disband or a restart;
 * {@code leaderCharacterId} {@code null} = unknown. Gson bypasses the constructor, so a consumer re-checks.
 */
public final class PartySnapshot {

    private final UUID partyId;
    private final @Nullable Long leaderCharacterId;

    public PartySnapshot(UUID partyId, @Nullable Long leaderCharacterId) {
        if (leaderCharacterId != null && leaderCharacterId <= 0L) {
            throw new IllegalArgumentException("leaderCharacterId must be positive, got " + leaderCharacterId);
        }
        this.partyId = Objects.requireNonNull(partyId, "PartySnapshot.partyId is required");
        this.leaderCharacterId = leaderCharacterId;
    }

    public UUID getPartyId() {
        return partyId;
    }

    public @Nullable Long getLeaderCharacterId() {
        return leaderCharacterId;
    }

    public Builder toBuilder() {
        return new Builder().partyId(partyId).leaderCharacterId(leaderCharacterId);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PartySnapshot)) return false;
        PartySnapshot that = (PartySnapshot) o;
        return partyId.equals(that.partyId) && Objects.equals(leaderCharacterId, that.leaderCharacterId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(partyId, leaderCharacterId);
    }

    @Override
    public String toString() {
        return "PartySnapshot[partyId=" + partyId + ", leaderCharacterId=" + leaderCharacterId + "]";
    }

    public static final class Builder {
        private @Nullable UUID partyId;
        private @Nullable Long leaderCharacterId;

        public Builder partyId(UUID partyId) {
            this.partyId = partyId;
            return this;
        }

        public Builder leaderCharacterId(@Nullable Long leaderCharacterId) {
            this.leaderCharacterId = leaderCharacterId;
            return this;
        }

        public PartySnapshot build() {
            return new PartySnapshot(partyId, leaderCharacterId);
        }
    }
}
