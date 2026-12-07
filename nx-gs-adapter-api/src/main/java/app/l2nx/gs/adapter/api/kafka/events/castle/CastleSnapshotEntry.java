package app.l2nx.gs.adapter.api.kafka.events.castle;

import app.l2nx.gs.adapter.api.domain.residence.ResidenceSiege;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * One castle of a {@link CastleSnapshotEvent}. {@code name} is the English name and rides the wire because the platform
 * has no castle catalog; blank becomes {@code null}. {@code ownerClanId} is {@code null} when unowned; {@code siege} is
 * {@code null} when the host does not expose it.
 */
public final class CastleSnapshotEntry {

    private final int castleId;
    private final @Nullable String name;
    private final @Nullable Long ownerClanId;
    private final @Nullable Instant ownedSince;
    private final @Nullable ResidenceSiege siege;
    private final @Nullable Map<String, String> metadata;

    public CastleSnapshotEntry(
            int castleId,
            @Nullable String name,
            @Nullable Long ownerClanId,
            @Nullable Instant ownedSince,
            @Nullable ResidenceSiege siege,
            @Nullable Map<String, String> metadata) {
        this.castleId = castleId;
        this.name = name == null || name.trim().isEmpty() ? null : name;
        this.ownerClanId = ownerClanId;
        this.ownedSince = ownedSince;
        this.siege = siege;
        this.metadata =
                metadata == null ? null : Collections.unmodifiableMap(new LinkedHashMap<String, String>(metadata));
    }

    public int getCastleId() {
        return castleId;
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

    public @Nullable Map<String, String> getMetadata() {
        return metadata;
    }

    public Builder toBuilder() {
        return new Builder()
                .castleId(castleId)
                .name(name)
                .ownerClanId(ownerClanId)
                .ownedSince(ownedSince)
                .siege(siege)
                .metadata(metadata);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CastleSnapshotEntry)) return false;
        CastleSnapshotEntry that = (CastleSnapshotEntry) o;
        return castleId == that.castleId
                && Objects.equals(name, that.name)
                && Objects.equals(ownerClanId, that.ownerClanId)
                && Objects.equals(ownedSince, that.ownedSince)
                && Objects.equals(siege, that.siege)
                && Objects.equals(metadata, that.metadata);
    }

    @Override
    public int hashCode() {
        return Objects.hash(castleId, name, ownerClanId, ownedSince, siege, metadata);
    }

    @Override
    public String toString() {
        return "CastleSnapshotEntry[castleId=" + castleId
                + ", name=" + name
                + ", ownerClanId=" + ownerClanId
                + ", ownedSince=" + ownedSince
                + ", siege=" + siege
                + ", metadata=" + metadata + "]";
    }

    public static final class Builder {
        private int castleId;
        private @Nullable String name;
        private @Nullable Long ownerClanId;
        private @Nullable Instant ownedSince;
        private @Nullable ResidenceSiege siege;
        private @Nullable Map<String, String> metadata;

        public Builder castleId(int castleId) {
            this.castleId = castleId;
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

        public Builder metadata(@Nullable Map<String, String> metadata) {
            this.metadata = metadata;
            return this;
        }

        public CastleSnapshotEntry build() {
            return new CastleSnapshotEntry(castleId, name, ownerClanId, ownedSince, siege, metadata);
        }
    }
}
