package app.l2nx.gs.mobius.essence.engine;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.jspecify.annotations.Nullable;

/**
 * Reads engine state that Mobius keeps private. Effect handlers are compiled at runtime from the datapack scripts, so
 * their fields can only be reached by name.
 */
public final class EngineFields {

    private static final Map<Class<?>, Map<String, Optional<Field>>> FIELDS = new ConcurrentHashMap<>();

    private EngineFields() {}

    /** The field's value, or {@code null} when no class in the hierarchy declares it. */
    public static @Nullable Object read(Object target, String name) {
        final Field field = find(target.getClass(), name);
        return field == null ? null : get(field, target);
    }

    public static boolean has(Object target, String name) {
        return find(target.getClass(), name) != null;
    }

    /** A field the engine version this module is pinned to declares; its absence is a broken pin. */
    public static Object require(Object target, String name) {
        final Field field = find(target.getClass(), name);
        if (field == null) {
            throw new IllegalStateException(target.getClass().getName() + " has no field " + name);
        }
        return get(field, target);
    }

    public static Object requireStatic(Class<?> owner, String name) {
        final Field field = find(owner, name);
        if (field == null) {
            throw new IllegalStateException(owner.getName() + " has no field " + name);
        }
        return get(field, null);
    }

    private static @Nullable Field find(Class<?> type, String name) {
        return FIELDS.computeIfAbsent(type, t -> new ConcurrentHashMap<>())
                .computeIfAbsent(name, n -> Optional.ofNullable(declared(type, n)))
                .orElse(null);
    }

    private static @Nullable Field declared(Class<?> type, String name) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            try {
                final Field field = c.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException e) {
                // declared higher up the hierarchy
            }
        }
        return null;
    }

    private static Object get(Field field, @Nullable Object target) {
        try {
            return field.get(target);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("cannot read " + field, e);
        }
    }
}
