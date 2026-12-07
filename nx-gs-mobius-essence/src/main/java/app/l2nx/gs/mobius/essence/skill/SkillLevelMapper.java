package app.l2nx.gs.mobius.essence.skill;

import app.l2nx.gs.adapter.api.kafka.sync.gd.skill.SkillLevel;
import app.l2nx.gs.adapter.api.localization.LocalizedText;
import app.l2nx.gs.mobius.essence.client.ClientDisplay;
import app.l2nx.gs.mobius.essence.engine.EngineFields;
import app.l2nx.gs.mobius.essence.skill.condition.SkillConditionMapper;
import app.l2nx.gs.mobius.essence.skill.effect.SkillEffectMapper;
import app.l2nx.gs.mobius.essence.vocab.SkillKindVocabulary;
import org.jspecify.annotations.Nullable;
import org.l2jmobius.gameserver.entity.actor.enums.creature.AttributeType;
import org.l2jmobius.gameserver.mechanics.skill.Skill;

/**
 * One engine skill variant as a {@link SkillLevel}; an enchanted variant becomes its route's node. Name and description
 * come from the client variant of the same level and sub-level; the name falls back to the datapack.
 */
final class SkillLevelMapper {

    private final ClientDisplay display;

    SkillLevelMapper(ClientDisplay display) {
        this.display = display;
    }

    SkillLevel map(Skill skill) {
        final boolean landRated = skill.getActivateRate() != -1;
        final boolean channeling = skill.isChanneling();
        final int soulConsume = Math.max(skill.getMaxLightSoulConsumeCount(), skill.getMaxShadowSoulConsumeCount());
        final int[] fan = skill.getFanRange();
        final AttributeType attribute = skill.getAttributeType();
        return SkillLevel.builder()
                .level(skill.getLevel())
                .icon(skill.getIcon())
                .mpConsume(skill.getMpConsume())
                .mpInitialConsume(skill.getMpInitialConsume())
                .hpConsume(skill.getHpConsume())
                .itemTemplateId(skill.getItemConsumeId() > 0 ? skill.getItemConsumeId() : null)
                .itemTemplateCount(skill.getItemConsumeId() > 0 ? skill.getItemConsumeCount() : null)
                .soulMaxConsume(soulConsume > 0 ? soulConsume : null)
                .chargeConsume(skill.getChargeConsumeCount() > 0 ? skill.getChargeConsumeCount() : null)
                .castRange(skill.getCastRange())
                .effectRange(skill.getEffectRange())
                .affectRange(skill.getAffectRange())
                // getAffectLimit() rolls a random extra on top of the base; the wire carries the guaranteed base.
                .affectLimit(((int[]) EngineFields.require(skill, "_affectLimit"))[0])
                // fan[0] is an unused slot of the engine encoding [unk, startDegree, radius, angle].
                .fanStartAngle(fan[1])
                .fanRadius(fan[2])
                .fanAngle(fan[3])
                .magicLevel(skill.getMagicLevel())
                .abnormalLevel(skill.getAbnormalLevel())
                .abnormalTimeSec(skill.getAbnormalTime())
                .hitTimeMs(skill.getHitTime())
                .coolTimeMs(skill.getCoolTime())
                .reuseDelayMs(skill.getReuseDelay())
                .channelingMpConsume(channeling ? skill.getMpPerChanneling() : null)
                .channelingSkillId(channeling && skill.getChannelingSkillId() > 0 ? skill.getChannelingSkillId() : null)
                .channelingTickIntervalMs(channeling ? Math.toIntExact(skill.getChannelingTickInterval()) : null)
                .channelingStartDelayMs(channeling ? Math.toIntExact(skill.getChannelingTickInitialDelay()) : null)
                .minChancePercent(landRated ? skill.getMinChance() : null)
                .maxChancePercent(landRated ? skill.getMaxChance() : null)
                .activateRatePercent(landRated ? skill.getActivateRate() : null)
                .levelModifier(landRated ? skill.getLvlBonusRate() : null)
                .aggroPoints(skill.getEffectPoint() != 0 ? skill.getEffectPoint() : null)
                .attribute(SkillKindVocabulary.attribute(attribute))
                .attributeRaw(attribute != AttributeType.NONE ? attribute.name() : null)
                .attributePower(attribute != AttributeType.NONE ? skill.getAttributeValue() : null)
                .name(name(skill))
                .description(display.skillDescription(skill.getId(), skill.getLevel(), skill.getSubLevel()))
                .conditionTree(SkillConditionMapper.tree(skill))
                .effects(SkillEffectMapper.effects(skill))
                .producedItems(SkillProducedItems.of(skill))
                .build();
    }

    private @Nullable LocalizedText name(Skill skill) {
        final LocalizedText clientName = display.skillName(skill.getId(), skill.getLevel(), skill.getSubLevel());
        return ClientDisplay.withDatapackEnglish(clientName, skill.getName());
    }
}
