package app.l2nx.gs.adapter.api.kafka.sync.db.character.model;

/** Centre of the hunting zone, world coordinates. */
public final class AutoHuntZoneCenter {

    private final int x;
    private final int y;
    private final int z;

    public AutoHuntZoneCenter(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getZ() {
        return z;
    }

    public Builder toBuilder() {
        return new Builder().x(x).y(y).z(z);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AutoHuntZoneCenter)) return false;
        AutoHuntZoneCenter that = (AutoHuntZoneCenter) o;
        return x == that.x && y == that.y && z == that.z;
    }

    @Override
    public int hashCode() {
        return 31 * (31 * x + y) + z;
    }

    @Override
    public String toString() {
        return "AutoHuntZoneCenter[x=" + x + ", y=" + y + ", z=" + z + "]";
    }

    public static final class Builder {
        private int x;
        private int y;
        private int z;

        public Builder x(int x) {
            this.x = x;
            return this;
        }

        public Builder y(int y) {
            this.y = y;
            return this;
        }

        public Builder z(int z) {
            this.z = z;
            return this;
        }

        public AutoHuntZoneCenter build() {
            return new AutoHuntZoneCenter(x, y, z);
        }
    }
}
