package app.l2nx.gs.adapter.api.kafka.sync.gd.shop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.jspecify.annotations.Nullable;

final class ShopLists {

    private ShopLists() {}

    static <T> List<T> freeze(@Nullable List<T> src, String field) {
        if (src == null) {
            throw new IllegalArgumentException(field + " must not be null");
        }
        // contains(null) throws on immutable lists, so scan by hand.
        for (T entry : src) {
            if (entry == null) {
                throw new IllegalArgumentException(field + " must not hold null");
            }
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
