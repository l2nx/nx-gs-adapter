package app.l2nx.gs.mobius.essence.skill.condition;

import static app.l2nx.gs.adapter.api.domain.skill.condition.SkillConditionType.*;

import app.l2nx.gs.adapter.api.domain.character.CharacterRace;
import app.l2nx.gs.adapter.api.domain.character.CharacterSex;
import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClass;
import app.l2nx.gs.adapter.api.domain.character.resource.CharacterResource;
import app.l2nx.gs.adapter.api.domain.character.resource.SoulType;
import app.l2nx.gs.adapter.api.domain.character.state.MountType;
import app.l2nx.gs.adapter.api.domain.residence.ResidenceType;
import app.l2nx.gs.adapter.api.domain.npc.NpcRace;
import app.l2nx.gs.adapter.api.domain.skill.condition.SkillConditionAction;
import app.l2nx.gs.adapter.api.domain.skill.condition.SkillConditionType;
import app.l2nx.gs.adapter.api.domain.world.ActorKind;
import app.l2nx.gs.adapter.api.domain.world.ZoneKind;
import app.l2nx.gs.mobius.essence.engine.EngineFields;
import app.l2nx.gs.mobius.essence.vocab.CharacterClassVocabulary;
import app.l2nx.gs.mobius.essence.vocab.CreatureVocabulary;
import app.l2nx.gs.mobius.essence.vocab.ItemTypeVocabulary;
import app.l2nx.gs.mobius.essence.vocab.ParamFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.BiFunction;
import org.jspecify.annotations.Nullable;
import org.l2jmobius.gameserver.entity.actor.enums.creature.Race;
import org.l2jmobius.gameserver.entity.actor.enums.player.PlayerClass;

/**
 * Mobius condition handlers by registered name; they read constructor-derived values, raw parameters only for bit
 * masks. A condition with no exact canonical predicate stays raw; one engine condition may give several leaves.
 */
final class ConditionLeaves {

    private static final Map<String, BiFunction<Object, Map<String, String>, List<ConditionLeaf>>> DECODERS = build();

    private ConditionLeaves() {}

    static List<ConditionLeaf> decode(String name, Object condition, Map<String, String> raw) {
        final BiFunction<Object, Map<String, String>, List<ConditionLeaf>> decoder = DECODERS.get(name);
        return decoder == null ? List.of(ConditionLeaf.raw()) : decoder.apply(condition, raw);
    }

