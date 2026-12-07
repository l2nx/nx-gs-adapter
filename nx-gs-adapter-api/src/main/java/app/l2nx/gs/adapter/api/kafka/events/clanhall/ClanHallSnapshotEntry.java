package app.l2nx.gs.adapter.api.kafka.events.clanhall;

import app.l2nx.gs.adapter.api.domain.residence.ResidenceSiege;
import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * One clan hall of a {@link ClanHallSnapshotEvent}. {@code name} is English (the platform's {@code en} text); blank
 * becomes {@code null}. {@code ownerClanId} is {@code null} when unowned; {@code ownedSince} is when the current owner
 * took it, {@code null} when unknown. {@code siege} is {@code null} for a hall not taken by siege or not exposed.
 */
public final class ClanHallSnapshotEntry {

    private final int clanHallId;
    private final @Nullable String name;
    private final @Nullable Long ownerClanId;
    private final @Nullable Instant ownedSince;
    private final @Nullable ResidenceSiege siege;

    public ClanHallSnapshotEntry(
            int clanHallId,
            @Nullable String name,
            @Nullable Long ownerClanId,
            @Nullable Instant ownedSince,
            @Nullable ResidenceSiege siege) {
        this.clanHallId = clanHallId;
        this.name = name == null || name.trim().isEmpty() ? null : name;
        this.ownerClanId = ownerClanId;
        this.ownedSince = ownedSince;
        this.siege = siege;
    }

    public int getClanHallId() {
        return clanHallId;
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
                .clanHallId(clanHallId)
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
        if (!(o instanceof ClanHallSnapshotEntry)) return false;
        ClanHallSnapshotEntry that = (ClanHallSnapshotEntry) o;
        return clanHallId == that.clanHallId
                && Objects.equals(name, that.name)
                && Objects.equals(ownerClanId, that.ownerClanId)
                && Objects.equals(ownedSince, that.ownedSince)
                && Objects.equals(siege, that.siege);
    }

    @Override
    public int hashCode() {
        return Objects.hash(clanHallId, name, ownerClanId, ownedSince, siege);
    }

    @Override
    public String toString() {
        return "ClanHallSnapshotEntry[clanHallId=" + clanHallId
                + ", name=" + name
                + ", ownerClanId=" + ownerClanId
                + ", ownedSince=" + ownedSince
                + ", siege=" + siege + "]";
    }

    public static final class Builder {
        private int clanHallId;
        private @Nullable String name;
        private @Nullable Long ownerClanId;
        private @Nullable Instant ownedSince;
        private @Nullable ResidenceSiege siege;

        public Builder clanHallId(int clanHallId) {
            this.clanHallId = clanHallId;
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

        public ClanHallSnapshotEntry build() {
            return new ClanHallSnapshotEntry(clanHallId, name, ownerClanId, ownedSince, siege);
        }
    }
}
