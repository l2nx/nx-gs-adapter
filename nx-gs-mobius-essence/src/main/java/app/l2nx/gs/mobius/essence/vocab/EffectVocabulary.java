package app.l2nx.gs.mobius.essence.vocab;

import static app.l2nx.gs.adapter.api.domain.skill.effect.SkillEffectType.*;
import static app.l2nx.gs.mobius.essence.vocab.ParamFormat.copyBool;
import static app.l2nx.gs.mobius.essence.vocab.ParamFormat.copyList;
import static app.l2nx.gs.mobius.essence.vocab.ParamFormat.copyMsAsSec;
import static app.l2nx.gs.mobius.essence.vocab.ParamFormat.copyNumber;
import static app.l2nx.gs.mobius.essence.vocab.ParamFormat.parseNumber;

import app.l2nx.gs.adapter.api.Vocabularies;
import app.l2nx.gs.adapter.api.domain.character.CharacterRace;
import app.l2nx.gs.adapter.api.domain.character.resource.CharacterResource;
import app.l2nx.gs.adapter.api.domain.skill.effect.EscapeDestination;
import app.l2nx.gs.adapter.api.domain.skill.effect.SkillEffectCategory;
import app.l2nx.gs.adapter.api.domain.skill.effect.SkillEffectType;
import app.l2nx.gs.adapter.api.domain.skill.kind.SkillMagicType;
import app.l2nx.gs.adapter.api.domain.skill.target.SkillTargetType;
import app.l2nx.gs.adapter.api.domain.stat.Stat;
import app.l2nx.gs.adapter.api.domain.stat.StatOperation;
import app.l2nx.gs.adapter.api.domain.world.ActorKind;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;
import org.l2jmobius.gameserver.entity.actor.enums.creature.InstanceType;
import org.l2jmobius.gameserver.entity.actor.enums.creature.Race;
import org.l2jmobius.gameserver.mechanics.skill.targets.TargetType;

/**
 * Mobius effect handlers by name to canonical type, params and magnitude. Pure stat handlers are not listed (they map
 * to {@code STAT_MODIFIER} through the modifiers they write); a handler with no entry stays raw.
 */
public final class EffectVocabulary {

    public record Spec(
            Function<Map<String, String>, @Nullable SkillEffectType> type,
            BiConsumer<Map<String, String>, Map<String, String>> params,
            Function<Map<String, String>, @Nullable Double> value) {}

    private static final BiConsumer<Map<String, String>, Map<String, String>> NO_PARAMS = (raw, out) -> {};
    private static final Function<Map<String, String>, @Nullable Double> NO_VALUE = raw -> null;

    private static final Map<String, List<Spec>> SPECS = build();

    private EffectVocabulary() {}

    /** One spec per wire record the handler yields; empty when the handler has no canonical type. */
    public static List<Spec> specs(String handler) {
        return SPECS.getOrDefault(handler, List.of());
    }

