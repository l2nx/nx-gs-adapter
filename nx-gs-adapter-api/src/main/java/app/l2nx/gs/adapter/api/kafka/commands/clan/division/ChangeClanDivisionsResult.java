package app.l2nx.gs.adapter.api.kafka.commands.clan.division;

import app.l2nx.gs.adapter.api.kafka.commands.clan.division.model.ClanDivisionPartRef;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Every part the clan holds after the change, for the caller's reply only: the platform mirror changes from the next
 * {@code ClanDivisionSnapshotEvent}.
 */
public final class ChangeClanDivisionsResult {

    private final long clanId;
    private final List<ClanDivisionPartRef> parts;

    public ChangeClanDivisionsResult(long clanId, @Nullable List<ClanDivisionPartRef> parts) {
        this.clanId = clanId;
        this.parts = parts == null || parts.isEmpty()
                ? Collections.<ClanDivisionPartRef>emptyList()
                : Collections.unmodifiableList(new ArrayList<ClanDivisionPartRef>(parts));
    }

    public long getClanId() {
        return clanId;
    }

    public List<ClanDivisionPartRef> getParts() {
        return parts;
    }

    public Builder toBuilder() {
        return new Builder().clanId(clanId).parts(parts);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ChangeClanDivisionsResult)) return false;
        ChangeClanDivisionsResult that = (ChangeClanDivisionsResult) o;
        return clanId == that.clanId && Objects.equals(parts, that.parts);
    }

    @Override
    public int hashCode() {
        return Objects.hash(clanId, parts);
    }

    @Override
    public String toString() {
        return "ChangeClanDivisionsResult[clanId=" + clanId + ", parts=" + parts + "]";
    }

    public static final class Builder {
        private long clanId;
        private @Nullable List<ClanDivisionPartRef> parts;

        public Builder clanId(long clanId) {
            this.clanId = clanId;
            return this;
        }

        public Builder parts(@Nullable List<ClanDivisionPartRef> parts) {
            this.parts = parts;
            return this;
        }

        public ChangeClanDivisionsResult build() {
            return new ChangeClanDivisionsResult(clanId, parts);
        }
    }
}
