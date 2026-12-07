package app.l2nx.gs.mobius.essence.engine;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.l2jmobius.gameserver.handler.EffectHandler;
import org.l2jmobius.gameserver.handler.SkillConditionHandler;
import org.l2jmobius.gameserver.util.StatSet;

/**
 * Captures the registered name and raw datapack parameters of every effect and skill condition the engine builds;
 * Mobius keeps only what the constructor derives. Install after the handler scripts registered their factories and
 * before the skill table loads.
 */
public final class HandlerParams {

    public record Captured(String name, @Nullable Map<String, String> params) {}

    private static final Map<Object, Captured> CAPTURED = Collections.synchronizedMap(new IdentityHashMap<>());

    private static boolean installed;

    private HandlerParams() {}

    public static synchronized void install() {
        if (installed) {
            return;
        }
        wrap(EngineFields.require(EffectHandler.getInstance(), "_effectHandlerFactories"));
        wrap(EngineFields.require(SkillConditionHandler.getInstance(), "_skillConditionHandlerFactories"));
        installed = true;
    }

    /** The capture of an engine handler instance; {@code null} for one built before {@link #install()}. */
    public static @Nullable Captured of(Object handler) {
        return CAPTURED.get(handler);
    }

    // The registry arrives from a reflective read as Object; its factory-map type is fixed by the pinned engine.
    @SuppressWarnings("unchecked")
    private static void wrap(Object registry) {
        final Map<String, Function<StatSet, Object>> factories = (Map<String, Function<StatSet, Object>>) registry;
        factories.replaceAll((name, factory) -> params -> {
            final Map<String, String> raw = flatten(params);
            final Object handler = factory.apply(params);
            CAPTURED.put(handler, new Captured(name, raw));
            return handler;
        });
    }

    private static @Nullable Map<String, String> flatten(StatSet params) {
        final Map<String, String> raw = new TreeMap<>();
        for (Map.Entry<String, Object> entry : params.getSet().entrySet()) {
            final String value = scalar(entry.getValue());
            if (value != null) {
                raw.put(entry.getKey(), value);
            }
        }
        return raw.isEmpty() ? null : Collections.unmodifiableMap(raw);
    }

    // Nested structures (item lists of random rewards) have no flat form and are skipped.
    private static @Nullable String scalar(@Nullable Object value) {
        if (value instanceof List<?> list) {
            if (list.isEmpty() || !list.stream().allMatch(HandlerParams::isScalar)) {
                return null;
            }
            return list.stream().map(String::valueOf).collect(Collectors.joining(","));
        }
        if (!isScalar(value)) {
            return null;
        }
        final String text = String.valueOf(value);
        return text.isBlank() ? null : text;
    }

    private static boolean isScalar(@Nullable Object value) {
        return value instanceof CharSequence
                || value instanceof Number
                || value instanceof Boolean
                || value instanceof Enum<?>;
    }
}
