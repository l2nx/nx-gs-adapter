package app.l2nx.gs.mobius.essence.skill.effect;

import app.l2nx.gs.adapter.api.Vocabularies;
import app.l2nx.gs.adapter.api.domain.character.state.MovementState;
import app.l2nx.gs.adapter.api.domain.character.state.RelativePosition;
import app.l2nx.gs.adapter.api.domain.skill.condition.SkillConditionLogic;
import app.l2nx.gs.adapter.api.domain.skill.condition.SkillConditionType;
import app.l2nx.gs.adapter.api.domain.stat.Stat;
import app.l2nx.gs.adapter.api.domain.stat.StatOperation;
import app.l2nx.gs.adapter.api.kafka.sync.gd.StatModifier;
import app.l2nx.gs.adapter.api.kafka.sync.gd.skill.condition.SkillConditionNode;
import app.l2nx.gs.mobius.essence.engine.EngineFields;
import app.l2nx.gs.mobius.essence.vocab.ItemTypeVocabulary;
import app.l2nx.gs.mobius.essence.vocab.ParamFormat;
import app.l2nx.gs.mobius.essence.vocab.StatVocabulary;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.jspecify.annotations.Nullable;

/**
 * Generic stat bases ({@code AbstractStatEffect} and variants) are read from constructor-computed fields; handlers that
 * write stats their own way are decoded by name. Mobius {@code DIFF} maps to {@code ADD}, {@code PER} to {@code PERCENT}.
 */
final class EffectStatModifiers {

    private static final String DIFF = "DIFF";
    private static final String PER = "PER";
    private static final String[] MAGIC_TYPE_STATS = {"P_SKILL", "M_SKILL", "STATIC_SKILL", "SONG_DANCE"};
    private static final List<String> SPEED_STATS =
            List.of("RUN_SPEED", "WALK_SPEED", "SWIM_RUN_SPEED", "SWIM_WALK_SPEED", "FLY_RUN_SPEED", "FLY_WALK_SPEED");

    private EffectStatModifiers() {}

    static @Nullable List<StatModifier> of(Object effect, String handler, Map<String, String> raw) {
        final List<StatModifier> out = new ArrayList<>();
        if (extendsClass(effect, "AbstractStatEffect")) {
            final String mode = enumName(EngineFields.require(effect, "_mode"));
            final boolean add = DIFF.equals(mode);
            final Object stat = EngineFields.require(effect, add ? "_addStat" : "_mulStat");
            add(out, enumName(stat), mode, number(effect, "_amount"), statConditions(effect, raw));
        } else if (extendsClass(effect, "AbstractStatAddEffect")) {
            add(out, enumName(EngineFields.require(effect, "_stat")), DIFF, number(effect, "_amount"), null);
        } else if (extendsClass(effect, "AbstractStatPercentEffect")) {
            add(out, enumName(EngineFields.require(effect, "_stat")), PER, number(effect, "_amount"), null);
        } else {
            custom(out, effect, handler, raw);
        }
        return out.isEmpty() ? null : out;
    }