    private static Map<String, List<Spec>> build() {
        final Map<String, List<Spec>> m = new HashMap<>();
        put(m, "PhysicalDamage", PHYSICAL_DAMAGE, power(), (raw, out) -> {
            copyNumber(raw, "criticalChance", out, "criticalChancePercent");
            copyBool(raw, "ignoreShieldDefence", out, "ignoreShield");
            copyBool(raw, "overHit", out, "overHit");
        });
        put(m, "PhysicalSoulDamage", PHYSICAL_SOUL_DAMAGE, power(), (raw, out) -> {
            copyNumber(raw, "criticalChance", out, "criticalChancePercent");
            copyBool(raw, "ignoreShieldDefence", out, "ignoreShield");
            copyBool(raw, "overHit", out, "overHit");
        });
        put(m, "PhysicalDamageByTargets", PHYSICAL_DAMAGE_BY_TARGETS, power(), NO_PARAMS);
        put(m, "MagicalDamage", MAGIC_DAMAGE, power(), (raw, out) -> {
            copyBool(raw, "overHit", out, "overHit");
            copyNumber(raw, "raceModifier", out, "bonusRaceRate");
            copyNumber(raw, "debuffModifier", out, "debuffBonusRate");
            npcRaces(raw.get("races"), out);
        });
        put(m, "MagicalSoulDamage", MAGIC_SOUL_DAMAGE, power(), NO_PARAMS);
        put(
                m,
                "MagicalDamageByAbnormalSlot",
                MAGIC_DAMAGE_BY_ABNORMAL,
                power(),
                (raw, out) -> abnormalTypes(raw.get("abnormalType"), out));
        put(m, "MagicalDamageMp", MP_DAMAGE, power(), (raw, out) -> {
            copyBool(raw, "critical", out, "critical");
            copyNumber(raw, "criticalLimit", out, "criticalLimit");
        });
        put(m, "RealDamage", FIXED_DAMAGE, power(), EffectVocabulary::operation);
        put(m, "FatalBlow", BLOW_DAMAGE, power(), (raw, out) -> {
            copyNumber(raw, "criticalChance", out, "criticalChancePercent");
            copyBool(raw, "overHit", out, "overHit");
            abnormalTypes(raw.get("abnormalType"), out);
            if (out.containsKey("abnormalTypes")) {
                copyNumber(raw, "abnormalPower", out, "abnormalPower");
            }
        });
        put(m, "Backstab", BACKSTAB_DAMAGE, power(), (raw, out) -> {
            copyNumber(raw, "criticalChance", out, "criticalChancePercent");
            copyBool(raw, "overHit", out, "overHit");
        });
        put(m, "SoulBlow", SOUL_BLOW_DAMAGE, power(), (raw, out) -> copyBool(raw, "overHit", out, "overHit"));
        put(m, "HpDrain", HP_DRAIN, power(), (raw, out) -> copyNumber(raw, "percentage", out, "absorbPercent"));
        put(m, "Lethal", INSTANT_KILL, NO_VALUE, (raw, out) -> {
            copyNumber(raw, "fullLethal", out, "lethalChancePercent");
            copyNumber(raw, "halfLethal", out, "halfKillChancePercent");
        });
        put(m, "DamOverTime", DAMAGE_OVER_TIME, power(), (raw, out) -> copyBool(raw, "canKill", out, "canKill"));
        put(
                m,
                "DamOverTimePercent",
                DAMAGE_OVER_TIME_PERCENT,
                power(),
                (raw, out) -> copyBool(raw, "canKill", out, "canKill"));
        put(m, "ManaDamOverTime", MP_DAMAGE_OVER_TIME, power(), NO_PARAMS);
        put(m, "MagicalDamageRange", MAGIC_DAMAGE_SHIELDABLE, power(), (raw, out) -> {
            copyNumber(raw, "shieldDefPercent", out, "shieldDefPercent");
        });
        put(m, "DeathLink", MAGIC_DAMAGE_BY_LOW_HP, power(), NO_PARAMS);
        put(m, "PhysicalDamageHpLink", PHYSICAL_DAMAGE_BY_LOW_HP, power(), (raw, out) -> {
            copyNumber(raw, "criticalChance", out, "criticalChancePercent");
            copyBool(raw, "overHit", out, "overHit");
        });
        put(m, "EnergyDamage", CHARGE_DAMAGE, power(), (raw, out) -> {
            copyNumber(raw, "criticalChance", out, "criticalChancePercent");
            copyBool(raw, "ignoreShieldDefence", out, "ignoreShield");
            copyBool(raw, "overHit", out, "overHit");
        });
        put(m, "Heal", HP_HEAL, power(), NO_PARAMS);
        put(m, "HealPercent", HP_HEAL_PERCENT, power(), NO_PARAMS);
        put(m, "HealOverTime", HP_HEAL_OVER_TIME, power(), NO_PARAMS);
        put(m, "HpCpHeal", HP_CP_HEAL, power(), NO_PARAMS);
        put(m, "HpByLevel", HP_HEAL_FLAT, power(), NO_PARAMS);
        put(m, "CpHealPercent", CP_HEAL_PERCENT, power(), NO_PARAMS);
        put(m, "CpHealOverTime", CP_HEAL_OVER_TIME, power(), NO_PARAMS);
        put(m, "ManaHeal", MP_HEAL, power(), NO_PARAMS);
        put(m, "ManaHealPercent", MP_HEAL_PERCENT, power(), NO_PARAMS);
        put(m, "ManaHealOverTime", MP_HEAL_OVER_TIME, power(), NO_PARAMS);
        put(m, "ManaHealByLevel", MP_HEAL_BY_LEVEL, power(), NO_PARAMS);
        byMode(m, "Hp", HP_HEAL_FLAT, HP_HEAL_PERCENT);
        byMode(m, "Mp", MP_HEAL_FLAT, MP_HEAL_PERCENT);
        byMode(m, "Cp", CP_HEAL_FLAT, CP_HEAL_PERCENT);
        put(m, "Resurrection", RESURRECT, power(), (raw, out) -> {
            copyNumber(raw, "hpPercent", out, "hpPercent");
            copyNumber(raw, "mpPercent", out, "mpPercent");
            copyNumber(raw, "cpPercent", out, "cpPercent");
        });
        plain(m, "NoblesseBless", KEEP_BUFFS_ON_DEATH);
        plain(m, "ProtectionBlessing", PK_DEATH_PROTECTION);
        plain(m, "Lucky", NO_DEATH_PENALTY);
        plain(m, "RebalanceHP", REBALANCE_PARTY_HP);
        put(m, "EnlargeAbnormalSlot", INCREASE_BUFF_SLOTS, number("slots"), NO_PARAMS);
        put(m, "MpConsumePerLevel", MP_UPKEEP_BY_LEVEL, power(), NO_PARAMS);
        put(m, "AbsorbDamage", DAMAGE_ABSORB_SHIELD, number("damage"), (raw, out) -> {
            copyNumber(raw, "hits", out, "hits");
            operation(raw, out);
        });
        put(m, "ReduceDamage", DAMAGE_REDUCTION, number("amount"), EffectVocabulary::operation);
        put(m, "AbnormalShield", BLOCK_NEXT_DEBUFFS, number("times"), NO_PARAMS);
        plain(m, "PhysicalShieldAngleAll", SHIELD_BLOCK_ALL_ANGLES);
        put(
                m,
                "BlockActions",
                BLOCK_ALL_ACTIONS,
                NO_VALUE,
                (raw, out) -> copyList(raw, "allowedSkills", out, "allowedSkillIds"));
        plain(m, "BlockControl", BLOCK_CONTROL);
        plain(m, "Root", ROOT);
        plain(m, "BlockMove", IMMOBILIZE_SELF);
        plain(m, "ImmobilePetBuff", IMMOBILIZE_PET);
        put(
                m,
                "BlockAction",
                BLOCK_SPECIFIC_ACTIONS,
                NO_VALUE,
                (raw, out) -> copyList(raw, "blockedActions", out, "actionIds"));
        put(m, "Confuse", CONFUSION, NO_VALUE, chance("chance"));
        plain(m, "Compelling", COMPEL);
        plain(m, "Fear", FEAR);
        plain(m, "Mute", BLOCK_MAGIC_SKILLS);
        plain(m, "PhysicalMute", BLOCK_PHYSICAL_SKILLS);
        plain(m, "PhysicalAttackMute", BLOCK_PHYSICAL_ATTACK);
        put(m, "BlockSkill", BLOCK_SKILLS, NO_VALUE, (raw, out) -> {
            copyList(raw, "skillIds", out, "skillIds");
            magicTypes(raw.get("magicTypes"), out);
        });
        put(m, "DisableSkill", BLOCK_SKILLS, NO_VALUE, (raw, out) -> copyList(raw, "disable", out, "skillIds"));
        plain(m, "BlockResurrection", BLOCK_RESURRECTION);
        plain(m, "BlockChat", BLOCK_CHAT);
        plain(m, "BlockParty", BLOCK_PARTY);
        plain(m, "BlockEscape", BLOCK_ESCAPE);
        plain(m, "BlockRush", BLOCK_RUSH);
        put(m, "BlockAbnormalSlot", BLOCK_ABNORMAL_SLOTS, NO_VALUE, (raw, out) -> abnormalTypes(raw.get("slot"), out));
        plain(m, "DebuffBlock", BLOCK_DEBUFFS);
        plain(m, "BuffBlock", BLOCK_BUFFS);
        put(m, "DamageBlock", BLOCK_DAMAGE, NO_VALUE, (raw, out) -> {
            final String type = raw.get("type");
            if (type != null) {
                out.put("blockHp", Boolean.toString(type.equalsIgnoreCase("BLOCK_HP")));
                out.put("blockMp", Boolean.toString(type.equalsIgnoreCase("BLOCK_MP")));
            }
        });
        plain(m, "Disarm", DISARM);
        put(m, "DisarmShield", DISARM_SHIELD, NO_VALUE, chance("chance"));
        put(m, "Bluff", TURN_TARGET_AWAY, NO_VALUE, chance("chance"));
        put(m, "PullToTarget", PULL_TO_TARGET, NO_VALUE, (raw, out) -> {
            copyNumber(raw, "radius", out, "radius");
            copyNumber(raw, "speed", out, "speed");
        });
        plain(m, "BlinkSwap", SWAP_POSITIONS);
        put(m, "KnockBack", KNOCK_BACK, NO_VALUE, (raw, out) -> {
            copyNumber(raw, "distance", out, "distance");
            copyNumber(raw, "speed", out, "speed");
            copyBool(raw, "knockDown", out, "knockDown");
        });
        put(m, "PullBack", PULL_TO_CASTER, NO_VALUE, (raw, out) -> copyNumber(raw, "speed", out, "speed"));
        put(m, "Blink", BLINK, NO_VALUE, (raw, out) -> {
            copyNumber(raw, "range", out, "range");
            copyNumber(raw, "angle", out, "angle");
        });
        put(m, "TargetCancel", CANCEL_TARGET, NO_VALUE, chance("chance"));
        plain(m, "TargetMe", FORCE_TARGET_CASTER);
        put(m, "TargetMeProbability", FORCE_TARGET_CASTER_CHANCE, NO_VALUE, chance("chance"));
        plain(m, "GetAgro", FORCE_ATTACK_CASTER);
        plain(m, "Faceoff", FACE_OFF);
        plain(m, "Untargetable", UNTARGETABLE);
        plain(m, "DisableTargeting", BLOCK_TARGETING);
        plain(m, "PolearmSingleTarget", POLEARM_SINGLE_TARGET);
        plain(m, "Betray", BETRAY);
        put(m, "AddHate", ADD_HATE, power(), (raw, out) -> copyBool(raw, "affectSummoner", out, "includeSummoner"));
        put(m, "DeleteHate", REMOVE_ALL_HATE, NO_VALUE, chance("chance"));
        put(m, "DeleteHateOfMe", REMOVE_CASTER_HATE, NO_VALUE, chance("chance"));
        put(m, "RandomizeHate", RANDOMIZE_HATE, NO_VALUE, chance("chance"));
        put(m, "TransferHate", TRANSFER_HATE, NO_VALUE, chance("chance"));
        put(m, "DispelByCategory", DISPEL_BY_CATEGORY, NO_VALUE, EffectVocabulary::dispelByCategory);
        put(m, "StealAbnormal", STEAL_ABNORMALS, NO_VALUE, EffectVocabulary::dispelByCategory);
        put(m, "DispelBySlot", DISPEL_BY_SLOT, NO_VALUE, (raw, out) -> abnormalTypeMaxLevels(raw.get("dispel"), out));
        put(m, "DispelBySlotProbability", DISPEL_BY_SLOT_PROBABILITY, NO_VALUE, (raw, out) -> {
            abnormalTypes(raw.get("dispel"), out);
            copyNumber(raw, "rate", out, "chancePercent");
        });
        put(
                m,
                "DispelBySlotMyself",
                DISPEL_BY_SLOT_SELF,
                NO_VALUE,
                (raw, out) -> abnormalTypes(raw.get("dispel"), out));
        put(m, "DispelBySkillId", DISPEL_BY_SKILL, NO_VALUE, (raw, out) -> {
            copyList(raw, "skillId", out, "skillIds");
            copyNumber(raw, "rate", out, "chancePercent");
        });
        plain(m, "DispelAll", DISPEL_ALL);
        plain(m, "Hide", INVISIBILITY);
        plain(m, "Detection", REVEAL_HIDDEN);
        plain(m, "SilentMove", SILENT_MOVEMENT);
        plain(m, "FakeDeath", FAKE_DEATH);
        plain(m, "Relax", RELAX);
        plain(m, "ChameleonRest", STEALTH_REST);
        plain(m, "Flag", SET_PVP_FLAG);
        put(m, "PkCount", MODIFY_PK_COUNT, number("amount"), NO_PARAMS);
        put(m, "Summon", SUMMON_SERVITOR, NO_VALUE, (raw, out) -> {
            copyNumber(raw, "npcId", out, "npcId");
            copyNumber(raw, "lifeTime", out, "lifetimeSec");
            copyNumber(raw, "consumeItemId", out, "consumeItemId");
            copyNumber(raw, "consumeItemCount", out, "consumeItemCount");
            copyNumber(raw, "consumeItemInterval", out, "consumeIntervalSec");
            copyNumber(raw, "expMultiplier", out, "expRate");
        });
        plain(m, "SummonPet", SUMMON_PET);
        put(m, "SummonNpc", SUMMON_NPC, NO_VALUE, (raw, out) -> {
            copyNumber(raw, "npcId", out, "npcId");
            copyNumber(raw, "npcCount", out, "npcCount");
            copyMsAsSec(raw, "despawnDelay", out, "lifetimeSec");
            copyBool(raw, "randomOffset", out, "randomOffset");
            copyBool(raw, "summonOnTarget", out, "onTarget");
            copyBool(raw, "singleInstance", out, "singleInstance");
            copyBool(raw, "aggressive", out, "aggressive");
        });
        put(m, "SummonCubic", SUMMON_CUBIC, NO_VALUE, (raw, out) -> {
            copyNumber(raw, "cubicId", out, "cubicId");
            copyNumber(raw, "cubicLvl", out, "cubicLevel");
        });
        put(m, "SummonAgathion", SUMMON_AGATHION, NO_VALUE, (raw, out) -> copyNumber(raw, "npcId", out, "npcId"));
        plain(m, "UnsummonAgathion", UNSUMMON_AGATHION);
        plain(m, "ServitorShareSkills", SHARE_SKILLS_WITH_SUMMON);
        plain(m, "ServitorShare", SHARE_STATS_WITH_SUMMON);
        put(m, "SummonGuardian", SUMMON_GUARDIAN, NO_VALUE, (raw, out) -> {
            copyNumber(raw, "npcId", out, "npcId");
            copyNumber(raw, "npcCount", out, "npcCount");
            copyMsAsSec(raw, "despawnDelay", out, "lifetimeSec");
            copyBool(raw, "singleInstance", out, "singleInstance");
            copyBool(raw, "isClone", out, "clone");
        });
        put(m, "SummonShadow", SUMMON_SHADOW, NO_VALUE, (raw, out) -> {
            copyNumber(raw, "npcId", out, "npcId");
            copyMsAsSec(raw, "despawnDelay", out, "lifetimeSec");
        });
        put(m, "Unsummon", UNSUMMON_SERVITOR, NO_VALUE, chance("chance"));
        put(m, "UnsummonCubic", UNSUMMON_CUBIC, NO_VALUE, (raw, out) -> copyNumber(raw, "cubicId", out, "cubicId"));
        plain(m, "UnsummonGuardiansOnExit", UNSUMMON_GUARDIANS);
        put(m, "AssistOwnerCast", SUMMON_ASSIST_CAST, NO_VALUE, (raw, out) -> {
            pairedSkills(raw.get("skillId"), raw.get("skillLevel"), out);
            copyNumber(raw, "castSkillId", out, "ownerSkillId");
            copyNumber(raw, "summonId", out, "npcId");
        });
        put(
                m,
                "AssistOwnerAttack",
                SUMMON_ASSIST_ATTACK,
                NO_VALUE,
                (raw, out) -> copyNumber(raw, "summonId", out, "npcId"));
        put(m, "Ride", MOUNT, NO_VALUE, (raw, out) -> copyNumber(raw, "npcId", out, "npcId"));
        // The food value depends on the pet kind (normal, ride, wyvern), so the effect has no single magnitude.
        plain(m, "Feed", FEED_PET);
        put(
                m,
                "TeleportToSummon",
                TELEPORT_TO_SUMMON,
                NO_VALUE,
                (raw, out) -> copyNumber(raw, "distance", out, "distance"));
        plain(m, "TeleportToTeleportLocation", TELEPORT_TO_LIST_DESTINATION);
        put(m, "Teleport", TELEPORT_TO_LOCATION, NO_VALUE, (raw, out) -> {
            copyNumber(raw, "x", out, "x");
            copyNumber(raw, "y", out, "y");
            copyNumber(raw, "z", out, "z");
        });
        plain(m, "TeleportToTarget", TELEPORT_TO_TARGET);
        put(m, "Escape", ESCAPE, NO_VALUE, (raw, out) -> {
            final EscapeDestination destination = escapeDestination(raw.get("escapeType"));
            if (destination != null) {
                out.put("escapeDestination", destination.name());
            }
        });
        put(m, "CallPc", SUMMON_PLAYER, NO_VALUE, (raw, out) -> {
            copyNumber(raw, "itemId", out, "itemId");
            copyNumber(raw, "itemCount", out, "itemCount");
        });
        plain(m, "CallParty", SUMMON_PARTY);
        put(m, "CallSkill", CAST_SKILL, NO_VALUE, (raw, out) -> {
            skill(raw, "skillId", "skillLevel", out);
            copyNumber(raw, "chance", out, "chancePercent");
        });
        put(m, "CallRandomSkill", CAST_RANDOM_SKILL, NO_VALUE, (raw, out) -> skills(raw.get("skills"), out));
        put(m, "ReplaceSkillBySkill", REPLACE_SKILL, NO_VALUE, (raw, out) -> {
            copyNumber(raw, "replacementSkillId", out, "replacementSkillId");
            copyNumber(raw, "replacementSkillLevel", out, "replacementSkillLevel");
        });
        put(m, "SetSkill", LEARN_SKILL, NO_VALUE, (raw, out) -> skill(raw, "skillId", "skillLevel", out));
        put(m, "ComboSkill", CAST_COMBO_SKILL, NO_VALUE, (raw, out) -> {
            skill(raw, "skillId", "skillLevel", out);
            final List<String> required = new ArrayList<>();
            for (String key : new String[] {"targetCheckSkillId", "targetCheckSkillId2"}) {
                final Double id = parseNumber(raw.get(key));
                if (id != null && id > 0) {
                    required.add(ParamFormat.number(id));
                }
            }
            if (!required.isEmpty()) {
                out.put("requiredEffectSkillIds", String.join(",", required));
                out.put("comboSize", Integer.toString(required.size() + 1));
            }
        });
        put(m, "TriggerSkillByDamageDealt", TRIGGER_SKILL_ON_ATTACK, NO_VALUE, (raw, out) -> {
            trigger(raw, out);
            copyNumber(raw, "minDamage", out, "minDamage");
            copyBool(raw, "isCritical", out, "criticalOnly");
            copyBool(raw, "allowNormalAttack", out, "normalAttack");
            copyBool(raw, "allowSkillAttack", out, "skillAttack");
            copyBool(raw, "renewDuration", out, "renewDuration");
            attackerKinds(raw.get("attackerType"), out);
        });
        put(m, "TriggerSkillByDamageReceived", TRIGGER_SKILL_ON_ATTACKED, NO_VALUE, (raw, out) -> {
            trigger(raw, out);
            copyNumber(raw, "minDamage", out, "minDamage");
            copyNumber(raw, "hpPercent", out, "hpPercent");
            attackerKinds(raw.get("attackerType"), out);
        });
        put(m, "TriggerSkillByMagicType", TRIGGER_SKILL_ON_SKILL_USE, NO_VALUE, (raw, out) -> {
            trigger(raw, out);
            magicTypes(raw.get("magicTypes"), out);
            copyBool(raw, "allowGoodSkills", out, "goodSkills");
            copyBool(raw, "allowBadSkills", out, "badSkills");
        });
        put(m, "TriggerSkillBySkill", TRIGGER_SKILL_ON_SKILL_USE, NO_VALUE, (raw, out) -> {
            trigger(raw, out);
            copyList(raw, "castSkillId", out, "sourceSkillIds");
        });
        put(m, "TriggerSkillByKill", TRIGGER_SKILL_ON_KILL, NO_VALUE, (raw, out) -> {
            trigger(raw, out);
            final ActorKind victim = actorKind(raw.get("victimType"));
            if (victim != null) {
                out.put("victimKinds", victim.name());
            }
        });
        put(m, "TriggerSkillByAvoid", TRIGGER_SKILL_ON_EVADE, NO_VALUE, EffectVocabulary::trigger);
        put(m, "TriggerSkillBySkillDamage", TRIGGER_SKILL_ON_SKILL_RECEIVED, NO_VALUE, (raw, out) -> {
            trigger(raw, out);
            copyNumber(raw, "minDamage", out, "minDamage");
            copyList(raw, "attackSkillId", out, "sourceSkillIds");
            attackerKinds(raw.get("attackerType"), out);
        });
        put(m, "CallSkillOnEnemyDeath", TRIGGER_SKILL_ON_ENEMY_DEATH, NO_VALUE, (raw, out) -> {
            skill(raw, "skillId", "skillLevel", out);
            copyNumber(raw, "chance", out, "chancePercent");
            copyList(raw, "attackSkillId", out, "sourceSkillIds");
        });
        put(m, "TriggerSkill", CAST_SKILL, NO_VALUE, (raw, out) -> skill(raw, "skillId", "skillLevel", out));
        put(m, "CallSkillByEnemyRace", CAST_SKILL_BY_TARGET_RACE, NO_VALUE, EffectVocabulary::skillsByRace);
        put(m, "Synergy", PARTY_BUFF_SYNERGY, NO_VALUE, (raw, out) -> {
            final Map<String, String> required = new HashMap<>();
            abnormalTypes(raw.get("requiredSlots"), required);
            if (required.containsKey("abnormalTypes")) {
                out.put("requiredAbnormalTypes", required.get("abnormalTypes"));
            }
            final Map<String, String> optional = new HashMap<>();
            abnormalTypes(raw.get("optionalSlots"), optional);
            if (optional.containsKey("abnormalTypes")) {
                out.put("optionalAbnormalTypes", optional.get("abnormalTypes"));
            }
            copyNumber(raw, "minSlot", out, "minCount");
        });
        put(m, "TriggerSkillByHpPercent", TRIGGER_SKILL_ON_HP_PERCENT, NO_VALUE, (raw, out) -> {
            skill(raw, "skillId", "skillLevel", out);
            copyNumber(raw, "percentFrom", out, "min");
            copyNumber(raw, "percentTo", out, "max");
        });
        put(m, "TriggerSkillByStat", TRIGGER_SKILL_ON_STAT_RANGE, NO_VALUE, (raw, out) -> {
            skill(raw, "skillId", "skillLevel", out);
            copyNumber(raw, "min", out, "min");
            copyNumber(raw, "max", out, "max");
            final String stat = raw.get("stat");
            if (stat != null) {
                final StatVocabulary.Canonical canonical =
                        StatVocabulary.canonical(stat, null, null).get(0);
                final Stat mapped = canonical.stat();
                if (mapped != null) {
                    out.put("stat", mapped.name());
                }
            }
        });
        put(m, "TriggerSkillByCombatPower", TRIGGER_SKILL_ON_COMBAT_POWER, NO_VALUE, (raw, out) -> {
            skill(raw, "skillId", "skillLevel", out);
            copyNumber(raw, "min", out, "min");
            copyNumber(raw, "max", out, "max");
        });
        put(m, "Transformation", TRANSFORM, NO_VALUE, (raw, out) -> {
            final List<String> ids = ParamFormat.split(raw.get("transformationId"));
            if (ids.size() == 1) {
                copyNumber(Map.of("id", ids.get(0)), "id", out, "transformationId");
            }
        });
        put(
                m,
                "FocusMomentum",
                GAIN_CHARGES,
                number("amount"),
                (raw, out) -> copyNumber(raw, "maxCharges", out, "maxCharges"));
        plain(m, "FocusMaxMomentum", FILL_CHARGES);
        put(m, "FocusSouls", GAIN_SOULS, number("charge"), (raw, out) -> soulType(raw.get("type"), out));
        put(m, "SoulEating", GAIN_SOULS_FROM_DEATHS, NO_VALUE, (raw, out) -> {
            copyNumber(raw, "expNeeded", out, "expNeeded");
            soulType(raw.get("type"), out);
        });
        resource(m, "ModifyDeathPoints", MODIFY_CHARACTER_RESOURCE, CharacterResource.DEATH_POINTS);
        resource(m, "ModifyLightPoints", MODIFY_CHARACTER_RESOURCE, CharacterResource.LIGHT_POINTS);
        resource(m, "ModifyCraftPoints", MODIFY_CHARACTER_RESOURCE, CharacterResource.CRAFT_POINTS);
        resource(m, "ModifyWolfPoints", MODIFY_CHARACTER_RESOURCE, CharacterResource.WOLF_POINTS);
        resource(m, "ModifyAssassinationPoints", MODIFY_CHARACTER_RESOURCE, CharacterResource.ASSASSINATION_POINTS);
        resource(m, "ModifyBeastPoints", MODIFY_CHARACTER_RESOURCE, CharacterResource.BEAST_POINTS);
        resource(m, "ModifyMagicLampPoints", MODIFY_CHARACTER_RESOURCE, CharacterResource.MAGIC_LAMP_POINTS);
        resource(m, "ModifyWolfPointsMax", MODIFY_CHARACTER_RESOURCE_MAX, CharacterResource.WOLF_POINTS);
        resource(m, "ModifyBeastPointsMax", MODIFY_CHARACTER_RESOURCE_MAX, CharacterResource.BEAST_POINTS);
        resource(
                m,
                "ModifyAssassinationPointsMax",
                MODIFY_CHARACTER_RESOURCE_MAX,
                CharacterResource.ASSASSINATION_POINTS);
        plain(m, "ConsumeBody", CONSUME_CORPSE);
        plain(m, "Spoil", SPOIL);
        plain(m, "Sweeper", SWEEP);
        plain(m, "Plunder", PLUNDER);
        plain(m, "OpenChest", OPEN_CHEST);
        put(m, "OpenDoor", OPEN_DOOR, NO_VALUE, chance("chance"));
        plain(m, "Restoration", GIVE_ITEMS);
        plain(m, "RestorationRandom", GIVE_RANDOM_ITEMS);
        plain(m, "ConvertItem", CONVERT_ITEM);
        put(m, "GiveXp", GIVE_EXP, number("xp"), NO_PARAMS);
        put(m, "GiveSp", GIVE_SP, number("sp"), NO_PARAMS);
        put(m, "GivePetXp", GIVE_PET_EXP, number("xp"), NO_PARAMS);
        put(m, "GiveClanReputation", GIVE_CLAN_REPUTATION, number("reputation"), NO_PARAMS);
        m.put(
                "GiveExpAndSp",
                List.of(
                        new Spec(raw -> GIVE_EXP, NO_PARAMS, number("xp")),
                        new Spec(raw -> GIVE_SP, NO_PARAMS, number("sp"))));
        put(m, "AddPcCafePoints", GIVE_PC_CAFE_POINTS, number("amount"), NO_PARAMS);
        put(m, "VitalityPointUp", GIVE_VITALITY_POINTS, number("value"), NO_PARAMS);
        put(m, "VipUp", GIVE_VIP_POINTS, number("amount"), NO_PARAMS);
        plain(m, "SayhaGraceSupport", GRANT_SAYHA_GRACE);
        put(
                m,
                "AddHuntingTime",
                ADD_HUNTING_ZONE_TIME,
                raw -> {
                    final Double ms = parseNumber(raw.get("time"));
                    return ms == null ? null : ms / 1000d;
                },
                (raw, out) -> copyNumber(raw, "zoneId", out, "zoneId"));
        put(m, "AddTeleportBookmarkSlot", EXPAND_TELEPORT_BOOKMARKS, number("amount"), NO_PARAMS);
        put(
                m,
                "ResetInstanceEntry",
                RESET_INSTANCE_ENTRY,
                NO_VALUE,
                (raw, out) -> copyList(raw, "instanceId", out, "instanceIds"));
        plain(m, "OpenCommonRecipeBook", OPEN_COMMON_RECIPE_BOOK);
        plain(m, "OpenDwarfRecipeBook", OPEN_DWARVEN_RECIPE_BOOK);
        put(m, "ChangeFace", CHANGE_FACE, number("value"), NO_PARAMS);
        put(m, "ChangeHairColor", CHANGE_HAIR_COLOR, number("value"), NO_PARAMS);
        put(m, "ChangeHairStyle", CHANGE_HAIR_STYLE, number("value"), NO_PARAMS);
        plain(m, "HairAccessorySet", TOGGLE_HAIR_ACCESSORY);
        plain(m, "Grow", GROW_SIZE);
        plain(m, "TakeCastle", TAKE_CASTLE);
        plain(m, "TakeCastleStart", TAKE_CASTLE_START);
        plain(m, "TakeFort", TAKE_FORTRESS);
        plain(m, "TakeFortStart", TAKE_FORTRESS_START);
        put(
                m,
                "HeadquarterCreate",
                CREATE_SIEGE_HEADQUARTERS,
                NO_VALUE,
                (raw, out) -> copyBool(raw, "isAdvanced", out, "advanced"));
        return Map.copyOf(m);
    }

