package app.l2nx.gs.adapter.api.kafka.sync.gd.location;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * A ring is a flat array {@code x0, y0, x1, y1, ...}, closed as in GeoJSON (the last point repeats the first), at
 * least four points. Rings are copied in and out, so a caller never shares an array with the record.
 */
public final class LocationPolygon {

    private static final int MIN_RING_POINTS = 4;

    private final int[] shell;
    private final List<int[]> holes;

    public LocationPolygon(int[] shell, List<int[]> holes) {
        this.shell = ring("shell", shell);
        List<int[]> copies =
                new ArrayList<int[]>(Objects.requireNonNull(holes, "holes").size());
        for (int[] hole : holes) {
            copies.add(ring("hole", hole));
        }
        this.holes = Collections.unmodifiableList(copies);
    }

    private static int[] ring(String name, int[] ring) {
        Objects.requireNonNull(ring, name);
        int length = ring.length;
        if (length % 2 != 0) {
            throw new IllegalArgumentException(name + " must hold x, y pairs, got " + length + " values");
        }
        if (length / 2 < MIN_RING_POINTS) {
            throw new IllegalArgumentException(
                    name + " must have at least " + MIN_RING_POINTS + " points, got " + length / 2);
        }
        if (ring[0] != ring[length - 2] || ring[1] != ring[length - 1]) {
            throw new IllegalArgumentException(name + " must be closed: the last point repeats the first");
        }
        return ring.clone();
    }

    public int[] getShell() {
        return shell.clone();
    }

    public List<int[]> getHoles() {
        List<int[]> copies = new ArrayList<int[]>(holes.size());
        for (int[] hole : holes) {
            copies.add(hole.clone());
        }
        return copies;
    }

    public Builder toBuilder() {
        return new Builder().shell(shell).holes(holes);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LocationPolygon)) return false;
        LocationPolygon that = (LocationPolygon) o;
        if (!Arrays.equals(shell, that.shell) || holes.size() != that.holes.size()) {
            return false;
        }
        for (int i = 0; i < holes.size(); i++) {
            if (!Arrays.equals(holes.get(i), that.holes.get(i))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int hashCode() {
        int result = Arrays.hashCode(shell);
        for (int[] hole : holes) {
            result = 31 * result + Arrays.hashCode(hole);
        }
        return result;
    }

    @Override
    public String toString() {
        return "LocationPolygon[shellPoints=" + shell.length / 2 + ", holes=" + holes.size() + "]";
    }

    public static final class Builder {
        private int[] shell;
        private List<int[]> holes = Collections.emptyList();

        public Builder shell(int[] shell) {
            this.shell = shell;
            return this;
        }

        public Builder holes(List<int[]> holes) {
            this.holes = holes;
            return this;
        }

        public LocationPolygon build() {
            return new LocationPolygon(shell, holes);
        }
    }
}