    private static void custom(List<StatModifier> out, Object effect, String handler, Map<String, String> raw) {
        switch (handler) {
            case "StatUp", "AttackAttribute", "DefenceAttribute" -> {
                final double amount = number(effect, "_amount");
                final Object single = EngineFields.require(effect, "_singleStat");
                final Collection<?> stats = single != null
                        ? List.of(single)
                        : (Collection<?>) EngineFields.require(effect, "_multipleStats");
                stats.forEach(stat -> add(out, enumName(stat), DIFF, amount, null));
            }
            case "Speed" -> {
                final String mode = enumName(EngineFields.require(effect, "_mode"));
                final double amount = number(effect, "_amount");
                final SkillConditionNode weapon = weaponCondition(raw);
                SPEED_STATS.forEach(stat -> add(out, stat, mode, amount, weapon));
            }
            case "ReflectSkill" ->
                add(out, enumName(EngineFields.require(effect, "_stat")), DIFF, number(effect, "_amount"), null);
            case "AttackTrait", "DefenceTrait" -> traits(out, handler.equals("AttackTrait"), raw);
            case "MagicMpCost" -> magicType(out, effect, "MP_CONSUME", PER);
            case "Reuse" -> magicType(out, effect, "REUSE", PER);
            case "SkillEvasion" -> magicType(out, effect, "EVASION", DIFF);
            case "ResistAbnormalByCategory" -> {
                if ("DEBUFF".equals(enumName(EngineFields.require(effect, "_slot")))) {
                    add(out, "RESIST_ABNORMAL_DEBUFF", PER, number(effect, "_amount"), null);
                }
            }
            case "ResistDispelByCategory" -> {
                if ("BUFF".equals(enumName(EngineFields.require(effect, "_slot")))) {
                    add(out, "RESIST_DISPEL_BUFF", PER, number(effect, "_amount"), null);
                }
            }
            case "EnlargeSlot" -> {
                final String type = enumName(EngineFields.require(effect, "_type"));
                final String stat = switch (type) {
                    case "TRADE_BUY", "TRADE_SELL", "RECIPE_DWARVEN", "RECIPE_COMMON", "STORAGE_PRIVATE" -> type;
                    default -> "INVENTORY_NORMAL";
                };
                add(out, stat, DIFF, number(effect, "_amount"), null);
            }
            case "DamageByAttack" -> {
                final String stat = switch (enumName(EngineFields.require(effect, "_type"))) {
                    case "PK" -> "PVP_DAMAGE_TAKEN";
                    case "ENEMY_ALL" -> "PVE_DAMAGE_TAKEN";
                    case "MOB" -> "PVE_DAMAGE_TAKEN_MONSTER";
                    case "BOSS" -> "PVE_DAMAGE_TAKEN_RAID";
                    default -> null;
                };
                if (stat != null) {
                    add(out, stat, DIFF, number(effect, "_value"), null);
                }
            }
            case "ReduceDropPenalty" -> dropPenalty(out, effect);
            case "VampiricAttack" -> add(out, "ABSORB_DAMAGE_PERCENT", DIFF, number(effect, "_amount"), null);
            case "MpVampiricAttack" -> add(out, "ABSORB_MANA_DAMAGE_PERCENT", DIFF, number(effect, "_amount"), null);
            case "CriticalRatePositionBonus" -> positional(out, effect, "CRITICAL_RATE");
            case "CriticalDamagePosition" -> positional(out, effect, "CRITICAL_DAMAGE");
            case "NightStatModify" ->
                add(
                        out,
                        enumName(EngineFields.require(effect, "_stat")),
                        enumName(EngineFields.require(effect, "_mode")),
                        number(effect, "_amount"),
                        leaf(SkillConditionType.WORLD_IS_NIGHT, "night", null, null));
            case "StatAddForStat" -> {
                final String stat = enumName(EngineFields.require(effect, "_stat"));
                final int min = ((Number) EngineFields.require(effect, "_min")).intValue();
                final int max = ((Number) EngineFields.require(effect, "_max")).intValue();
                final Map<String, String> bounds = new TreeMap<>();
                bounds.put("min", Integer.toString(min));
                if (max != Integer.MAX_VALUE) {
                    bounds.put("max", Integer.toString(max));
                }
                final Map<String, String> paramsRaw = new TreeMap<>(bounds);
                paramsRaw.put("stat", stat);
                final Stat baseStat =
                        StatVocabulary.canonical(stat, null, null).getFirst().stat();
                final SkillConditionNode condition;
                if (baseStat == null) {
                    condition = SkillConditionNode.builder()
                            .typeRaw("stat")
                            .paramsRaw(paramsRaw)
                            .build();
                } else {
                    bounds.put("stat", baseStat.name());
                    condition = leaf(SkillConditionType.CASTER_BASE_STAT, "stat", bounds, paramsRaw);
                }
                add(
                        out,
                        enumName(EngineFields.require(effect, "_addStat")),
                        DIFF,
                        number(effect, "_amount"),
                        condition);
            }
            case "StatByMoveType" -> {
                final String moveType = enumName(EngineFields.require(effect, "_type"));
                final SkillConditionNode condition = leaf(
                        SkillConditionType.CASTER_MOVEMENT_STATE,
                        "MoveType",
                        Map.of("movementStates", MovementState.valueOf(moveType).name()),
                        Map.of("type", moveType));
                add(out, enumName(EngineFields.require(effect, "_stat")), DIFF, number(effect, "_value"), condition);
            }
            case "StatAddForLevel" -> {
                final String stat = enumName(EngineFields.require(effect, "_stat"));
                @SuppressWarnings("unchecked")
                final Map<Integer, Number> values = (Map<Integer, Number>) EngineFields.require(effect, "_values");
                new TreeMap<>(values)
                        .forEach((level, amount) -> add(
                                out,
                                stat,
                                DIFF,
                                amount.doubleValue(),
                                leaf(
                                        SkillConditionType.CASTER_LEVEL,
                                        "level",
                                        Map.of("min", level.toString(), "max", level.toString()),
                                        null)));
            }
            case "StatAddForMp" -> {
                final int mp = ((Number) EngineFields.require(effect, "_mp")).intValue();
                add(
                        out,
                        enumName(EngineFields.require(effect, "_stat")),
                        DIFF,
                        number(effect, "_amount"),
                        leaf(SkillConditionType.CASTER_MAX_MP, "mp", Map.of("min", Integer.toString(mp)), null));
            }
            default -> {}
        }
    }

