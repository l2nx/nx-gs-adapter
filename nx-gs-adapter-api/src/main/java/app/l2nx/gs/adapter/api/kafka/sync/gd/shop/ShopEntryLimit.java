package app.l2nx.gs.adapter.api.kafka.sync.gd.shop;

import app.l2nx.gs.adapter.api.domain.shop.ShopLimitScope;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** How many times one subject of the {@code scope} may buy the entry between resets. */
public final class ShopEntryLimit {

    private final ShopLimitScope scope;
    private final int limit;
    private final @Nullable String resetSchedule;

    public ShopEntryLimit(ShopLimitScope scope, int limit, @Nullable String resetSchedule) {
        if (scope == null) {
            throw new IllegalArgumentException("scope is required");
        }
        if (limit <= 0) {
            throw new IllegalArgumentException("limit must be positive (got " + limit + ")");
        }
        this.scope = scope;
        this.limit = limit;
        this.resetSchedule = resetSchedule == null || resetSchedule.trim().isEmpty() ? null : resetSchedule;
    }

    public ShopLimitScope getScope() {
        return scope;
    }

    public int getLimit() {
        return limit;
    }

    /** RFC 5545 RRULE in UTC; {@code null} = not known. A blank value becomes {@code null}. */
    public @Nullable String getResetSchedule() {
        return resetSchedule;
    }

    public Builder toBuilder() {
        return new Builder().scope(scope).limit(limit).resetSchedule(resetSchedule);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ShopEntryLimit)) return false;
        ShopEntryLimit that = (ShopEntryLimit) o;
        return limit == that.limit && scope == that.scope && Objects.equals(resetSchedule, that.resetSchedule);
    }

    @Override
    public int hashCode() {
        return Objects.hash(scope, limit, resetSchedule);
    }

    @Override
    public String toString() {
        return "ShopEntryLimit[scope=" + scope + ", limit=" + limit + ", resetSchedule=" + resetSchedule + "]";
    }

    public static final class Builder {
        private @Nullable ShopLimitScope scope;
        private int limit;
        private @Nullable String resetSchedule;

        public Builder scope(@Nullable ShopLimitScope scope) {
            this.scope = scope;
            return this;
        }

        public Builder limit(int limit) {
            this.limit = limit;
            return this;
        }

        public Builder resetSchedule(@Nullable String resetSchedule) {
            this.resetSchedule = resetSchedule;
            return this;
        }

        public ShopEntryLimit build() {
            return new ShopEntryLimit(scope, limit, resetSchedule);
        }
    }
}