    private static void put(
            Map<String, List<Spec>> m,
            String handler,
            SkillEffectType type,
            Function<Map<String, String>, @Nullable Double> value,
            BiConsumer<Map<String, String>, Map<String, String>> params) {
        m.put(handler, List.of(new Spec(raw -> type, params, value)));
    }

    private static void plain(Map<String, List<Spec>> m, String handler, SkillEffectType type) {
        put(m, handler, type, NO_VALUE, NO_PARAMS);
    }

    private static void byMode(
            Map<String, List<Spec>> m, String handler, SkillEffectType flat, SkillEffectType percent) {
        m.put(
                handler,
                List.of(new Spec(raw -> "PER".equals(raw.get("mode")) ? percent : flat, NO_PARAMS, number("amount"))));
    }

    private static void resource(
            Map<String, List<Spec>> m, String handler, SkillEffectType type, CharacterResource resource) {
        put(m, handler, type, number("amount"), (raw, out) -> out.put("characterResource", resource.name()));
    }

    private static Function<Map<String, String>, @Nullable Double> power() {
        return raw -> {
            final Double power = parseNumber(raw.get("power"));
            return power != null ? power : parseNumber(raw.get("amount"));
        };
    }

    private static Function<Map<String, String>, @Nullable Double> number(String key) {
        return raw -> parseNumber(raw.get(key));
    }