    private static void positional(List<StatModifier> out, Object effect, String stat) {
        final String position = enumName(EngineFields.require(effect, "_position"));
        final RelativePosition relative = switch (position) {
            case "FRONT" -> RelativePosition.FRONT;
            case "SIDE" -> RelativePosition.SIDE;
            case "BACK" -> RelativePosition.BEHIND;
            default -> null;
        };
        final SkillConditionNode condition = relative == null
                ? rawLeaf("position", "position", position)
                : leaf(
                        SkillConditionType.CASTER_POSITION_TO_TARGET,
                        "position",
                        Map.of("relativePositions", relative.name()),
                        Map.of("position", position));
        add(out, stat, PER, number(effect, "_amount"), condition);
    }

    private static void add(
            List<StatModifier> out,
            String statRaw,
            String mode,
            double amount,
            @Nullable SkillConditionNode condition) {
        final StatOperation operation =
                DIFF.equals(mode) ? StatOperation.ADD : PER.equals(mode) ? StatOperation.PERCENT : null;
        for (StatVocabulary.Canonical canonical : StatVocabulary.canonical(statRaw, operation, amount)) {
            out.add(modifier(canonical.stat(), statRaw, canonical.operation(), mode, canonical.value(), condition));
        }
    }

    private static StatModifier modifier(
            @Nullable Stat stat,
            String statRaw,
            @Nullable StatOperation operation,
            String operationRaw,
            @Nullable Double value,
            @Nullable SkillConditionNode condition) {
        return StatModifier.builder()
                .stat(stat)
                .statRaw(statRaw)
                .operation(operation)
                .operationRaw(operationRaw)
                .value(value)
                .conditionTree(condition)
                .build();
    }

    // Trait handlers take {TRAIT: percent} pairs; the engine sums them per trait.
    private static void traits(List<StatModifier> out, boolean attack, Map<String, String> raw) {
        raw.forEach((trait, percent) -> {
            final Double value = ParamFormat.parseNumber(percent);
            if (value != null) {
                final String statRaw = (attack ? "ATTACK_TRAIT_" : "DEFENCE_TRAIT_") + trait;
                out.add(modifier(StatVocabulary.trait(trait, attack), statRaw, StatOperation.ADD, DIFF, value, null));
            }
        });
    }

    // Per magic type handlers (0 physical, 1 magic, 2 static, 3 dance / song) keep their own engine tables.
    private static void magicType(List<StatModifier> out, Object effect, String axis, String mode) {
        final int magicType = ((Number) EngineFields.require(effect, "_magicType")).intValue();
        final String statRaw = axis + "_TYPE_" + magicType;
        final Stat stat = magicType >= 0 && magicType < MAGIC_TYPE_STATS.length
                ? Vocabularies.fromToken(Stat.class, MAGIC_TYPE_STATS[magicType] + "_" + axis)
                : null;
        final StatOperation operation = DIFF.equals(mode) ? StatOperation.ADD : StatOperation.PERCENT;
        out.add(modifier(stat, statRaw, operation, mode, number(effect, "_amount"), null));
    }

    private static void dropPenalty(List<StatModifier> out, Object effect) {
        final String type = enumName(EngineFields.require(effect, "_type"));
        final List<String> sources = switch (type) {
            case "MOB" -> List.of("MOB");
            case "PK" -> List.of("PVP");
            case "RAID" -> List.of("RAID");
            case "ANY" -> List.of("MOB", "PVP", "RAID");
            default -> List.of();
        };
        final double exp = number(effect, "_exp");
        final double deathPenalty = number(effect, "_deathPenalty");
        for (String source : sources) {
            add(out, "REDUCE_EXP_LOST_BY_" + source, PER, exp, null);
            add(out, "REDUCE_DEATH_PENALTY_BY_" + source, PER, deathPenalty, null);
        }
    }

