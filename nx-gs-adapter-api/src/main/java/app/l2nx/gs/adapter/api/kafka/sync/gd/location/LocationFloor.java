package app.l2nx.gs.adapter.api.kafka.sync.gd.location;

import java.util.Objects;

/** Floor {@code number} of {@code count}; {@code 1} is the top floor, as the client numbers them. */
public final class LocationFloor {

    private final int number;
    private final int count;

    public LocationFloor(int number, int count) {
        if (number < 1 || number > count) {
            throw new IllegalArgumentException("floor number must be within [1, " + count + "], got " + number);
        }
        this.number = number;
        this.count = count;
    }

    public int getNumber() {
        return number;
    }

    public int getCount() {
        return count;
    }

    public Builder toBuilder() {
        return new Builder().number(number).count(count);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LocationFloor)) return false;
        LocationFloor that = (LocationFloor) o;
        return number == that.number && count == that.count;
    }

    @Override
    public int hashCode() {
        return Objects.hash(number, count);
    }

    @Override
    public String toString() {
        return "LocationFloor[number=" + number + ", count=" + count + "]";
    }

    public static final class Builder {
        private int number;
        private int count;

        public Builder number(int number) {
            this.number = number;
            return this;
        }

        public Builder count(int count) {
            this.count = count;
            return this;
        }

        public LocationFloor build() {
            return new LocationFloor(number, count);
        }
    }
}
