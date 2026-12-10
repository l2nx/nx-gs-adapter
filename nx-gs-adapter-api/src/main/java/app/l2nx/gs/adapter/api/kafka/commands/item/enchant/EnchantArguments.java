package app.l2nx.gs.adapter.api.kafka.commands.item.enchant;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

final class EnchantArguments {

    private EnchantArguments() {}

    static void requirePositive(long value, String field) {
        if (value <= 0) {
            throw new IllegalArgumentException(field + " must be positive (got " + value + ")");
        }
    }

    /** An optional instance named by its id and template: both set and positive, or neither. */
    static void requirePair(@Nullable Long id, @Nullable Long templateId, String idField, String templateField) {
        if ((id == null) != (templateId == null)) {
            throw new IllegalArgumentException(idField + " and " + templateField + " are set together or not at all");
        }
        if (id != null) {
            requirePositive(id, idField);
            requirePositive(templateId, templateField);
        }
    }

    /** One instance cannot play two roles in one attempt; {@code null} names no instance. */
    static void requireDistinct(@Nullable Long... instanceIds) {
        for (int i = 0; i < instanceIds.length; i++) {
            for (int j = i + 1; j < instanceIds.length; j++) {
                if (instanceIds[i] != null && instanceIds[i].equals(instanceIds[j])) {
                    throw new IllegalArgumentException("item instance " + instanceIds[i] + " is named twice");
                }
            }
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