    private static BiConsumer<Map<String, String>, Map<String, String>> chance(String key) {
        return (raw, out) -> copyNumber(raw, key, out, "chancePercent");
    }

    private static void operation(Map<String, String> raw, Map<String, String> out) {
        final String mode = raw.get("mode");
        if ("DIFF".equals(mode)) {
            out.put("operation", StatOperation.ADD.name());
        } else if ("PER".equals(mode)) {
            out.put("operation", StatOperation.PERCENT.name());
        }
    }

    private static void trigger(Map<String, String> raw, Map<String, String> out) {
        skill(raw, "skillId", "skillLevel", out);
        copyNumber(raw, "chance", out, "chancePercent");
        copyNumber(raw, "minAttackerLevel", out, "minAttackerLevel");
        copyNumber(raw, "maxAttackerLevel", out, "maxAttackerLevel");
        final String targetType = raw.get("targetType");
        if (targetType != null) {
            try {
                final SkillTargetType mapped = TargetVocabulary.targetType(TargetType.valueOf(targetType.trim()));
                if (mapped != null) {
                    out.put("targetType", mapped.name());
                }
            } catch (IllegalArgumentException e) {
                // an unknown engine token stays in paramsRaw only
            }
        }
    }

    private static void skill(Map<String, String> raw, String idKey, String levelKey, Map<String, String> out) {
        final Double id = parseNumber(raw.get(idKey));
        if (id == null || id <= 0) {
            return;
        }
        final Double level = parseNumber(raw.get(levelKey));
        out.put("skillId", ParamFormat.number(id));
        out.put("skillLevel", ParamFormat.number(level != null ? level : 0));
    }

