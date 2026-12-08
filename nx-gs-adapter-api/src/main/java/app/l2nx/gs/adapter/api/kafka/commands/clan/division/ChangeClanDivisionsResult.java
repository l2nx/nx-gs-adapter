package app.l2nx.gs.adapter.api.kafka.commands.clan.division;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * The clan's divisions after the change, for the caller's reply only: the platform mirror changes from the next
 * {@code ClanDivisionSnapshotEvent}.
 */
public final class ChangeClanDivisionsResult {

    private final long clanId;
    private final Set<String> divisionCodes;

    public ChangeClanDivisionsResult(long clanId, @Nullable Set<String> divisionCodes) {
        this.clanId = clanId;
        this.divisionCodes = divisionCodes == null || divisionCodes.isEmpty()
                ? Collections.<String>emptySet()
                : Collections.unmodifiableSet(new LinkedHashSet<String>(divisionCodes));
    }

    public long getClanId() {
        return clanId;
    }

    public Set<String> getDivisionCodes() {
        return divisionCodes;
    }

    public Builder toBuilder() {
        return new Builder().clanId(clanId).divisionCodes(divisionCodes);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ChangeClanDivisionsResult)) return false;
        ChangeClanDivisionsResult that = (ChangeClanDivisionsResult) o;
        return clanId == that.clanId && Objects.equals(divisionCodes, that.divisionCodes);
    }

    @Override
    public int hashCode() {
        return Objects.hash(clanId, divisionCodes);
    }

    @Override
    public String toString() {
        return "ChangeClanDivisionsResult[clanId=" + clanId + ", divisionCodes=" + divisionCodes + "]";
    }

    public static final class Builder {
        private long clanId;
        private @Nullable Set<String> divisionCodes;

        public Builder clanId(long clanId) {
            this.clanId = clanId;
            return this;
        }

        public Builder divisionCodes(@Nullable Set<String> divisionCodes) {
            this.divisionCodes = divisionCodes;
            return this;
        }

        public ChangeClanDivisionsResult build() {
            return new ChangeClanDivisionsResult(clanId, divisionCodes);
        }
    }
}
