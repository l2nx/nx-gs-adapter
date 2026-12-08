package app.l2nx.gs.adapter.api.kafka.events.clan.division.model;

import app.l2nx.gs.adapter.api.domain.clan.division.ClanDivisionPartKey;
import app.l2nx.gs.adapter.api.domain.clan.division.ClanDivisionPartType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * One part of a division, identified by {@link #key()}, with what it opens: {@code castleIds} are the castles whose
 * sieges belong to a {@link ClanDivisionPartType#SIEGE} part, {@code npcIds} the NPC template ids of the bosses a
 * shared boss list ({@code npcId = null}) covers. Both lists are empty on every other part, and empty when there is
 * nothing to name.
 */
public final class ClanDivisionPart {

    private final ClanDivisionPartType type;
    private final @Nullable Integer npcId;
    private final List<Integer> castleIds;
    private final List<Integer> npcIds;

    public ClanDivisionPart(
            ClanDivisionPartType type,
            @Nullable Integer npcId,
            @Nullable List<Integer> castleIds,
            @Nullable List<Integer> npcIds) {
        ClanDivisionPartKey key = new ClanDivisionPartKey(type, npcId);
        this.type = key.getType();
        this.npcId = key.getNpcId();
        this.castleIds = copyIds("castleIds", castleIds);
        this.npcIds = copyIds("npcIds", npcIds);
        if (!this.castleIds.isEmpty() && type != ClanDivisionPartType.SIEGE) {
            throw new IllegalArgumentException("ClanDivisionPart.castleIds must be empty for " + type);
        }
        if (!this.npcIds.isEmpty() && (type == ClanDivisionPartType.SIEGE || npcId != null)) {
            throw new IllegalArgumentException(
                    "ClanDivisionPart.npcIds must be empty for " + type + " with npcId " + npcId);
        }
    }

    private static List<Integer> copyIds(String field, @Nullable List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.<Integer>emptyList();
        }
        Set<Integer> seen = new HashSet<Integer>();
        for (Integer id : ids) {
            if (id == null || id <= 0) {
                throw new IllegalArgumentException("ClanDivisionPart." + field + " must hold positive ids, got " + id);
            }
            if (!seen.add(id)) {
                throw new IllegalArgumentException("ClanDivisionPart." + field + " repeats " + id);
            }
        }
        return Collections.unmodifiableList(new ArrayList<Integer>(ids));
    }

    public ClanDivisionPartType getType() {
        return type;
    }

    public @Nullable Integer getNpcId() {
        return npcId;
    }

    public List<Integer> getCastleIds() {
        return castleIds;
    }

    public List<Integer> getNpcIds() {
        return npcIds;
    }

    public ClanDivisionPartKey key() {
        return new ClanDivisionPartKey(type, npcId);
    }

    public Builder toBuilder() {
        return new Builder().type(type).npcId(npcId).castleIds(castleIds).npcIds(npcIds);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ClanDivisionPart)) return false;
        ClanDivisionPart that = (ClanDivisionPart) o;
        return type == that.type
                && Objects.equals(npcId, that.npcId)
                && castleIds.equals(that.castleIds)
                && npcIds.equals(that.npcIds);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, npcId, castleIds, npcIds);
    }

    @Override
    public String toString() {
        return "ClanDivisionPart[type=" + type
                + ", npcId=" + npcId
                + ", castleIds=" + castleIds
                + ", npcIds=" + npcIds + "]";
    }

    public static final class Builder {
        private @Nullable ClanDivisionPartType type;
        private @Nullable Integer npcId;
        private @Nullable List<Integer> castleIds;
        private @Nullable List<Integer> npcIds;

        public Builder type(ClanDivisionPartType type) {
            this.type = type;
            return this;
        }

        public Builder npcId(@Nullable Integer npcId) {
            this.npcId = npcId;
            return this;
        }

        public Builder castleIds(@Nullable List<Integer> castleIds) {
            this.castleIds = castleIds;
            return this;
        }

        public Builder npcIds(@Nullable List<Integer> npcIds) {
            this.npcIds = npcIds;
            return this;
        }

        public ClanDivisionPart build() {
            return new ClanDivisionPart(type, npcId, castleIds, npcIds);
        }
    }
}
