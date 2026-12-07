package app.l2nx.gs.mobius.essence.vocab;

import app.l2nx.gs.adapter.api.Vocabularies;
import app.l2nx.gs.adapter.api.domain.skill.target.SkillAffectObject;
import app.l2nx.gs.adapter.api.domain.skill.target.SkillAffectScope;
import app.l2nx.gs.adapter.api.domain.skill.target.SkillTargetType;
import org.jspecify.annotations.Nullable;
import org.l2jmobius.gameserver.mechanics.skill.targets.AffectObject;
import org.l2jmobius.gameserver.mechanics.skill.targets.AffectScope;
import org.l2jmobius.gameserver.mechanics.skill.targets.TargetType;

/**
 * Mobius keeps the selection (target type), the area (affect scope) and the relation filter (affect object) as three
 * tokens, so each maps on its own axis. Wyvern, mentor and recall-creature tokens are build customs and stay raw.
 */
public final class TargetVocabulary {

    private TargetVocabulary() {}

    public static @Nullable SkillTargetType targetType(TargetType type) {
        return switch (type) {
            case TARGET -> SkillTargetType.ONE;
            case ENEMY_NOT -> SkillTargetType.NOT_ENEMY;
            case OTHERS -> SkillTargetType.NOT_SELF;
            case OWNER_PET -> SkillTargetType.PET_OWNER;
            case MY_PARTY -> SkillTargetType.PARTY_MEMBER;
            case NPC_BODY -> SkillTargetType.CORPSE_MOB;
            case PC_BODY -> SkillTargetType.CORPSE_PLAYER;
            case HOLYTHING -> SkillTargetType.SIEGE_HOLY;
            case FORTRESS_FLAGPOLE -> SkillTargetType.SIEGE_FLAGPOLE;
            case DOOR_TREASURE -> SkillTargetType.UNLOCKABLE;
            case ARTILLERY -> SkillTargetType.SIEGE_ARTILLERY;
            case ADVANCE_BASE -> SkillTargetType.SIEGE_ADVANCE_BASE;
            case WYVERN_TARGET, MY_MENTOR, RECALL_CREATURE -> null;
            default -> Vocabularies.fromToken(SkillTargetType.class, type.name());
        };
    }

    public static @Nullable SkillAffectScope affectScope(AffectScope scope) {
        return switch (scope) {
            case FAN_PB -> SkillAffectScope.FAN_POINT_BLANK;
            case PARTY_PLEDGE -> SkillAffectScope.PARTY_CLAN;
            case PLEDGE -> SkillAffectScope.CLAN;
            case DEAD_PLEDGE -> SkillAffectScope.DEAD_CLAN;
            case DEAD_UNION -> SkillAffectScope.DEAD_ALLY;
            case SQUARE_PB -> SkillAffectScope.SQUARE_POINT_BLANK;
            case STATIC_OBJECT_SCOPE -> SkillAffectScope.STATIC_OBJECT;
            case VALAKAS_SCOPE, DEAD_PARTY_PLEDGE, SUMMON_EXCEPT_MASTER, WYVERN_SCOPE -> null;
            default -> Vocabularies.fromToken(SkillAffectScope.class, scope.name());
        };
    }

    public static @Nullable SkillAffectObject affectObject(AffectObject object) {
        return switch (object) {
            case FRIEND_PC -> SkillAffectObject.FRIEND_PLAYER;
            case NOT_FRIEND_PC -> SkillAffectObject.NOT_FRIEND_PLAYER;
            case OBJECT_DEAD_NPC_BODY -> SkillAffectObject.CORPSE_NPC;
            case UNDEAD_REAL_ENEMY -> SkillAffectObject.UNDEAD_ENEMY;
            case NOE, WYVERN_OBJECT -> null;
            default -> Vocabularies.fromToken(SkillAffectObject.class, object.name());
        };
    }
}