    private static Map<String, BiFunction<Object, Map<String, String>, List<ConditionLeaf>>> build() {
        final Map<String, BiFunction<Object, Map<String, String>, List<ConditionLeaf>>> m = new HashMap<>();
        m.put("EquipWeapon", (c, raw) -> one(weaponTypes(raw)));
        m.put("EquipArmor", (c, raw) -> one(armorTypes(raw)));
        m.put(
                "EquipShield",
                (c, raw) -> one(ConditionLeaf.of(CASTER_HAS_EQUIPPED_TYPE, false, "armorTypes", "SHIELD")));
        m.put("Op2hWeapon", (c, raw) -> {
            final ConditionLeaf types = weaponTypes(raw);
            return types.type() == null ? one(types) : List.of(types, ConditionLeaf.of(CASTER_HAS_TWO_HANDED_WEAPON));
        });
        m.put("OpEncumbered", (c, raw) -> {
            final List<ConditionLeaf> leaves = new ArrayList<>();
            leaves.add(ConditionLeaf.of(CASTER_WEIGHT_PERCENT, false, "min", integer(c, "_weightPercent")));
            if (integer(c, "_slotsPercent") > 0) {
                leaves.add(ConditionLeaf.raw());
            }
            return leaves;
        });
        m.put("OpAffectedBySkill", (c, raw) -> one(effect(CASTER_HAS_EFFECT, false, c)));
        m.put("OpNotAffectedBySkill", (c, raw) -> one(effect(CASTER_HAS_EFFECT, true, c)));
        m.put("TargetAffectedBySkill", (c, raw) -> one(effect(TARGET_HAS_EFFECT, false, c)));
        m.put("TargetNotAffectedBySkill", (c, raw) -> one(effect(TARGET_HAS_EFFECT, true, c)));
        m.put("OpAlignment", (c, raw) -> {
            final boolean chaotic = "CHAOTIC".equals(name(c, "_alignment"));
            return switch (name(c, "_affectType")) {
                case "CASTER" -> one(new ConditionLeaf(CASTER_IS_CHAOTIC, !chaotic, null));
                case "TARGET" ->
                    List.of(
                            ConditionLeaf.of(TARGET_KIND, false, "actorKinds", ActorKind.PLAYER),
                            new ConditionLeaf(TARGET_IS_CHAOTIC, !chaotic, null));
                case null, default -> one(ConditionLeaf.raw());
            };
        });
        m.put("OpCheckAbnormal", (c, raw) -> {
            final SkillConditionType type = switch (name(c, "_affectType")) {
                case "CASTER" -> CASTER_HAS_ABNORMAL;
                case "TARGET" -> TARGET_HAS_ABNORMAL;
                case null, default -> null;
            };
            if (type == null) {
                return one(ConditionLeaf.raw());
            }
            final int level = integer(c, "_level");
            return one(ConditionLeaf.of(
                    type,
                    !bool(c, "_hasAbnormal"),
                    "abnormalType",
                    name(c, "_type"),
                    "minLevel",
                    level > 0 ? level : null));
        });
        m.put("OpSkill", (c, raw) -> {
            final int level = integer(c, "_skillLevel");
            return one(ConditionLeaf.of(
                    CASTER_HAS_SKILL,
                    !bool(c, "_hasLearned"),
                    "skillId",
                    integer(c, "_skillId"),
                    "minLevel",
                    level,
                    "maxLevel",
                    level));
        });
        m.put(
                "OpSkillAcquire",
                (c, raw) -> one(ConditionLeaf.of(
                        TARGET_HAS_SKILL, !bool(c, "_hasLearned"), "skillId", integer(c, "_skillId"))));
        m.put(
                "OpCheckCastRange",
                (c, raw) -> List.of(
                        ConditionLeaf.of(TARGET_DISTANCE, false, "min", integer(c, "_distance")), ConditionLeaf.raw()));
        m.put("CheckLevel", (c, raw) -> {
            final Integer min = integer(c, "_minLevel");
            final Integer max = integer(c, "_maxLevel");
            return switch (name(c, "_affectType")) {
                case "CASTER" -> one(ConditionLeaf.of(CASTER_LEVEL, false, "min", min, "max", max));
                case "TARGET" ->
                    List.of(
                            ConditionLeaf.of(TARGET_KIND, false, "actorKinds", ActorKind.PLAYER),
                            ConditionLeaf.of(TARGET_LEVEL, false, "min", min, "max", max));
                case null, default -> one(ConditionLeaf.raw());
            };
        });
        m.put("OpCanEscape", (c, raw) -> one(perform(SkillConditionAction.ESCAPE)));
        m.put("CanSummon", (c, raw) -> one(perform(SkillConditionAction.SUMMON_SERVITOR)));
        m.put("CanSummonCubic", (c, raw) -> one(perform(SkillConditionAction.SUMMON_CUBIC)));
        m.put("CanSummonPet", (c, raw) -> one(perform(SkillConditionAction.SUMMON_PET)));
        m.put("CanSummonSiegeGolem", (c, raw) -> one(perform(SkillConditionAction.SUMMON_SIEGE_GOLEM)));
        m.put("CanUntransform", (c, raw) -> one(perform(SkillConditionAction.UNTRANSFORM)));
        m.put("OpResurrection", (c, raw) -> one(perform(SkillConditionAction.RESURRECT)));
        m.put("OpSweeper", (c, raw) -> one(perform(SkillConditionAction.SWEEP)));
        m.put("PossessHolything", (c, raw) -> one(perform(SkillConditionAction.TAKE_CASTLE)));
        m.put("CanTakeFort", (c, raw) -> one(perform(SkillConditionAction.TAKE_FORTRESS)));
        m.put("BuildCamp", (c, raw) -> one(perform(SkillConditionAction.CREATE_SIEGE_HEADQUARTERS)));
        m.put("BuildAdvanceBase", (c, raw) -> one(perform(SkillConditionAction.CREATE_SIEGE_HEADQUARTERS)));
        m.put("OpCallPc", (c, raw) -> one(perform(SkillConditionAction.SUMMON_PLAYER)));
        m.put("CanTransform", (c, raw) -> {
            final Integer id = ParamFormat.parseInt(raw.get("transformId"));
            return one(ConditionLeaf.of(
                    CASTER_CAN_PERFORM,
                    false,
                    "skillConditionAction",
                    SkillConditionAction.TRANSFORM,
                    "transformationId",
                    id != null && id > 0 ? id : null));
        });
        m.put(
                "OpBlink",
                (c, raw) -> one(ConditionLeaf.of(
                        CASTER_CAN_PERFORM,
                        false,
                        "skillConditionAction",
                        SkillConditionAction.BLINK,
                        "range",
                        integer(c, "_range"))));
        m.put(
                "CanBookmarkAddSlot",
                (c, raw) -> one(ConditionLeaf.of(
                        CASTER_CAN_PERFORM,
                        false,
                        "skillConditionAction",
                        SkillConditionAction.EXPAND_TELEPORT_BOOKMARKS,
                        "amount",
                        integer(c, "_teleportBookmarkSlots"))));
        m.put(
                "CanRefuelAirship",
                (c, raw) -> one(ConditionLeaf.of(
                        CASTER_CAN_PERFORM,
                        false,
                        "skillConditionAction",
                        SkillConditionAction.REFUEL_AIRSHIP,
                        "amount",
                        integer(c, "_amount"))));
        m.put(
                "TargetMyParty",
                (c, raw) ->
                        one(ConditionLeaf.of(TARGET_IN_CASTER_PARTY, false, "includeCaster", bool(c, "_includeMe"))));
        m.put("TargetMyPledge", (c, raw) -> one(ConditionLeaf.of(TARGET_IN_CASTER_CLAN)));
        m.put("DeathPoints", (c, raw) -> one(points(c, CharacterResource.DEATH_POINTS)));
        m.put("WolfPoints", (c, raw) -> one(points(c, CharacterResource.WOLF_POINTS)));
        m.put("LightPoints", (c, raw) -> one(points(c, CharacterResource.LIGHT_POINTS)));
        m.put("BeastPoints", (c, raw) -> one(points(c, CharacterResource.BEAST_POINTS)));
        m.put("AssassinationPoints", (c, raw) -> one(points(c, CharacterResource.ASSASSINATION_POINTS)));
        m.put(
                "HasVitalityPoints",
                (c, raw) -> one(ConditionLeaf.of(CASTER_VITALITY_POINTS, false, "min", integer(c, "_amount"))));
        m.put("TargetRace", (c, raw) -> one(targetRace(c)));
        m.put(
                "RemainHpPer",
                (c, raw) -> one(
                        switch (name(c, "_affectType")) {
                            case "CASTER" -> percent(c, CASTER_HP_PERCENT);
                            case "TARGET" -> percent(c, TARGET_HP_PERCENT);
                            case "SUMMON" -> percent(c, SUMMON_HP_PERCENT);
                            case null, default -> ConditionLeaf.raw();
                        }));
        m.put("RemainMpPer", (c, raw) -> one(percent(c, CASTER_MP_PERCENT)));
        m.put("RemainCpPer", (c, raw) -> one(percent(c, CASTER_CP_PERCENT)));
        m.put(
                "OpEnergyMax",
                (c, raw) -> one(ConditionLeaf.of(CASTER_CHARGES, false, "max", integer(c, "_amount") - 1)));
        m.put("EnergySaved", (c, raw) -> one(ConditionLeaf.of(CASTER_CHARGES, false, "min", integer(c, "_amount"))));
        m.put("OpTargetNpc", (c, raw) -> one(ids(TARGET_NPC_ID, "npcIds", field(c, "_npcIds"))));
        m.put("OpTargetDoor", (c, raw) -> one(ids(TARGET_DOOR_ID, "doorIds", field(c, "_doorIds"))));
        m.put("OpHaveSummonedNpc", (c, raw) -> one(ids(CASTER_HAS_SUMMONED_NPC, "npcIds", field(c, "_npcIds"))));
        m.put("OpTargetPc", (c, raw) -> one(ConditionLeaf.of(TARGET_KIND, false, "actorKinds", ActorKind.PLAYER)));
        m.put(
                "OpPkcount",
                (c, raw) -> one(
                        switch (name(c, "_affectType")) {
                            case "CASTER" -> ConditionLeaf.of(CASTER_PK_COUNT, false, "min", 1);
                            case "TARGET" -> ConditionLeaf.of(TARGET_PK_COUNT, false, "min", 1);
                            case null, default -> ConditionLeaf.raw();
                        }));
        m.put("OpNotCursed", (c, raw) -> one(ConditionLeaf.not(CASTER_HAS_CURSED_WEAPON)));
        m.put("ConsumeBody", (c, raw) -> one(ConditionLeaf.of(TARGET_IS_CORPSE)));
        m.put("OpSoulMax", (c, raw) -> one(ConditionLeaf.of(CASTER_HAS_MAX_SOULS, true, "soulType", soulType(c))));
        m.put(
                "SoulSaved",
                (c, raw) -> one(
                        ConditionLeaf.of(CASTER_SOULS, false, "min", integer(c, "_amount"), "soulType", soulType(c))));
        m.put("OpCheckClassList", (c, raw) -> one(classes(c)));
        m.put("CannotUseInTransform", (c, raw) -> {
            final int id = integer(c, "_transformId");
            return one(ConditionLeaf.of(CASTER_IS_TRANSFORMED, true, "transformationIds", id > 0 ? id : null));
        });
        m.put("OpNotInstantzone", (c, raw) -> one(ConditionLeaf.not(CASTER_IN_INSTANCE)));
        m.put(
                "NotInUnderwater",
                (c, raw) -> one(ConditionLeaf.of(CASTER_IN_ZONE_KIND, true, "zoneKinds", ZoneKind.WATER)));
        m.put("OpHome", (c, raw) -> one(residence(name(c, "_type"))));
        m.put(
                "OpCheckResidence",
                (c, raw) -> one(
                        bool(c, "_isWithin")
                                ? ConditionLeaf.of(
                                        CASTER_CLAN_HAS_RESIDENCE,
                                        false,
                                        "residenceType",
                                        ResidenceType.CLAN_HALL,
                                        "residenceIds",
                                        join(field(c, "_residenceIds")))
                                : ConditionLeaf.raw()));
        m.put("OpWyvern", (c, raw) -> one(ConditionLeaf.of(CASTER_IS_MOUNTED, false, "mountTypes", MountType.WYVERN)));
        m.put(
                "OpStrider",
                (c, raw) -> one(ConditionLeaf.of(CASTER_IS_MOUNTED, false, "mountTypes", MountType.STRIDER)));
        m.put("OpHaveSummon", (c, raw) -> one(ConditionLeaf.of(CASTER_HAS_SERVITOR)));
        m.put("OpNeedAgathion", (c, raw) -> one(ConditionLeaf.of(CASTER_HAS_AGATHION)));
        m.put("OpHasRecallCreature", (c, raw) -> one(ConditionLeaf.of(CASTER_HAS_RECALL_CREATURE)));
        m.put("OpChangeWeapon", (c, raw) -> one(ConditionLeaf.of(CASTER_HAS_CHANGEABLE_WEAPON)));
        m.put("NotFeared", (c, raw) -> one(ConditionLeaf.not(TARGET_IS_FEARED)));
        m.put("OpMainjob", (c, raw) -> one(ConditionLeaf.not(CASTER_IS_SUB_CLASS_ACTIVE)));
        m.put(
                "CheckSex",
                (c, raw) -> one(ConditionLeaf.of(
                        CASTER_SEX,
                        false,
                        "characterSex",
                        bool(c, "_isFemale") ? CharacterSex.FEMALE : CharacterSex.MALE)));
        m.put("OpPledge", (c, raw) -> one(ConditionLeaf.of(CASTER_CLAN_LEVEL, false, "min", integer(c, "_level"))));
        m.put("OpInZone", (c, raw) -> {
            final Integer zoneId = ParamFormat.parseInt(raw.get("zoneId"));
            return one(
                    zoneId == null ? ConditionLeaf.raw() : ConditionLeaf.of(CASTER_IN_ZONE, false, "zoneIds", zoneId));
        });
        return Map.copyOf(m);
    }