    private static @Nullable SkillConditionNode statConditions(Object effect, Map<String, String> raw) {
        final List<SkillConditionNode> leaves = new ArrayList<>();
        final SkillConditionNode weapon = weaponCondition(raw);
        if (weapon != null) {
            leaves.add(weapon);
        }
        final List<String> armor = ParamFormat.split(raw.get("armorType"));
        if (!armor.isEmpty()) {
            final List<String> types = ItemTypeVocabulary.armorTypes(armor);
            leaves.add(
                    types == null
                            ? rawLeaf("ConditionUsingItemType", "armorType", raw.get("armorType"))
                            : leaf(
                                    SkillConditionType.CASTER_HAS_EQUIPPED_TYPE,
                                    "ConditionUsingItemType",
                                    Map.of("armorTypes", String.join(",", types)),
                                    Map.of("armorType", raw.get("armorType"))));
        }
        flag(leaves, raw, "inCombat", SkillConditionType.CASTER_IN_COMBAT, "ConditionPlayerIsInCombat");
        flag(leaves, raw, "magicWeapon", SkillConditionType.CASTER_HAS_MAGIC_WEAPON, "ConditionUsingMagicWeapon");
        flag(
                leaves,
                raw,
                "twoHandWeapon",
                SkillConditionType.CASTER_HAS_TWO_HANDED_WEAPON,
                "ConditionUsingTwoHandWeapon");
        final Object hpPercent = EngineFields.read(effect, "_hpPercent");
        if (hpPercent instanceof Number percent && percent.intValue() > 0) {
            final String max = Integer.toString(percent.intValue());
            leaves.add(leaf(
                    SkillConditionType.CASTER_HP_PERCENT, "hpPercent", Map.of("max", max), Map.of("hpPercent", max)));
        }
        if (leaves.isEmpty()) {
            return null;
        }
        return leaves.size() == 1
                ? leaves.get(0)
                : SkillConditionNode.builder()
                        .logic(SkillConditionLogic.AND)
                        .children(leaves)
                        .build();
    }

    private static @Nullable SkillConditionNode weaponCondition(Map<String, String> raw) {
        final List<String> weapons = ParamFormat.split(raw.get("weaponType"));
        if (weapons.isEmpty()) {
            return null;
        }
        final List<String> types = ItemTypeVocabulary.weaponTypes(weapons);
        return types == null
                ? rawLeaf("ConditionUsingItemType", "weaponType", raw.get("weaponType"))
                : leaf(
                        SkillConditionType.CASTER_HAS_EQUIPPED_TYPE,
                        "ConditionUsingItemType",
                        Map.of("weaponTypes", String.join(",", types)),
                        Map.of("weaponType", raw.get("weaponType")));
    }

    // The engine boolean is the required state; false means the opposite state is required.
    private static void flag(
            List<SkillConditionNode> leaves,
            Map<String, String> raw,
            String key,
            SkillConditionType type,
            String typeRaw) {
        final Boolean required = ParamFormat.parseBool(raw.get(key));
        if (required != null) {
            leaves.add(SkillConditionNode.builder()
                    .type(type)
                    .typeRaw(typeRaw)
                    .negated(!required)
                    .paramsRaw(Map.of(key, raw.get(key)))
                    .build());
        }
    }

    private static SkillConditionNode leaf(
            SkillConditionType type,
            String typeRaw,
            @Nullable Map<String, String> params,
            @Nullable Map<String, String> paramsRaw) {
        return SkillConditionNode.builder()
                .type(type)
                .typeRaw(typeRaw)
                .params(params)
                .paramsRaw(paramsRaw)
                .build();
    }

    private static SkillConditionNode rawLeaf(String typeRaw, String key, @Nullable String value) {
        return SkillConditionNode.builder()
                .typeRaw(typeRaw)
                .paramsRaw(value == null ? null : Map.of(key, value))
                .build();
    }

    private static boolean extendsClass(Object effect, String simpleName) {
        for (Class<?> c = effect.getClass(); c != null; c = c.getSuperclass()) {
            if (c.getSimpleName().equals(simpleName)) {
                return true;
            }
        }
        return false;
    }

    private static double number(Object effect, String field) {
        return ((Number) EngineFields.require(effect, field)).doubleValue();
    }

    private static String enumName(Object value) {
        return ((Enum<?>) value).name();
    }
}