    /** Parallel engine id and level lists to {@code id:level,...}; nothing when they do not pair up. */
    private static void pairedSkills(@Nullable String ids, @Nullable String levels, Map<String, String> out) {
        final List<String> idList = ParamFormat.split(ids);
        final List<String> levelList = ParamFormat.split(levels);
        if (idList.isEmpty() || idList.size() != levelList.size()) {
            return;
        }
        final List<String> refs = new ArrayList<>(idList.size());
        for (int i = 0; i < idList.size(); i++) {
            final Integer id = ParamFormat.parseInt(idList.get(i));
            final Integer level = ParamFormat.parseInt(levelList.get(i));
            if (id == null || level == null) {
                return;
            }
            refs.add(id + ":" + level);
        }
        out.put("skills", String.join(",", refs));
    }

    private static void skillsByRace(Map<String, String> raw, Map<String, String> out) {
        final Map<String, CharacterRace> keys = Map.of(
                "humanSkillId", CharacterRace.HUMAN,
                "elfSkillId", CharacterRace.ELF,
                "dElfSkillId", CharacterRace.DARK_ELF,
                "orcSkillId", CharacterRace.ORC,
                "dwarfSkillId", CharacterRace.DWARF,
                "kamaelSkillId", CharacterRace.KAMAEL,
                "sylphSkillId", CharacterRace.SYLPH,
                "hElfSkillId", CharacterRace.HIGH_ELF);
        final TreeMap<CharacterRace, Integer> byRace = new TreeMap<>();
        keys.forEach((key, race) -> {
            final Integer id = ParamFormat.parseInt(raw.get(key));
            if (id != null && id > 0) {
                byRace.put(race, id);
            }
        });
        if (byRace.isEmpty()) {
            return;
        }
        final List<String> pairs = new ArrayList<>(byRace.size());
        byRace.forEach((race, id) -> pairs.add(race.name() + ":" + id));
        out.put("skillsByRace", String.join(",", pairs));
        copyNumber(raw, "skillLevel", out, "skillLevel");
    }