    private static List<ConditionLeaf> one(ConditionLeaf leaf) {
        return List.of(leaf);
    }

    private static ConditionLeaf perform(SkillConditionAction action) {
        return ConditionLeaf.of(CASTER_CAN_PERFORM, false, "skillConditionAction", action);
    }

    private static ConditionLeaf weaponTypes(Map<String, String> raw) {
        final List<String> types = ItemTypeVocabulary.weaponTypes(ParamFormat.split(raw.get("weaponType")));
        return types == null
                ? ConditionLeaf.raw()
                : ConditionLeaf.of(CASTER_HAS_EQUIPPED_TYPE, false, "weaponTypes", String.join(",", types));
    }

    private static ConditionLeaf armorTypes(Map<String, String> raw) {
        final List<String> types = ItemTypeVocabulary.armorTypes(ParamFormat.split(raw.get("armorType")));
        return types == null
                ? ConditionLeaf.raw()
                : ConditionLeaf.of(CASTER_HAS_EQUIPPED_TYPE, false, "armorTypes", String.join(",", types));
    }

    // The engine tests "an effect of the skill at or above the level"; level 0 means any level.
    private static ConditionLeaf effect(SkillConditionType type, boolean negated, Object c) {
        final int level = integer(c, "_skillLevel");
        return ConditionLeaf.of(type, negated, "skillId", integer(c, "_skillId"), "minLevel", level > 0 ? level : null);
    }

