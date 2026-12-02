package app.l2nx.gs.adapter.api.domain.alliance;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * An alliance as it was at the moment of an event; the name keeps its history after the alliance is disbanded and its
 * object id reused. {@code null} name: the source does not know it.
 */
public final class AllianceSnapshot {

    private final long allianceId;
    private final @Nullable String name;

    public AllianceSnapshot(long allianceId, @Nullable String name) {
        if (allianceId <= 0L) {
            throw new IllegalArgumentException("allianceId must be positive, got " + allianceId);
        }
        this.allianceId = allianceId;
        this.name = name == null || name.trim().isEmpty() ? null : name.trim();
    }

    public long getAllianceId() {
        return allianceId;
    }

    public @Nullable String getName() {
        return name;
    }

    public Builder toBuilder() {
        return new Builder().allianceId(allianceId).name(name);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AllianceSnapshot)) return false;
        AllianceSnapshot that = (AllianceSnapshot) o;
        return allianceId == that.allianceId && Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(allianceId, name);
    }

    @Override
    public String toString() {
        return "AllianceSnapshot[allianceId=" + allianceId + ", name=" + name + "]";
    }

    public static final class Builder {
        private long allianceId;
        private @Nullable String name;

        public Builder allianceId(long allianceId) {
            this.allianceId = allianceId;
            return this;
        }

        public Builder name(@Nullable String name) {
            this.name = name;
            return this;
        }

        public AllianceSnapshot build() {
            return new AllianceSnapshot(allianceId, name);
        }
    }
}
