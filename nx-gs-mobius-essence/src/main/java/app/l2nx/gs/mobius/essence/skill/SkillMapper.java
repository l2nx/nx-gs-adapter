package app.l2nx.gs.mobius.essence.skill;

import app.l2nx.gs.adapter.api.kafka.sync.gd.skill.SkillEnchantRoute;
import app.l2nx.gs.adapter.api.kafka.sync.gd.skill.SkillFlags;
import app.l2nx.gs.adapter.api.kafka.sync.gd.skill.SkillLevel;
import app.l2nx.gs.adapter.api.kafka.sync.gd.skill.learn.SkillLearn;
import app.l2nx.gs.mobius.essence.vocab.SkillKindVocabulary;
import app.l2nx.gs.mobius.essence.vocab.TargetVocabulary;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.l2jmobius.gameserver.mechanics.skill.AbnormalType;
import org.l2jmobius.gameserver.mechanics.skill.AbnormalVisualEffect;
import org.l2jmobius.gameserver.mechanics.skill.Skill;
import org.l2jmobius.gameserver.mechanics.skill.enums.NextActionType;

/**
 * Maps every engine variant of one skill id to the skill aggregate. A variant with a sub-level is an enchanted
 * variant: the sub-level encodes route * 1000 + enchant level on top of its base level.
 */
final class SkillMapper {

    private static final int ROUTE_SPAN = 1000;

    private final Map<Integer, List<SkillLearn>> learns;
    private final SkillLevelMapper levelMapper;

    SkillMapper(Map<Integer, List<SkillLearn>> learns, SkillLevelMapper levelMapper) {
        this.learns = learns;
        this.levelMapper = levelMapper;
    }

    app.l2nx.gs.adapter.api.kafka.sync.gd.skill.Skill map(int skillId, List<Skill> variants) {
        final List<Skill> levels = variants.stream()
                .filter(variant -> variant.getSubLevel() == 0)
                .sorted(Comparator.comparingInt(Skill::getLevel))
                .toList();
        // A route starts at enchant level 1: a sub-level N000 that the datapack names in a value range is a variant no
        // player can reach.
        final List<Skill> enchanted = variants.stream()
                .filter(variant -> variant.getSubLevel() % ROUTE_SPAN != 0)
                .sorted(Comparator.comparingInt(Skill::getLevel).thenComparingInt(Skill::getSubLevel))
                .toList();
        final Skill header = levels.getFirst();
        return app.l2nx.gs.adapter.api.kafka.sync.gd.skill.Skill.builder()
                .id(skillId)
                .operateType(SkillKindVocabulary.operateType(header.getOperateType()))
                .operateTypeRaw(header.getOperateType().name())
                .targetType(TargetVocabulary.targetType(header.getTargetType()))
                .targetTypeRaw(header.getTargetType().name())
                .affectScope(TargetVocabulary.affectScope(header.getAffectScope()))
                .affectScopeRaw(header.getAffectScope().name())
                .affectObject(TargetVocabulary.affectObject(header.getAffectObject()))
                .affectObjectRaw(header.getAffectObject().name())
                .trait(SkillKindVocabulary.trait(header.getTraitType()))
                .traitRaw(header.getTraitType().name())
                .magicType(SkillKindVocabulary.magicType(header.getMagicType()))
                .magicTypeRaw(Integer.toString(header.getMagicType()))
                .basicProperty(SkillKindVocabulary.basicProperty(header.getBasicProperty()))
                .basicPropertyRaw(header.getBasicProperty().name())
                .abnormalTypeRaw(
                        header.getAbnormalType() != AbnormalType.NONE
                                ? header.getAbnormalType().name()
                                : null)
                .abnormalVisualEffectsRaw(visualEffects(header))
                .effectCategory(SkillEffectCategories.category(header))
                .sharedReuseGroup(header.getReuseDelayGroup() != -1 ? header.getReuseDelayGroup() : null)
                .icon(header.getIcon())
                .maxLevel(levels.getLast().getLevel())
                .flags(flags(header))
                .levels(levels.stream().map(levelMapper::map).toList())
                .enchantRoutes(
                        enchanted.isEmpty()
                                ? null
                                : enchanted.stream().map(this::route).toList())
                .learns(learns.get(skillId))
                .build();
    }

    private SkillEnchantRoute route(Skill variant) {
        final SkillLevel node = levelMapper.map(variant);
        // Essence enchants with star points and items and rolls chance per enchant level: no cost or chance fits the
        // wire.
        return SkillEnchantRoute.builder()
                .baseLevel(node.getLevel())
                .route(variant.getSubLevel() / ROUTE_SPAN)
                .enchantLevel(variant.getSubLevel() % ROUTE_SPAN)
                .node(node)
                .build();
    }

    private static @Nullable List<String> visualEffects(Skill skill) {
        return skill.hasAbnormalVisualEffects()
                ? skill.getAbnormalVisualEffects().stream()
                        .sorted()
                        .map(AbnormalVisualEffect::name)
                        .toList()
                : null;
    }

    private static SkillFlags flags(Skill skill) {
        return SkillFlags.builder()
                .debuff(skill.isDebuff())
                .offensive(skill.hasNegativeEffect())
                .staticReuse(skill.isStaticReuse())
                .blockedInOlympiad(skill.isBlockedInOlympiad())
                .nextActionAttack(skill.getNextAction() == NextActionType.ATTACK)
                .dispellable(skill.canBeDispelled())
                .stayAfterDeath(skill.isStayAfterDeath())
                .triggered(skill.isTriggeredSkill())
                .build();
    }
}