    private static ConditionLeaf points(Object c, CharacterResource resource) {
        final int amount = integer(c, "_amount");
        final boolean less = EngineFields.has(c, "_less") && bool(c, "_less");
        return ConditionLeaf.of(CASTER_RESOURCE, false, "characterResource", resource, less ? "max" : "min", amount);
    }

    private static ConditionLeaf percent(Object c, SkillConditionType type) {
        final String bound = "LESS".equals(name(c, "_percentType")) ? "max" : "min";
        return ConditionLeaf.of(type, false, bound, integer(c, "_amount"));
    }

    private static ConditionLeaf targetRace(Object c) {
        final TreeSet<String> characterRaces = new TreeSet<>();
        final TreeSet<String> npcRaces = new TreeSet<>();
        for (Object item : (Collection<?>) EngineFields.require(c, "_races")) {
            final Race race = (Race) item;
            final CharacterRace characterRace = CreatureVocabulary.characterRace(race);
            final NpcRace npcRace = CreatureVocabulary.npcRace(race);
            if (characterRace == null && npcRace == null) {
                return ConditionLeaf.raw();
            }
            if (characterRace != null) {
                characterRaces.add(characterRace.name());
            }
            if (npcRace != null) {
                npcRaces.add(npcRace.name());
            }
        }
        return ConditionLeaf.of(
                TARGET_RACE,
                false,
                "characterRaces",
                characterRaces.isEmpty() ? null : String.join(",", characterRaces),
                "npcRaces",
                npcRaces.isEmpty() ? null : String.join(",", npcRaces));
    }

