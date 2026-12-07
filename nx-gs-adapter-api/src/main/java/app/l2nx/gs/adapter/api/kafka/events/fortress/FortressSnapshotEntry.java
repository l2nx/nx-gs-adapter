package app.l2nx.gs.adapter.api.kafka.events.fortress;

import app.l2nx.gs.adapter.api.domain.residence.ResidenceSiege;
import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * One fortress of a {@link FortressSnapshotEvent}. {@code name} is English (the platform's {@code en} text); blank
 * becomes {@code null}. {@code ownerClanId} is {@code null} when unowned; {@code ownedSince} is when the current owner
 * took it, {@code null} when unknown. {@code siege} has the moments and no {@code schedule} (a siege starts after a
 * clan registers); {@code null} when no siege is fixed or not exposed.
 */
public final class FortressSnapshotEntry {

    private final int fortressId;
    private final @Nullable String name;
    private final @Nullable Long ownerClanId;
    private final @Nullable Instant ownedSince;
    private final @Nullable ResidenceSiege siege;

    public FortressSnapshotEntry(
            int fortressId,
            @Nullable String name,
            @Nullable Long ownerClanId,
            @Nullable Instant ownedSince,
            @Nullable ResidenceSiege siege) {
        this.fortressId = fortressId;
        this.name = name == null || name.trim().isEmpty() ? null : name;
        this.ownerClanId = ownerClanId;
        this.ownedSince = ownedSince;
        this.siege = siege;
    }

    public int getFortressId() {
        return fortressId;
    }

    public @Nullable String getName() {
        return name;
    }

    public @Nullable Long getOwnerClanId() {
        return ownerClanId;
    }

    public @Nullable Instant getOwnedSince() {
        return ownedSince;
    }

    public @Nullable ResidenceSiege getSiege() {
        return siege;
    }

    public Builder toBuilder() {
        return new Builder()
                .fortressId(fortressId)
                .name(name)
                .ownerClanId(ownerClanId)
                .ownedSince(ownedSince)
                .siege(siege);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FortressSnapshotEntry)) return false;
        FortressSnapshotEntry that = (FortressSnapshotEntry) o;
        return fortressId == that.fortressId
                && Objects.equals(name, that.name)
                && Objects.equals(ownerClanId, that.ownerClanId)
                && Objects.equals(ownedSince, that.ownedSince)
                && Objects.equals(siege, that.siege);
    }

    @Override
    public int hashCode() {
        return Objects.hash(fortressId, name, ownerClanId, ownedSince, siege);
    }

    @Override
    public String toString() {
        return "FortressSnapshotEntry[fortressId=" + fortressId
                + ", name=" + name
                + ", ownerClanId=" + ownerClanId
                + ", ownedSince=" + ownedSince
                + ", siege=" + siege + "]";
    }

    public static final class Builder {
        private int fortressId;
        private @Nullable String name;
        private @Nullable Long ownerClanId;
        private @Nullable Instant ownedSince;
        private @Nullable ResidenceSiege siege;

        public Builder fortressId(int fortressId) {
            this.fortressId = fortressId;
            return this;
        }

        public Builder name(@Nullable String name) {
            this.name = name;
            return this;
        }

        public Builder ownerClanId(@Nullable Long ownerClanId) {
            this.ownerClanId = ownerClanId;
            return this;
        }

        public Builder ownedSince(@Nullable Instant ownedSince) {
            this.ownedSince = ownedSince;
            return this;
        }

        public Builder siege(@Nullable ResidenceSiege siege) {
            this.siege = siege;
            return this;
        }

        public FortressSnapshotEntry build() {
            return new FortressSnapshotEntry(fortressId, name, ownerClanId, ownedSince, siege);
        }
    }
}
