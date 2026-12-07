package app.l2nx.gs.mobius.essence.skill.condition;

import app.l2nx.gs.adapter.api.domain.skill.condition.SkillConditionLogic;
import app.l2nx.gs.adapter.api.kafka.sync.gd.skill.condition.SkillConditionNode;
import app.l2nx.gs.mobius.essence.engine.EngineFields;
import app.l2nx.gs.mobius.essence.engine.HandlerParams;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.l2jmobius.gameserver.mechanics.skill.ISkillCondition;
import org.l2jmobius.gameserver.mechanics.skill.Skill;
import org.l2jmobius.gameserver.mechanics.skill.SkillConditionScope;

/**
 * Mobius keeps a flat must-all-hold list per scope (general, target, passive), so the tree is an {@code AND} root over
 * every leaf, or the single leaf itself.
 */
public final class SkillConditionMapper {

    private SkillConditionMapper() {}

    public static @Nullable SkillConditionNode tree(Skill skill) {
        @SuppressWarnings("unchecked")
        final Map<SkillConditionScope, List<ISkillCondition>> lists =
                (Map<SkillConditionScope, List<ISkillCondition>>) EngineFields.require(skill, "_conditionLists");
        final List<SkillConditionNode> leaves = new ArrayList<>();
        for (SkillConditionScope scope : SkillConditionScope.values()) {
            for (ISkillCondition condition : lists.getOrDefault(scope, List.of())) {
                leaves.addAll(leaves(condition));
            }
        }
        if (leaves.isEmpty()) {
            return null;
        }
        if (leaves.size() == 1) {
            return leaves.get(0);
        }
        return SkillConditionNode.builder()
                .logic(SkillConditionLogic.AND)
                .children(leaves)
                .build();
    }

    private static List<SkillConditionNode> leaves(ISkillCondition condition) {
        final HandlerParams.Captured captured = HandlerParams.of(condition);
        final String name = captured != null ? captured.name() : engineName(condition);
        final Map<String, String> raw = captured != null && captured.params() != null ? captured.params() : Map.of();
        final List<SkillConditionNode> nodes = new ArrayList<>();
        for (ConditionLeaf leaf : ConditionLeaves.decode(name, condition, raw)) {
            nodes.add(SkillConditionNode.builder()
                    .type(leaf.type())
                    .typeRaw(name)
                    .negated(leaf.negated())
                    .params(leaf.type() == null ? null : leaf.params())
                    .paramsRaw(raw.isEmpty() ? null : raw)
                    .build());
        }
        return nodes;
    }

    private static String engineName(ISkillCondition condition) {
        final String simple = condition.getClass().getSimpleName();
        return simple.endsWith("SkillCondition")
                ? simple.substring(0, simple.length() - "SkillCondition".length())
                : simple;
    }
}
