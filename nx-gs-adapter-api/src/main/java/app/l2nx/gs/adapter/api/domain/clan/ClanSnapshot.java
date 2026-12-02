package app.l2nx.gs.adapter.api.domain.clan;

import app.l2nx.gs.adapter.api.domain.alliance.AllianceSnapshot;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * A clan as it was at the moment of an event; the name keeps its history after the clan is disbanded and its object id
 * reused. {@code null} name: the source does not know it. {@code null} alliance: no alliance, or the source does not
 * know it.
 */
public final class ClanSnapshot {

    private final long clanId;
    private final @Nullable String name;
    private final @Nullable AllianceSnapshot alliance;

    public ClanSnapshot(long clanId, @Nullable String name, @Nullable AllianceSnapshot alliance) {
        if (clanId <= 0L) {
            throw new IllegalArgumentException("clanId must be positive, got " + clanId);
        }
        this.clanId = clanId;
        this.name = name == null || name.trim().isEmpty() ? null : name.trim();
        this.alliance = alliance;
    }

    public long getClanId() {
        return clanId;
    }

    public @Nullable String getName() {
        return name;
    }

    public @Nullable AllianceSnapshot getAlliance() {
        return alliance;
    }

    public Builder toBuilder() {
        return new Builder().clanId(clanId).name(name).alliance(alliance);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ClanSnapshot)) return false;
        ClanSnapshot that = (ClanSnapshot) o;
        return clanId == that.clanId && Objects.equals(name, that.name) && Objects.equals(alliance, that.alliance);
    }

    @Override
    public int hashCode() {
        return Objects.hash(clanId, name, alliance);
    }

    @Override
    public String toString() {
        return "ClanSnapshot[clanId=" + clanId + ", name=" + name + ", alliance=" + alliance + "]";
    }

    public static final class Builder {
        private long clanId;
        private @Nullable String name;
        private @Nullable AllianceSnapshot alliance;

        public Builder clanId(long clanId) {
            this.clanId = clanId;
            return this;
        }

        public Builder name(@Nullable String name) {
            this.name = name;
            return this;
        }

        public Builder alliance(@Nullable AllianceSnapshot alliance) {
            this.alliance = alliance;
            return this;
        }

        public ClanSnapshot build() {
            return new ClanSnapshot(clanId, name, alliance);
        }
    }
}
