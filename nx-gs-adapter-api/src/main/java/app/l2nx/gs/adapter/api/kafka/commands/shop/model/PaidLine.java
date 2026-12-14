package app.l2nx.gs.adapter.api.kafka.commands.shop.model;

import app.l2nx.gs.adapter.api.domain.item.ItemSnapshot;
import app.l2nx.gs.adapter.api.domain.shop.PointsType;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** What a shop purchase took for its ingredients, fee excluded: an item or points, exactly one of the two. */
public final class PaidLine {

    private final @Nullable ItemSnapshot item;
    private final @Nullable PointsType pointsType;
    private final long count;

    public PaidLine(@Nullable ItemSnapshot item, @Nullable PointsType pointsType, long count) {
        if ((item == null) == (pointsType == null)) {
            throw new IllegalArgumentException(
                    "exactly one of item and pointsType is set (item=" + item + ", pointsType=" + pointsType + ")");
        }
        if (count <= 0L) {
            throw new IllegalArgumentException("count must be positive (got " + count + ")");
        }
        this.item = item;
        this.pointsType = pointsType;
        this.count = count;
    }

    /** {@code null} for points. */
    public @Nullable ItemSnapshot getItem() {
        return item;
    }

    public @Nullable PointsType getPointsType() {
        return pointsType;
    }

    public long getCount() {
        return count;
    }

    public Builder toBuilder() {
        return new Builder().item(item).pointsType(pointsType).count(count);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PaidLine)) return false;
        PaidLine that = (PaidLine) o;
        return count == that.count && Objects.equals(item, that.item) && pointsType == that.pointsType;
    }

    @Override
    public int hashCode() {
        return Objects.hash(item, pointsType, count);
    }

    @Override
    public String toString() {
        return "PaidLine[item=" + item + ", pointsType=" + pointsType + ", count=" + count + "]";
    }

    public static final class Builder {
        private @Nullable ItemSnapshot item;
        private @Nullable PointsType pointsType;
        private long count;

        public Builder item(@Nullable ItemSnapshot item) {
            this.item = item;
            return this;
        }

        public Builder pointsType(@Nullable PointsType pointsType) {
            this.pointsType = pointsType;
            return this;
        }

        public Builder count(long count) {
            this.count = count;
            return this;
        }

        public PaidLine build() {
            return new PaidLine(item, pointsType, count);
        }
    }
}
