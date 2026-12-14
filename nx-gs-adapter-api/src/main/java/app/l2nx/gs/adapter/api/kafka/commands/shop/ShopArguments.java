package app.l2nx.gs.adapter.api.kafka.commands.shop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

final class ShopArguments {

    private ShopArguments() {}

    static void requirePositive(long value, String field) {
        if (value <= 0) {
            throw new IllegalArgumentException(field + " must be positive (got " + value + ")");
        }
    }

    static <T> List<T> freeze(@Nullable List<T> src, String field) {
        Objects.requireNonNull(src, field);
        // contains(null) throws on immutable lists, so scan by hand.
        for (T entry : src) {
            Objects.requireNonNull(entry, field + " must not hold null");
        }
        return Collections.unmodifiableList(new ArrayList<T>(src));
    }

    static <T> List<T> freezeNonEmpty(@Nullable List<T> src, String field) {
        List<T> frozen = freeze(src, field);
        if (frozen.isEmpty()) {
            throw new IllegalArgumentException(field + " must not be empty");
        }
        return frozen;
    }
}
