package app.l2nx.gs.adapter.api.kafka.events.clan.division;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/** A clan holding at least one part of a division; empty {@code missing} means a member, non-empty a partial clan. */
public final class ClanDivisionClan {

    private final long clanId;
    private final List<ClanDivisionPart> missing;

    public ClanDivisionClan(long clanId, @Nullable List<ClanDivisionPart> missing) {
        if (clanId <= 0) {
            throw new IllegalArgumentException("ClanDivisionClan.clanId must be positive, got " + clanId);
        }
        this.clanId = clanId;
        this.missing = copyMissing(clanId, missing);
    }

    private static List<ClanDivisionPart> copyMissing(long clanId, @Nullable List<ClanDivisionPart> missing) {
        if (missing == null || missing.isEmpty()) {
            return Collections.<ClanDivisionPart>emptyList();
        }
        Set<ClanDivisionPart> seen = new HashSet<ClanDivisionPart>();
        for (ClanDivisionPart part : missing) {
            if (part == null) {
                throw new IllegalArgumentException("ClanDivisionClan.missing of " + clanId + " contains null");
            }
            if (!seen.add(part)) {
                throw new IllegalArgumentException("ClanDivisionClan.missing of " + clanId + " repeats " + part);
            }
        }
        return Collections.unmodifiableList(new ArrayList<ClanDivisionPart>(missing));
    }

    public long getClanId() {
        return clanId;
    }

    public List<ClanDivisionPart> getMissing() {
        return missing;
    }

    public boolean isMember() {
        return missing.isEmpty();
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
}
