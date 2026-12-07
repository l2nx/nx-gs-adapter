package app.l2nx.gs.mobius.essence.vocab;

import app.l2nx.gs.adapter.api.Vocabularies;
import app.l2nx.gs.adapter.api.domain.Attribute;
import app.l2nx.gs.adapter.api.domain.skill.kind.SkillBasicProperty;
import app.l2nx.gs.adapter.api.domain.skill.kind.SkillMagicType;
import app.l2nx.gs.adapter.api.domain.skill.kind.SkillOperateType;
import app.l2nx.gs.adapter.api.domain.skill.kind.SkillTrait;
import org.jspecify.annotations.Nullable;
import org.l2jmobius.gameserver.entity.actor.enums.creature.AttributeType;
import org.l2jmobius.gameserver.mechanics.skill.enums.BasicProperty;
import org.l2jmobius.gameserver.mechanics.stats.TraitType;

public final class SkillKindVocabulary {

    private SkillKindVocabulary() {}

    /** {@code DA6} has no canonical constant and stays raw. */
    public static @Nullable SkillOperateType operateType(
            org.l2jmobius.gameserver.mechanics.skill.SkillOperateType type) {
        return Vocabularies.fromToken(SkillOperateType.class, type.name());
    }

    /** Engine {@code magicType}: 0 physical, 1 magic, 2 static, 3 dance or song; other values stay raw. */
    public static @Nullable SkillMagicType magicType(int magicType) {
        return switch (magicType) {
            case 0 -> SkillMagicType.PHYSICAL;
            case 1 -> SkillMagicType.MAGIC;
            case 2 -> SkillMagicType.STATIC;
            case 3 -> SkillMagicType.SONG_DANCE;
            default -> null;
        };
    }

    public static @Nullable SkillBasicProperty basicProperty(BasicProperty property) {
        return Vocabularies.fromToken(SkillBasicProperty.class, property.name());
    }

    /** Weapon and creature-race traits are damage axes, not skill traits, and stay raw. */
    public static @Nullable SkillTrait trait(TraitType trait) {
        return switch (trait) {
            case KNOCKBACK -> SkillTrait.KNOCK_BACK;
            case KNOCKDOWN -> SkillTrait.KNOCK_DOWN;
            case AIRBIND -> SkillTrait.AIR_BIND;
            case DISARM -> SkillTrait.DISARM_WEAPON;
            case CHANGEBODY -> SkillTrait.CHANGE_BODY;
            default -> Vocabularies.fromToken(SkillTrait.class, trait.name());
        };
    }

    public static @Nullable Attribute attribute(AttributeType attribute) {
        return attribute == AttributeType.NONE ? null : Vocabularies.fromToken(Attribute.class, attribute.name());
    }
}
