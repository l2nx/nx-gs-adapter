package app.l2nx.gs.mobius.essence.vocab;

import app.l2nx.gs.adapter.api.Vocabularies;
import app.l2nx.gs.adapter.api.domain.item.WeaponType;
import app.l2nx.gs.adapter.api.domain.skill.kind.SkillTrait;
import app.l2nx.gs.adapter.api.domain.stat.Stat;
import app.l2nx.gs.adapter.api.domain.stat.StatOperation;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.l2jmobius.gameserver.mechanics.stats.TraitType;

/**
 * Mobius stat names to {@link Stat}. Only the vulnerability stats ({@code BLOW_RATE_DEFENCE}, {@code RESIST_ABNORMAL_DEBUFF},
 * {@code RESIST_DISPEL_BUFF}, {@code DAMAGE_ZONE_VULN}) are inverted; UI buckets and unmapped counters stay raw.
 */
public final class StatVocabulary {

    public record Canonical(
            @Nullable Stat stat,
            @Nullable StatOperation operation,
            @Nullable Double value) {}

    private static final Map<String, List<Stat>> AS_IS = buildAsIs();
    private static final Map<String, Stat> INVERTED = buildInverted();

    private StatVocabulary() {}

    /** One record per canonical stat the engine stat writes; an unmapped stat gives one record with no stat. */
    public static List<Canonical> canonical(String statRaw, @Nullable StatOperation operation, @Nullable Double value) {
        final List<Stat> asIs = AS_IS.get(statRaw);
        if (asIs != null) {
            return asIs.stream()
                    .map(stat -> new Canonical(stat, operation, value))
                    .toList();
        }
        final Stat inverted = INVERTED.get(statRaw);
        if (inverted == null || operation == null) {
            return List.of(new Canonical(null, operation, value));
        }
        return List.of(
                switch (operation) {
                    case ADD -> new Canonical(inverted, StatOperation.SUBTRACT, value);
                    case SUBTRACT -> new Canonical(inverted, StatOperation.ADD, value);
                    case PERCENT -> new Canonical(inverted, StatOperation.PERCENT, value != null ? -value : null);
                    default -> new Canonical(null, operation, value);
                });
    }

    /**
     * The trait axis an attack or defence trait handler writes: {@code <TRAIT>_POWER} / {@code <TRAIT>_RES}; a race
     * weakness trait is a damage bonus against that race ({@code <RACE>_POWER}) and has no defence-side stat.
     */
    public static @Nullable Stat trait(String trait, boolean attack) {
        final String base;
        if (trait.equals("DEMONIC_WEAKNESS")) {
            base = "DEMON";
        } else if (trait.endsWith("_WEAKNESS")) {
            base = trait.substring(0, trait.length() - "_WEAKNESS".length());
        } else {
            base = canonicalTraitName(trait);
        }
        if (trait.endsWith("_WEAKNESS") && !attack) {
            return null;
        }
        return Vocabularies.fromToken(Stat.class, base + (attack ? "_POWER" : "_RES"));
    }

    private static String canonicalTraitName(String trait) {
        final WeaponType weapon = ItemTypeVocabulary.weaponType(trait);
        if (weapon != null) {
            return weapon.name();
        }
        final TraitType engine = Vocabularies.fromToken(TraitType.class, trait);
        final SkillTrait skillTrait = engine == null ? null : SkillKindVocabulary.trait(engine);
        return skillTrait != null ? skillTrait.name() : trait;
    }

