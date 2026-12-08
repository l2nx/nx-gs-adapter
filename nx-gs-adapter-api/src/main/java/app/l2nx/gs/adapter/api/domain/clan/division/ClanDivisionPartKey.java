package app.l2nx.gs.adapter.api.domain.clan.division;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Identifies a part within its division. {@code npcId} is the boss's NPC template id when the host keeps an access list
 * per boss, {@code null} when one list covers every boss of that type; always {@code null} for
 * {@link ClanDivisionPartType#SIEGE}.
 */
public final class ClanDivisionPartKey {

    private final ClanDivisionPartType type;
    private final @Nullable Integer npcId;

    public ClanDivisionPartKey(ClanDivisionPartType type, @Nullable Integer npcId) {
        this.type = Objects.requireNonNull(type, "ClanDivisionPartKey.type is required");
        if (npcId != null && type == ClanDivisionPartType.SIEGE) {
            throw new IllegalArgumentException("ClanDivisionPartKey.npcId must be null for SIEGE, got " + npcId);
        }
        if (npcId != null && npcId <= 0) {
            throw new IllegalArgumentException("ClanDivisionPartKey.npcId must be positive, got " + npcId);
        }
        this.npcId = npcId;
    }

    public ClanDivisionPartType getType() {
        return type;
    }

    public @Nullable Integer getNpcId() {
        return npcId;
    }

    public Builder toBuilder() {
        return new Builder().type(type).npcId(npcId);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ClanDivisionPartKey)) return false;
        ClanDivisionPartKey that = (ClanDivisionPartKey) o;
        return type == that.type && Objects.equals(npcId, that.npcId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, npcId);
    }

    @Override
    public String toString() {
        return "ClanDivisionPartKey[type=" + type + ", npcId=" + npcId + "]";
    }

    public static final class Builder {
        private @Nullable ClanDivisionPartType type;
        private @Nullable Integer npcId;

        public Builder type(ClanDivisionPartType type) {
            this.type = type;
            return this;
        }

        public Builder npcId(@Nullable Integer npcId) {
            this.npcId = npcId;
            return this;
        }

        public ClanDivisionPartKey build() {
            return new ClanDivisionPartKey(type, npcId);
        }
    }
}
