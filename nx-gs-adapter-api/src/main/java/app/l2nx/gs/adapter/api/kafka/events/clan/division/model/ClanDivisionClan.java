package app.l2nx.gs.adapter.api.kafka.events.clan.division.model;

import app.l2nx.gs.adapter.api.domain.clan.division.ClanDivisionPartKey;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * A clan holding at least one part of a division; {@code missing} holds the keys of the parts it lacks, empty for a
 * member, non-empty for a partial clan.
 */
public final class ClanDivisionClan {

    private final long clanId;
    private final List<ClanDivisionPartKey> missing;

    public ClanDivisionClan(long clanId, @Nullable List<ClanDivisionPartKey> missing) {
        if (clanId <= 0) {
            throw new IllegalArgumentException("ClanDivisionClan.clanId must be positive, got " + clanId);
        }
        this.clanId = clanId;
        this.missing = copyMissing(clanId, missing);
    }

    private static List<ClanDivisionPartKey> copyMissing(long clanId, @Nullable List<ClanDivisionPartKey> missing) {
        if (missing == null || missing.isEmpty()) {
            return Collections.<ClanDivisionPartKey>emptyList();
        }
        Set<ClanDivisionPartKey> seen = new HashSet<ClanDivisionPartKey>();
        for (ClanDivisionPartKey key : missing) {
            if (key == null) {
                throw new IllegalArgumentException("ClanDivisionClan.missing of " + clanId + " contains null");
            }
            if (!seen.add(key)) {
                throw new IllegalArgumentException("ClanDivisionClan.missing of " + clanId + " repeats " + key);
            }
        }
        return Collections.unmodifiableList(new ArrayList<ClanDivisionPartKey>(missing));
    }

    public long getClanId() {
        return clanId;
    }

    public List<ClanDivisionPartKey> getMissing() {
        return missing;
    }

    public Builder toBuilder() {
        return new Builder().clanId(clanId).missing(missing);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ClanDivisionClan)) return false;
        ClanDivisionClan that = (ClanDivisionClan) o;
        return clanId == that.clanId && missing.equals(that.missing);
    }

    @Override
    public int hashCode() {
        return Objects.hash(clanId, missing);
    }

    @Override
    public String toString() {
        return "ClanDivisionClan[clanId=" + clanId + ", missing=" + missing + "]";
    }

    public static final class Builder {
        private long clanId;
        private @Nullable List<ClanDivisionPartKey> missing;

        public Builder clanId(long clanId) {
            this.clanId = clanId;
            return this;
        }

        public Builder missing(@Nullable List<ClanDivisionPartKey> missing) {
            this.missing = missing;
            return this;
        }

        public ClanDivisionClan build() {
            return new ClanDivisionClan(clanId, missing);
        }
    }
}