    private static Map<String, List<Stat>> buildAsIs() {
        final Map<String, List<Stat>> m = new HashMap<>();
        put(m, "MAX_HP", Stat.MAX_HP);
        put(m, "MAX_MP", Stat.MAX_MP);
        put(m, "MAX_CP", Stat.MAX_CP);
        put(m, "MAX_RECOVERABLE_HP", Stat.MAX_RECOVERABLE_HP);
        put(m, "MAX_RECOVERABLE_MP", Stat.MAX_RECOVERABLE_MP);
        put(m, "MAX_RECOVERABLE_CP", Stat.MAX_RECOVERABLE_CP);
        put(m, "REGENERATE_HP_RATE", Stat.HP_REGEN);
        put(m, "REGENERATE_CP_RATE", Stat.CP_REGEN);
        put(m, "REGENERATE_MP_RATE", Stat.MP_REGEN);
        put(m, "ADDITIONAL_POTION_HP", Stat.HP_POTION_RECOVERY_ADD);
        put(m, "ADDITIONAL_POTION_MP", Stat.MP_POTION_RECOVERY_ADD);
        put(m, "ADDITIONAL_POTION_CP", Stat.CP_POTION_RECOVERY_ADD);
        put(m, "ADDITIONAL_POTION_HP_PER", Stat.HP_POTION_RECOVERY);
        put(m, "ADDITIONAL_POTION_MP_PER", Stat.MP_POTION_RECOVERY);
        put(m, "ADDITIONAL_POTION_CP_PER", Stat.CP_POTION_RECOVERY);
        put(m, "MANA_CHARGE", Stat.MP_HEAL_RECEIVED);
        put(m, "HEAL_EFFECT", Stat.HP_HEAL_RECEIVED);
        put(m, "HEAL_EFFECT_ADD", Stat.HP_HEAL_RECEIVED_ADD);
        put(m, "FEED_MODIFY", Stat.PET_FEED_BONUS);
        put(m, "PHYSICAL_DEFENCE", Stat.P_DEF);
        put(m, "MAGICAL_DEFENCE", Stat.M_DEF);
        put(m, "PHYSICAL_ATTACK", Stat.P_ATK);
        put(m, "MAGIC_ATTACK", Stat.M_ATK);
        put(m, "WEAPON_BONUS_PHYSICAL_ATTACK", Stat.WEAPON_P_ATK_BONUS);
        put(m, "WEAPON_BONUS_PHYSICAL_ATTACK_MULTIPIER", Stat.WEAPON_P_ATK_BONUS_RATE);
        put(m, "WEAPON_BONUS_MAGIC_ATTACK", Stat.WEAPON_M_ATK_BONUS);
        put(m, "WEAPON_BONUS_MAGIC_ATTACK_MULTIPIER", Stat.WEAPON_M_ATK_BONUS_RATE);
        put(m, "MAGIC_ATTACK_BY_PHYSICAL_ATTACK", Stat.M_ATK_BY_P_ATK);
        put(m, "PHYSICAL_ATTACK_SPEED", Stat.P_ATK_SPD);
        put(m, "MAGIC_ATTACK_SPEED", Stat.CAST_SPD);
        put(m, "ATK_REUSE", Stat.ATK_REUSE);
        put(m, "SHIELD_DEFENCE", Stat.SHIELD_DEF);
        put(m, "SHIELD_DEFENCE_IGNORE_REMOVAL", Stat.SHIELD_DEF_IGNORE);
        put(m, "SHIELD_DEFENCE_IGNORE_REMOVAL_ADD", Stat.SHIELD_DEF_IGNORE_ADD);
        put(m, "CRITICAL_DAMAGE", Stat.CRIT_DAMAGE);
        put(m, "CRITICAL_DAMAGE_ADD", Stat.CRIT_DAMAGE_ADD);
        put(m, "REAR_DAMAGE_RATE", Stat.REAR_DAMAGE);
        put(m, "IGNORE_REDUCE_DAMAGE", Stat.IGNORE_DAMAGE_REDUCTION);
        put(m, "STATIC_PHYSICAL_ATTACK_SPEED", Stat.STATIC_ATK_SPD);
        put(m, "STATIC_MAGICAL_ATTACK_SPEED", Stat.STATIC_CAST_SPD);
        put(m, "ELEMENTAL_SPIRIT_FIRE_ATTACK", Stat.ELEMENTAL_SPIRIT_FIRE_POWER);
        put(m, "ELEMENTAL_SPIRIT_WATER_ATTACK", Stat.ELEMENTAL_SPIRIT_WATER_POWER);
        put(m, "ELEMENTAL_SPIRIT_WIND_ATTACK", Stat.ELEMENTAL_SPIRIT_WIND_POWER);
        put(m, "ELEMENTAL_SPIRIT_EARTH_ATTACK", Stat.ELEMENTAL_SPIRIT_EARTH_POWER);
        put(m, "ELEMENTAL_SPIRIT_FIRE_DEFENSE", Stat.ELEMENTAL_SPIRIT_FIRE_RES);
        put(m, "ELEMENTAL_SPIRIT_WATER_DEFENSE", Stat.ELEMENTAL_SPIRIT_WATER_RES);
        put(m, "ELEMENTAL_SPIRIT_WIND_DEFENSE", Stat.ELEMENTAL_SPIRIT_WIND_RES);
        put(m, "ELEMENTAL_SPIRIT_EARTH_DEFENSE", Stat.ELEMENTAL_SPIRIT_EARTH_RES);
        put(m, "ELEMENTAL_SPIRIT_CRITICAL_RATE", Stat.ELEMENTAL_SPIRIT_CRIT_RATE);
        put(m, "ELEMENTAL_SPIRIT_CRITICAL_DAMAGE", Stat.ELEMENTAL_SPIRIT_CRIT_DAMAGE);
        put(m, "ELEMENTAL_SPIRIT_BONUS_EXP", Stat.ELEMENTAL_SPIRIT_EXP_BONUS);
        put(m, "PVP_PHYSICAL_ATTACK_DAMAGE", Stat.PVP_P_DAMAGE);
        put(m, "PVP_MAGICAL_SKILL_DAMAGE", Stat.PVP_M_DAMAGE);
        put(m, "PVP_PHYSICAL_SKILL_DAMAGE", Stat.PVP_P_SKILL_DAMAGE);
        put(m, "PVP_PHYSICAL_ATTACK_DEFENCE", Stat.PVP_P_DEF);
        put(m, "PVP_MAGICAL_SKILL_DEFENCE", Stat.PVP_M_DEF);
        put(m, "PVP_PHYSICAL_SKILL_DEFENCE", Stat.PVP_P_SKILL_DEF);
        put(m, "PVE_PHYSICAL_ATTACK_DAMAGE", Stat.PVE_P_DAMAGE);
        put(m, "PVE_PHYSICAL_SKILL_DAMAGE", Stat.PVE_P_SKILL_DAMAGE);
        put(m, "PVE_MAGICAL_SKILL_DAMAGE", Stat.PVE_M_DAMAGE);
        put(m, "PVE_PHYSICAL_ATTACK_DEFENCE", Stat.PVE_P_DEF);
        put(m, "PVE_PHYSICAL_SKILL_DEFENCE", Stat.PVE_P_SKILL_DEF);
        put(m, "PVE_MAGICAL_SKILL_DEFENCE", Stat.PVE_M_DEF);
        put(m, "PVE_RAID_PHYSICAL_ATTACK_DAMAGE", Stat.PVE_RAID_P_DAMAGE);
        put(m, "PVE_RAID_PHYSICAL_SKILL_DAMAGE", Stat.PVE_RAID_P_SKILL_DAMAGE);
        put(m, "PVE_RAID_MAGICAL_SKILL_DAMAGE", Stat.PVE_RAID_M_DAMAGE);
        put(m, "PVE_RAID_PHYSICAL_ATTACK_DEFENCE", Stat.PVE_RAID_P_DEF);
        put(m, "PVE_RAID_PHYSICAL_SKILL_DEFENCE", Stat.PVE_RAID_P_SKILL_DEF);
        put(m, "PVE_RAID_MAGICAL_SKILL_DEFENCE", Stat.PVE_RAID_M_DEF);
        put(m, "PVP_DAMAGE_TAKEN", Stat.PVP_DAMAGE_TAKEN);
        put(m, "PVE_DAMAGE_TAKEN", Stat.PVE_DAMAGE_TAKEN);
        put(m, "PVE_DAMAGE_TAKEN_MONSTER", Stat.PVE_MONSTER_DAMAGE_TAKEN);
        put(m, "PVE_DAMAGE_TAKEN_RAID", Stat.PVE_RAID_DAMAGE_TAKEN);
        put(m, "MAGIC_CRITICAL_DAMAGE", Stat.M_CRIT_DAMAGE);
        put(m, "MAGIC_CRITICAL_DAMAGE_ADD", Stat.M_CRIT_DAMAGE_ADD);
        put(m, "SKILL_POWER_ADD", Stat.SKILL_POWER_ADD);
        put(m, "PHYSICAL_SKILL_POWER", Stat.P_SKILL_POWER);
        put(m, "MAGICAL_SKILL_POWER", Stat.M_SKILL_POWER);
        put(m, "CHARGING_SKILL_POWER", Stat.CHARGE_SKILL_POWER);
        put(m, "PHYSICAL_SKILL_CRITICAL_DAMAGE", Stat.P_SKILL_CRIT_DAMAGE);
        put(m, "PHYSICAL_SKILL_CRITICAL_DAMAGE_ADD", Stat.P_SKILL_CRIT_DAMAGE_ADD);
        put(m, "SHIELD_DEFENCE_RATE", Stat.SHIELD_RATE);
        put(m, "CRITICAL_RATE", Stat.CRIT_RATE);
        put(m, "CRITICAL_RATE_SKILL", Stat.P_SKILL_CRIT_RATE);
        put(m, "ADD_MAX_MAGIC_CRITICAL_RATE", Stat.M_CRIT_RATE_CAP_ADD);
        put(m, "ADD_MAX_PHYSICAL_CRITICAL_RATE", Stat.CRIT_RATE_CAP_ADD);
        put(m, "MAGIC_CRITICAL_RATE", Stat.M_CRIT_RATE);
        put(m, "MAGIC_CRITICAL_RATE_BY_CRITICAL_RATE", Stat.M_CRIT_RATE_BY_CRIT_RATE);
        put(m, "DEFENCE_CRITICAL_RATE", Stat.CRIT_RATE_RES);
        put(m, "DEFENCE_CRITICAL_RATE_ADD", Stat.CRIT_RATE_ADD_RES);
        put(m, "DEFENCE_MAGIC_CRITICAL_RATE", Stat.M_CRIT_RATE_RES);
        put(m, "DEFENCE_MAGIC_CRITICAL_RATE_ADD", Stat.M_CRIT_RATE_ADD_RES);
        put(m, "DEFENCE_CRITICAL_DAMAGE", Stat.CRIT_DAMAGE_RES);
        put(m, "DEFENCE_CRITICAL_DAMAGE_ADD", Stat.CRIT_DAMAGE_ADD_RES);
        put(m, "DEFENCE_MAGIC_CRITICAL_DAMAGE", Stat.M_CRIT_DAMAGE_RES);
        put(m, "DEFENCE_MAGIC_CRITICAL_DAMAGE_ADD", Stat.M_CRIT_DAMAGE_ADD_RES);
        put(m, "DEFENCE_PHYSICAL_SKILL_CRITICAL_DAMAGE", Stat.P_SKILL_CRIT_DAMAGE_RES);
        put(m, "DEFENCE_PHYSICAL_SKILL_CRITICAL_DAMAGE_ADD", Stat.P_SKILL_CRIT_DAMAGE_ADD_RES);
        put(m, "DEFENCE_PHYSICAL_SKILL_CRITICAL_RATE", Stat.P_SKILL_CRIT_RATE_RES);
        put(m, "DEFENCE_PHYSICAL_SKILL_CRITICAL_RATE_ADD", Stat.P_SKILL_CRIT_RATE_ADD_RES);
        put(m, "DEFENCE_IGNORE_REMOVAL", Stat.P_DEF_IGNORE);
        put(m, "DEFENCE_IGNORE_REMOVAL_ADD", Stat.P_DEF_IGNORE_ADD);
        put(m, "AREA_OF_EFFECT_DAMAGE_DEFENCE", Stat.AOE_DAMAGE_RES);
        put(m, "AREA_OF_EFFECT_DAMAGE_DEFENCE_ADD", Stat.AOE_DAMAGE_ADD_RES);
        put(m, "AREA_OF_EFFECT_DAMAGE_MODIFY", Stat.AOE_DAMAGE);
        put(m, "BLOW_RATE", Stat.BLOW_CHANCE);
        put(m, "INSTANT_KILL_RESIST", Stat.LETHAL_STRIKE_RES);
        put(m, "EXPSP_RATE", Stat.EXP_SP_RATE);
        put(m, "BONUS_EXP_PET", Stat.PET_EXP_BONUS);
        put(m, "BONUS_EXP", Stat.EXP_BONUS);
        put(m, "BONUS_SP", Stat.SP_BONUS);
        put(m, "BONUS_DROP_ADENA", Stat.ADENA_DROP_AMOUNT);
        put(m, "BONUS_DROP_AMOUNT", Stat.DROP_AMOUNT);
        put(m, "BONUS_DROP_RATE", Stat.DROP_CHANCE);
        put(m, "BONUS_DROP_RATE_LCOIN", Stat.LCOIN_DROP_CHANCE);
        put(m, "BONUS_SPOIL_RATE", Stat.SPOIL_CHANCE);
        put(m, "ATTACK_CANCEL", Stat.CAST_INTERRUPT_CHANCE);
        put(m, "ARMOR_BONUS_PHYSICAL_DEFENCE", Stat.ARMOR_P_DEF);
        put(m, "ARMOR_BONUS_MAGICAL_DEFENCE", Stat.ACCESSORY_M_DEF);
        put(m, "ACCURACY_COMBAT", Stat.ACCURACY);
        put(m, "ACCURACY_MAGIC", Stat.M_ACCURACY);
        put(m, "EVASION_RATE", Stat.EVASION);
        put(m, "MAGIC_EVASION_RATE", Stat.M_EVASION);
        put(m, "PHYSICAL_ATTACK_RANGE", Stat.P_ATK_RANGE);
        put(m, "ATTACK_COUNT_MAX", Stat.ATK_MAX_TARGETS);
        put(m, "MOVE_SPEED", Stat.SPEED);
        put(m, "SPEED_LIMIT", Stat.SPEED_LIMIT);
        put(m, "RUN_SPEED", Stat.RUN_SPEED);
        put(m, "WALK_SPEED", Stat.WALK_SPEED);
        put(m, "STATIC_SPEED", Stat.STATIC_SPEED);
        put(m, "STAT_STR", Stat.STR);
        put(m, "STAT_CON", Stat.CON);
        put(m, "STAT_DEX", Stat.DEX);
        put(m, "STAT_INT", Stat.INT);
        put(m, "STAT_WIT", Stat.WIT);
        put(m, "STAT_MEN", Stat.MEN);
        put(m, "BREATH", Stat.BREATH);
        put(m, "FALL", Stat.FALL_DAMAGE);
        put(m, "FISHING_EXP_SP_BONUS", Stat.FISHING_EXP_SP_BONUS);
        put(m, "ENCHANT_RATE", Stat.ENCHANT_CHANCE);
        put(m, "FIRE_RES", Stat.FIRE_RES);
        put(m, "WIND_RES", Stat.WIND_RES);
        put(m, "WATER_RES", Stat.WATER_RES);
        put(m, "EARTH_RES", Stat.EARTH_RES);
        put(m, "HOLY_RES", Stat.HOLY_RES);
        put(m, "DARK_RES", Stat.DARK_RES);
        put(m, "MAGIC_SUCCESS_RES", Stat.M_SUCCESS_RES);
        put(m, "ABNORMAL_RESIST_PHYSICAL", Stat.P_ABNORMAL_RES);
        put(m, "ABNORMAL_RESIST_MAGICAL", Stat.M_ABNORMAL_RES);
        put(m, "REAL_DAMAGE_RESIST", Stat.REAL_DAMAGE_RES);
        put(m, "FIRE_POWER", Stat.FIRE_POWER);
        put(m, "WATER_POWER", Stat.WATER_POWER);
        put(m, "WIND_POWER", Stat.WIND_POWER);
        put(m, "EARTH_POWER", Stat.EARTH_POWER);
        put(m, "HOLY_POWER", Stat.HOLY_POWER);
        put(m, "DARK_POWER", Stat.DARK_POWER);
        put(m, "REFLECT_DAMAGE_PERCENT", Stat.REFLECT_DAMAGE);
        put(m, "REFLECT_DAMAGE_PERCENT_DEFENSE", Stat.REFLECT_DAMAGE_RES);
        put(m, "REFLECT_SKILL_MAGIC", Stat.REFLECT_M_SKILL_CHANCE);
        put(m, "REFLECT_SKILL_PHYSIC", Stat.REFLECT_P_SKILL_CHANCE);
        put(m, "VENGEANCE_SKILL_MAGIC_DAMAGE", Stat.VENGEANCE_M_SKILL_CHANCE);
        put(m, "VENGEANCE_SKILL_PHYSICAL_DAMAGE", Stat.VENGEANCE_P_SKILL_CHANCE);
        put(m, "ABSORB_DAMAGE_PERCENT", Stat.HP_ABSORB);
        put(m, "ABSORB_DAMAGE_DEFENCE", Stat.HP_ABSORB_RES);
        put(m, "TRANSFER_DAMAGE_SUMMON_PERCENT", Stat.DAMAGE_TRANSFER_TO_SUMMON);
        put(m, "MANA_SHIELD_PERCENT", Stat.MANA_SHIELD);
        put(m, "TRANSFER_DAMAGE_TO_PLAYER", Stat.DAMAGE_TRANSFER_TO_PLAYER);
        put(m, "ABSORB_MANA_DAMAGE_PERCENT", Stat.MP_ABSORB);
        put(m, "WEIGHT_LIMIT", Stat.WEIGHT_LIMIT);
        put(m, "WEIGHT_PENALTY", Stat.WEIGHT_PENALTY);
        put(m, "INVENTORY_NORMAL", Stat.INV_LIMIT);
        put(m, "STORAGE_PRIVATE", Stat.WAREHOUSE_LIMIT);
        put(m, "TRADE_SELL", Stat.PRIVATE_SELL_LIMIT);
        put(m, "TRADE_BUY", Stat.PRIVATE_BUY_LIMIT);
        put(m, "RECIPE_DWARVEN", Stat.DWARVEN_RECIPE_LIMIT);
        put(m, "RECIPE_COMMON", Stat.COMMON_RECIPE_LIMIT);
        put(m, "SKILL_MASTERY", Stat.SKILL_MASTERY);
        put(m, "SKILL_MASTERY_RATE", Stat.SKILL_MASTERY_RATE);
        put(m, "VITALITY_CONSUME_RATE", Stat.VITALITY_CONSUME_RATE);
        put(m, "VITALITY_EXP_RATE", Stat.VITALITY_EXP_RATE);
        put(m, "MAGIC_LAMP_EXP_RATE", Stat.MAGIC_LAMP_EXP_RATE);
        put(m, "HENNA_SLOTS_AVAILABLE", Stat.HENNA_SLOTS);
        put(m, "MAX_SOULS", Stat.MAX_SOULS);
        put(m, "REDUCE_EXP_LOST_BY_PVP", Stat.PVP_EXP_LOSS_REDUCTION);
        put(m, "REDUCE_EXP_LOST_BY_MOB", Stat.PVE_EXP_LOSS_REDUCTION);
        put(m, "REDUCE_EXP_LOST_BY_RAID", Stat.RAID_EXP_LOSS_REDUCTION);
        put(m, "REDUCE_DEATH_PENALTY_BY_PVP", Stat.PVP_DEATH_PENALTY_REDUCTION);
        put(m, "REDUCE_DEATH_PENALTY_BY_MOB", Stat.PVE_DEATH_PENALTY_REDUCTION);
        put(m, "REDUCE_DEATH_PENALTY_BY_RAID", Stat.RAID_DEATH_PENALTY_REDUCTION);
        put(m, "BROOCH_JEWELS", Stat.BROOCH_JEWEL_SLOTS);
        put(m, "AGATHION_SLOTS", Stat.AGATHION_SLOTS);
        put(m, "MAX_CUBIC", Stat.MAX_CUBICS);
        put(m, "RANDOM_DAMAGE", Stat.RANDOM_DAMAGE);
        put(m, "DAMAGE_LIMIT", Stat.DAMAGE_TAKEN_LIMIT);
        put(m, "MAX_MOMENTUM", Stat.MAX_CHARGES);
        put(m, "CRAFTING_CRITICAL", Stat.CRAFT_CRIT_CHANCE);
        put(m, "SHOTS_BONUS", Stat.SOULSHOT_DAMAGE, Stat.SPIRITSHOT_DAMAGE);
        put(m, "SOULSHOT_RESISTANCE", Stat.SOULSHOT_DAMAGE_RES);
        put(m, "SPIRITSHOT_RESISTANCE", Stat.SPIRITSHOT_DAMAGE_RES);
        put(m, "WORLD_CHAT_POINTS", Stat.WORLD_CHAT_LIMIT);
        put(m, "IMMOBILE_DAMAGE_BONUS", Stat.IMMOBILE_DAMAGE);
        put(m, "IMMOBILE_DAMAGE_RESIST", Stat.IMMOBILE_DAMAGE_RES);
        put(m, "CRAFT_RATE", Stat.CRAFT_CHANCE);
        put(m, "ELIXIR_USAGE_LIMIT", Stat.ELIXIR_LIMIT);
        put(m, "RESURRECTION_FEE_MODIFIER", Stat.RESURRECTION_FEE_RATE);
        put(m, "COMBAT_POWER", Stat.COMBAT_POWER);
        return Map.copyOf(m);
    }

    private static Map<String, Stat> buildInverted() {
        return Map.of(
                "BLOW_RATE_DEFENCE", Stat.BLOW_CHANCE_RES,
                "RESIST_ABNORMAL_DEBUFF", Stat.DEBUFF_RES,
                "RESIST_DISPEL_BUFF", Stat.DISPEL_RES,
                "DAMAGE_ZONE_VULN", Stat.DAMAGE_ZONE_RES);
    }

    private static void put(Map<String, List<Stat>> m, String engine, Stat... stats) {
        m.put(engine, List.of(stats));
    }
}
