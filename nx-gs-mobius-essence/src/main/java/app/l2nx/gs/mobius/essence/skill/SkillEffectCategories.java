package app.l2nx.gs.mobius.essence.skill;

import app.l2nx.gs.adapter.api.domain.skill.effect.SkillEffectCategory;
import org.jspecify.annotations.Nullable;
import org.l2jmobius.gameserver.mechanics.skill.Skill;

final class SkillEffectCategories {

    private SkillEffectCategories() {}

    /** {@code null} for a passive skill: it never occupies a status-bar slot. */
    static @Nullable SkillEffectCategory category(Skill skill) {
        if (skill.isPassive()) {
            return null;
        }
        if (skill.isDebuff()) {
            return SkillEffectCategory.DEBUFF;
        }
        if (skill.isTriggeredSkill()) {
            return SkillEffectCategory.TRIGGERED;
        }
        if (skill.isDance()) {
            return SkillEffectCategory.SONG_DANCE;
        }
        if (skill.isToggle()) {
            return SkillEffectCategory.TOGGLE;
        }
        return SkillEffectCategory.BUFF;
    }
}
