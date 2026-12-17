package app.l2nx.gs.adapter.api.kafka.commands.item.augmentation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

final class AugmentationArguments {

    private AugmentationArguments() {}

    static void requirePositive(long value, String field) {
        if (value <= 0) {
            throw new IllegalArgumentException(field + " must be positive (got " + value + ")");
        }
    }

    static void requirePair(@Nullable Long id, @Nullable Long templateId, String idField, String templateField) {
        if ((id == null) != (templateId == null)) {
            throw new IllegalArgumentException(idField + " and " + templateField + " are set together or not at all");
        }
        if (id != null) {
            requirePositive(id, idField);
            requirePositive(templateId, templateField);
        }
    }

    static void requireDistinct(@Nullable Long itemId, @Nullable Long lifeStoneItemId) {
        if (itemId != null && itemId.equals(lifeStoneItemId)) {
            throw new IllegalArgumentException("item instance " + itemId + " is named as the item and the life stone");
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
}
