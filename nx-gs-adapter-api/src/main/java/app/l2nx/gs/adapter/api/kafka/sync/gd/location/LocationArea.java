package app.l2nx.gs.adapter.api.kafka.sync.gd.location;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * One piece of a place: the union of its {@code polygons} over the Z slice {@code zMin <= z < zMax}; a {@code null}
 * bound leaves that side open.
 */
public final class LocationArea {

    private final List<LocationPolygon> polygons;
    private final @Nullable Integer zMin;
    private final @Nullable Integer zMax;

    public LocationArea(List<LocationPolygon> polygons, @Nullable Integer zMin, @Nullable Integer zMax) {
        if (Objects.requireNonNull(polygons, "polygons").isEmpty()) {
            throw new IllegalArgumentException("polygons must hold at least one polygon");
        }
        if (zMin != null && zMax != null && zMin >= zMax) {
            throw new IllegalArgumentException("zMin must be below zMax, got " + zMin + " and " + zMax);
        }
        this.polygons = Collections.unmodifiableList(new ArrayList<LocationPolygon>(polygons));
        this.zMin = zMin;
        this.zMax = zMax;
    }

    public List<LocationPolygon> getPolygons() {
        return polygons;
    }

    public @Nullable Integer getZMin() {
        return zMin;
    }

    public @Nullable Integer getZMax() {
        return zMax;
    }

    public Builder toBuilder() {
        return new Builder().polygons(polygons).zMin(zMin).zMax(zMax);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LocationArea)) return false;
        LocationArea that = (LocationArea) o;
        return polygons.equals(that.polygons) && Objects.equals(zMin, that.zMin) && Objects.equals(zMax, that.zMax);
    }

    @Override
    public int hashCode() {
        return Objects.hash(polygons, zMin, zMax);
    }

    @Override
    public String toString() {
        return "LocationArea[polygons=" + polygons.size() + ", zMin=" + zMin + ", zMax=" + zMax + "]";
    }

    public static final class Builder {
        private List<LocationPolygon> polygons;
        private @Nullable Integer zMin;
        private @Nullable Integer zMax;

        public Builder polygons(List<LocationPolygon> polygons) {
            this.polygons = polygons;
            return this;
        }

        public Builder zMin(@Nullable Integer zMin) {
            this.zMin = zMin;
            return this;
        }

        public Builder zMax(@Nullable Integer zMax) {
            this.zMax = zMax;
            return this;
        }

        public LocationArea build() {
            return new LocationArea(polygons, zMin, zMax);
        }
    }
}