    /** Engine {@code id,level;id,level} to {@code id:level,id:level}. */
    private static void skills(@Nullable String engine, Map<String, String> out) {
        final List<String> refs = new ArrayList<>();
        if (engine == null) {
            return;
        }
        for (String pair : engine.split(";")) {
            if (pair.isBlank()) {
                continue;
            }
            final String[] parts = pair.split(",");
            if (parts.length != 2 || parseNumber(parts[0]) == null || parseNumber(parts[1]) == null) {
                return;
            }
            refs.add(parts[0].trim() + ":" + parts[1].trim());
        }
        if (!refs.isEmpty()) {
            out.put("skills", String.join(",", refs));
        }
    }

    private static void dispelByCategory(Map<String, String> raw, Map<String, String> out) {
        final String slot = raw.get("slot");
        if ("BUFF".equals(slot)) {
            out.put("skillEffectCategory", SkillEffectCategory.BUFF.name());
        } else if ("DEBUFF".equals(slot)) {
            out.put("skillEffectCategory", SkillEffectCategory.DEBUFF.name());
        }
        copyNumber(raw, "rate", out, "chancePercent");
        copyNumber(raw, "max", out, "maxCount");
    }

    private static void abnormalTypeMaxLevels(@Nullable String engine, Map<String, String> out) {
        if (engine == null) {
            return;
        }
        final List<String> entries = new ArrayList<>();
        for (String stack : engine.split(";")) {
            final String[] parts = stack.split(",");
            if (parts.length < 2 || parts[0].isBlank() || parseNumber(parts[1]) == null) {
                continue;
            }
            entries.add(parts[0].trim().toUpperCase(Locale.ROOT) + ":" + parts[1].trim());
        }
        if (!entries.isEmpty()) {
            out.put("abnormalTypeMaxLevels", String.join(",", entries));
        }
    }

