package app.l2nx.gs.adapter.api.kafka.events.clan.division;

import app.l2nx.gs.adapter.api.kafka.events.clan.division.model.ClanDivisionPartType;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * One part of a division that a clan holds or misses. {@code npcId} is the boss's NPC template id when the host keeps
 * an access list per boss, {@code null} when one list covers every boss of that type in the division; always
 * {@code null} for {@link ClanDivisionPartType#SIEGE}.
 */
public final class ClanDivisionPart {

    private final ClanDivisionPartType type;
    private final @Nullable Integer npcId;

    public ClanDivisionPart(ClanDivisionPartType type, @Nullable Integer npcId) {
        this.type = Objects.requireNonNull(type, "ClanDivisionPart.type is required");
        if (npcId != null && type == ClanDivisionPartType.SIEGE) {
            throw new IllegalArgumentException("ClanDivisionPart.npcId must be null for SIEGE, got " + npcId);
        }
        if (npcId != null && npcId <= 0) {
            throw new IllegalArgumentException("ClanDivisionPart.npcId must be positive, got " + npcId);
        }
        this.npcId = npcId;
    }

    public ClanDivisionPartType getType() {
        return type;
    }

    public @Nullable Integer getNpcId() {
        return npcId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ClanDivisionPart)) return false;
        ClanDivisionPart that = (ClanDivisionPart) o;
        return type == that.type && Objects.equals(npcId, that.npcId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, npcId);
    }

    @Override
    public String toString() {
        return "ClanDivisionPart[type=" + type + ", npcId=" + npcId + "]";
    }
}