    private static ConditionLeaf classes(Object c) {
        final SkillConditionType type = switch (name(c, "_affectType")) {
            case "CASTER" -> CASTER_CLASS;
            case "TARGET" -> TARGET_CLASS;
            case null, default -> null;
        };
        if (type == null) {
            return ConditionLeaf.raw();
        }
        final TreeSet<String> classes = new TreeSet<>();
        for (Object item : (Collection<?>) EngineFields.require(c, "_classIds")) {
            // StatSet.getEnumList leaves the whole list as strings when one token names no engine class.
            final CharacterClass clazz =
                    item instanceof PlayerClass playerClass ? CharacterClassVocabulary.clazz(playerClass) : null;
            if (clazz == null) {
                return ConditionLeaf.raw();
            }
            classes.add(clazz.name());
        }
        return ConditionLeaf.of(type, !bool(c, "_isWithin"), "characterClasses", String.join(",", classes));
    }

    private static ConditionLeaf residence(@Nullable String type) {
        final ResidenceType residenceType = switch (type) {
            case "CASTLE" -> ResidenceType.CASTLE;
            case "FORTRESS" -> ResidenceType.FORTRESS;
            case "CLANHALL" -> ResidenceType.CLAN_HALL;
            case null, default -> null;
        };
        return residenceType == null
                ? ConditionLeaf.raw()
                : ConditionLeaf.of(CASTER_CLAN_HAS_RESIDENCE, false, "residenceType", residenceType);
    }

    private static ConditionLeaf ids(SkillConditionType type, String key, @Nullable Object ids) {
        final String joined = join(ids);
        return joined == null ? ConditionLeaf.raw() : ConditionLeaf.of(type, false, key, joined);
    }

    private static @Nullable SoulType soulType(Object c) {
        final Object type = EngineFields.read(c, "_type");
        return type == null ? null : SoulType.valueOf(((Enum<?>) type).name());
    }

    private static @Nullable String join(@Nullable Object ids) {
        if (!(ids instanceof Collection<?> collection) || collection.isEmpty()) {
            return null;
        }
        final TreeSet<Integer> sorted = new TreeSet<>();
        collection.forEach(id -> sorted.add((Integer) id));
        return String.join(",", sorted.stream().map(String::valueOf).toList());
    }

    private static @Nullable Object field(Object c, String name) {
        return EngineFields.read(c, name);
    }

    private static int integer(Object c, String name) {
        return ((Number) EngineFields.require(c, name)).intValue();
    }

    private static boolean bool(Object c, String name) {
        return (Boolean) EngineFields.require(c, name);
    }

    private static @Nullable String name(Object c, String name) {
        final Object value = EngineFields.require(c, name);
        return value == null ? null : ((Enum<?>) value).name();
    }
}
