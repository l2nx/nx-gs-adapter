package app.l2nx.gs.adapter.api.kafka.events.npc.model;

import app.l2nx.gs.adapter.api.domain.npc.NpcRespawnRule;
import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * {@code npcTemplateId} is the upsert key; {@code respawn} {@code null}: the source does not know the rule.
 *
 * <p>{@code nextRespawnAt} is the moment the game rolled, a random point inside the window when the rule has one.
 * {@code windowStartAt} is the window base (death + {@code delay}, or the schedule occurrence), so {@code nextRespawnAt}
 * lies in {@code [windowStartAt, windowStartAt + window]}; {@code null} when the source lost it. Both are set only with
 * {@link NpcRespawnStatus#DEAD}, {@code windowStartAt} only with a windowed rule; Gson bypasses the constructor's
 * checks, so consumers re-check.</p>
 */
public final class NpcRespawnEntry {

    private final int npcTemplateId;
    private final NpcRespawnStatus status;
    private final @Nullable NpcRespawnRule respawn;
    private final @Nullable Instant nextRespawnAt;
    private final @Nullable Instant windowStartAt;

    public NpcRespawnEntry(
            int npcTemplateId,
            NpcRespawnStatus status,
            @Nullable NpcRespawnRule respawn,
            @Nullable Instant nextRespawnAt,
            @Nullable Instant windowStartAt) {
        if (npcTemplateId <= 0) {
            throw new IllegalArgumentException("NpcRespawnEntry.npcTemplateId must be positive, got " + npcTemplateId);
        }
        this.status = Objects.requireNonNull(status, "NpcRespawnEntry.status is required");
        if (status != NpcRespawnStatus.DEAD && (nextRespawnAt != null || windowStartAt != null)) {
            throw new IllegalArgumentException(
                    "NpcRespawnEntry.nextRespawnAt and windowStartAt are only set when DEAD");
        }
        if (windowStartAt != null && (respawn == null || respawn.getWindow() == null)) {
            throw new IllegalArgumentException("NpcRespawnEntry.windowStartAt needs a respawn rule with a window");
        }
        this.npcTemplateId = npcTemplateId;
        this.respawn = respawn;
        this.nextRespawnAt = nextRespawnAt;
        this.windowStartAt = windowStartAt;
    }

    public int getNpcTemplateId() {
        return npcTemplateId;
    }

    public NpcRespawnStatus getStatus() {
        return status;
    }

    public @Nullable NpcRespawnRule getRespawn() {
        return respawn;
    }

    public @Nullable Instant getNextRespawnAt() {
        return nextRespawnAt;
    }

    public @Nullable Instant getWindowStartAt() {
        return windowStartAt;
    }

    public Builder toBuilder() {
        return new Builder()
                .npcTemplateId(npcTemplateId)
                .status(status)
                .respawn(respawn)
                .nextRespawnAt(nextRespawnAt)
                .windowStartAt(windowStartAt);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof NpcRespawnEntry)) return false;
        NpcRespawnEntry that = (NpcRespawnEntry) o;
        return npcTemplateId == that.npcTemplateId
                && status == that.status
                && Objects.equals(respawn, that.respawn)
                && Objects.equals(nextRespawnAt, that.nextRespawnAt)
                && Objects.equals(windowStartAt, that.windowStartAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(npcTemplateId, status, respawn, nextRespawnAt, windowStartAt);
    }

    @Override
    public String toString() {
        return "NpcRespawnEntry[npcTemplateId=" + npcTemplateId
                + ", status=" + status
                + ", respawn=" + respawn
                + ", nextRespawnAt=" + nextRespawnAt
                + ", windowStartAt=" + windowStartAt + "]";
    }

    public static final class Builder {
        private int npcTemplateId;
        private @Nullable NpcRespawnStatus status;
        private @Nullable NpcRespawnRule respawn;
        private @Nullable Instant nextRespawnAt;
        private @Nullable Instant windowStartAt;

        public Builder npcTemplateId(int npcTemplateId) {
            this.npcTemplateId = npcTemplateId;
            return this;
        }

        public Builder status(NpcRespawnStatus status) {
            this.status = status;
            return this;
        }

        public Builder respawn(@Nullable NpcRespawnRule respawn) {
            this.respawn = respawn;
            return this;
        }

        public Builder nextRespawnAt(@Nullable Instant nextRespawnAt) {
            this.nextRespawnAt = nextRespawnAt;
            return this;
        }

        public Builder windowStartAt(@Nullable Instant windowStartAt) {
            this.windowStartAt = windowStartAt;
            return this;
        }

        public NpcRespawnEntry build() {
            return new NpcRespawnEntry(npcTemplateId, status, respawn, nextRespawnAt, windowStartAt);
        }
    }
}