    private static void abnormalTypes(@Nullable String engine, Map<String, String> out) {
        if (engine == null) {
            return;
        }
        final List<String> types = new ArrayList<>();
        for (String stack : engine.split(";")) {
            final String type = stack.split(",")[0].trim();
            if (!type.isEmpty()) {
                types.add(type.toUpperCase(Locale.ROOT));
            }
        }
        if (!types.isEmpty()) {
            out.put("abnormalTypes", String.join(",", types));
        }
    }

    private static void magicTypes(@Nullable String engine, Map<String, String> out) {
        final TreeSet<String> types = new TreeSet<>();
        for (String token : ParamFormat.split(engine)) {
            final Integer magicType = ParamFormat.parseInt(token);
            final SkillMagicType type = magicType == null ? null : SkillKindVocabulary.magicType(magicType);
            if (type == null) {
                return;
            }
            types.add(type.name());
        }
        if (!types.isEmpty()) {
            out.put("magicTypes", String.join(",", types));
        }
    }

    private static void npcRaces(@Nullable String engine, Map<String, String> out) {
        final TreeSet<String> races = new TreeSet<>();
        for (String token : ParamFormat.split(engine)) {
            final Race race = Vocabularies.fromToken(Race.class, token.trim());
            final var mapped = race == null ? null : CreatureVocabulary.npcRace(race);
            if (mapped == null) {
                return;
            }
            races.add(mapped.name());
        }
        if (!races.isEmpty()) {
            out.put("bonusNpcRaces", String.join(",", races));
        }
    }

    private static void attackerKinds(@Nullable String engine, Map<String, String> out) {
        final ActorKind kind = actorKind(engine);
        if (kind != null) {
            out.put("attackerKinds", kind.name());
        }
    }

    private static @Nullable ActorKind actorKind(@Nullable String engine) {
        final InstanceType type = engine == null ? null : Vocabularies.fromToken(InstanceType.class, engine.trim());
        return type == null ? null : CreatureVocabulary.actorKind(type);
    }

    private static void soulType(@Nullable String engine, Map<String, String> out) {
        if ("LIGHT".equals(engine) || "SHADOW".equals(engine)) {
            out.put("soulType", engine);
        }
    }

    private static @Nullable EscapeDestination escapeDestination(@Nullable String engine) {
        if (engine == null) {
            return null;
        }
        return switch (engine.trim()) {
            case "TOWN" -> EscapeDestination.TOWN;
            case "CASTLE" -> EscapeDestination.CASTLE;
            case "FORTRESS" -> EscapeDestination.FORTRESS;
            case "CLANHALL" -> EscapeDestination.CLAN_HALL;
            case "SIEGEFLAG" -> EscapeDestination.SIEGE_HEADQUARTERS;
            default -> null;
        };
    }
}
