package app.l2nx.gs.mobius.essence.skill.condition;

import app.l2nx.gs.adapter.api.domain.skill.condition.SkillConditionType;
import java.util.LinkedHashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** One canonical predicate decoded from an engine condition; {@code type == null} keeps the leaf raw. */
record ConditionLeaf(
        @Nullable SkillConditionType type,
        boolean negated,
        @Nullable Map<String, String> params) {

    static ConditionLeaf raw() {
        return new ConditionLeaf(null, false, null);
    }

    static ConditionLeaf of(SkillConditionType type) {
        return new ConditionLeaf(type, false, null);
    }

    static ConditionLeaf not(SkillConditionType type) {
        return new ConditionLeaf(type, true, null);
    }

    /** Key / value pairs; a {@code null} value leaves its key out. */
    static ConditionLeaf of(SkillConditionType type, boolean negated, @Nullable Object... keyValues) {
        final Map<String, String> params = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            final Object value = keyValues[i + 1];
            if (value != null) {
                params.put((String) keyValues[i], value instanceof Enum<?> e ? e.name() : String.valueOf(value));
            }
        }
        return new ConditionLeaf(type, negated, params.isEmpty() ? null : params);
    }
}
