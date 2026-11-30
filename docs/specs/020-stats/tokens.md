# Stat tokens

Every `Stat` constant, grouped by what the stat means. The first blocks are shared: a stat the character, an NPC,
an item and a skill modifier all carry (`P_ATK`, `MAX_HP`) has one token in one block. Stats only one kind of entity
carries follow in their own blocks. Token naming: [`spec.md`](spec.md) §1. "orientation": **as is** = the engine
value maps unchanged; **invert** = vulnerability-oriented engine token, the host applies [`spec.md`](spec.md) §2.

## Base stats

| constant | orientation | meaning                      |
| -------- | ----------- | ---------------------------- |
| STR      | as is       | strength                     |
| DEX      | as is       | dexterity                    |
| CON      | as is       | constitution                 |
| INT      | as is       | intelligence                 |
| WIT      | as is       | wit                          |
| MEN      | as is       | mental power                 |
| CHA      | as is       | charisma (GoD-era base stat) |
| LUC      | as is       | luck (GoD-era base stat)     |

## Vitals and recovery

| constant               | orientation | meaning                                       |
| ---------------------- | ----------- | --------------------------------------------- |
| MAX_HP                 | as is       | maximum HP                                    |
| MAX_MP                 | as is       | maximum MP                                    |
| HP_REGEN               | as is       | HP regeneration                               |
| MP_REGEN               | as is       | MP regeneration                               |
| MAX_CP                 | as is       | maximum CP                                    |
| MAX_RECOVERABLE_HP     | as is       | cap of HP restorable by heals                 |
| MAX_RECOVERABLE_MP     | as is       | cap of MP restorable by heals                 |
| MAX_RECOVERABLE_CP     | as is       | cap of CP restorable by heals                 |
| CP_REGEN               | as is       | CP regeneration                               |
| HP_HEAL_RECEIVED       | as is       | effectiveness of HP heals received (relative) |
| HP_HEAL_RECEIVED_ADD   | as is       | flat bonus to HP heals received               |
| HP_HEAL_POWER          | as is       | outgoing heal power of the healer             |
| MP_HEAL_RECEIVED       | as is       | effectiveness of MP recovery received         |
| HP_POTION_RECOVERY     | as is       | relative bonus to HP restored by potions      |
| HP_POTION_RECOVERY_ADD | as is       | flat bonus to HP restored by potions          |
| MP_POTION_RECOVERY     | as is       | relative bonus to MP restored by potions      |
| MP_POTION_RECOVERY_ADD | as is       | flat bonus to MP restored by potions          |
| CP_POTION_RECOVERY     | as is       | relative bonus to CP restored by potions      |
| CP_POTION_RECOVERY_ADD | as is       | flat bonus to CP restored by potions          |
| DAMAGE_TAKEN_LIMIT     | as is       | cap of damage taken per hit                   |

## Attack

| constant        | orientation | meaning                                                                            |
| --------------- | ----------- | ---------------------------------------------------------------------------------- |
| P_ATK           | as is       | physical attack                                                                    |
| M_ATK           | as is       | magic attack                                                                       |
| P_ATK_SPD       | as is       | speed of the normal attack                                                         |
| CAST_SPD        | as is       | casting speed                                                                      |
| CRIT_RATE       | as is       | physical critical rate                                                             |
| M_CRIT_RATE     | as is       | magic critical rate                                                                |
| ACCURACY        | as is       | physical accuracy                                                                  |
| P_ATK_RANGE     | as is       | distance from which the normal attack reaches its target                           |
| P_ATK_RADIUS    | as is       | radius around the attacker within which the normal attack also hits nearby targets |
| P_ATK_ANGLE     | as is       | angle of the sector within which the normal attack also hits nearby targets        |
| P_ATK_DIRECTION | as is       | turn of that sector away from the attacker's heading                               |

## Defence

| constant      | orientation | meaning                                          |
| ------------- | ----------- | ------------------------------------------------ |
| P_DEF         | as is       | physical defence                                 |
| M_DEF         | as is       | magic defence                                    |
| EVASION       | as is       | physical evasion                                 |
| SHIELD_DEF    | as is       | shield defence                                   |
| SHIELD_RATE   | as is       | shield block rate                                |
| M_SUCCESS_RES | as is       | resistance to the success of magic (debuff land) |

## Movement

| constant     | orientation | meaning                       |
| ------------ | ----------- | ----------------------------- |
| SPEED        | as is       | movement speed                |
| RUN_SPEED    | as is       | running speed                 |
| WALK_SPEED   | as is       | walking speed                 |
| SPEED_LIMIT  | as is       | cap of movement speed         |
| STATIC_SPEED | as is       | fixed movement speed override |

## Attributes

| constant    | orientation | meaning                      |
| ----------- | ----------- | ---------------------------- |
| FIRE_POWER  | as is       | fire attribute attack power  |
| WATER_POWER | as is       | water attribute attack power |
| WIND_POWER  | as is       | wind attribute attack power  |
| EARTH_POWER | as is       | earth attribute attack power |
| HOLY_POWER  | as is       | holy attribute attack power  |
| DARK_POWER  | as is       | dark attribute attack power  |
| FIRE_RES    | as is       | fire attribute resistance    |
| WATER_RES   | as is       | water attribute resistance   |
| WIND_RES    | as is       | wind attribute resistance    |
| EARTH_RES   | as is       | earth attribute resistance   |
| HOLY_RES    | as is       | holy attribute resistance    |
| DARK_RES    | as is       | dark attribute resistance    |

## Skill power, reuse, evasion, damage modifiers

| constant                | orientation | meaning                                               |
| ----------------------- | ----------- | ----------------------------------------------------- |
| P_SKILL_POWER           | as is       | power multiplier of physical skills                   |
| M_SKILL_POWER           | as is       | power multiplier of magic skills                      |
| SKILL_POWER_ADD         | as is       | flat skill power added                                |
| CHARGE_SKILL_POWER      | as is       | power bonus of charge (momentum) skills               |
| WEAPON_P_ATK_BONUS      | as is       | flat bonus to the weapon's P. Atk.                    |
| WEAPON_P_ATK_BONUS_RATE | as is       | multiplier of the weapon's P. Atk.                    |
| WEAPON_M_ATK_BONUS      | as is       | flat bonus to the weapon's M. Atk.                    |
| WEAPON_M_ATK_BONUS_RATE | as is       | multiplier of the weapon's M. Atk.                    |
| M_ATK_BY_P_ATK          | as is       | share of P. Atk. added to M. Atk.                     |
| ATK_REUSE               | as is       | reuse of bow/crossbow normal attacks                  |
| P_SKILL_REUSE           | as is       | reuse delay of physical skills                        |
| M_SKILL_REUSE           | as is       | reuse delay of magic skills                           |
| STATIC_SKILL_REUSE      | as is       | reuse delay of static skills                          |
| SONG_DANCE_REUSE        | as is       | reuse delay of songs/dances                           |
| STATIC_ATK_SPD          | as is       | fixed attack speed override                           |
| STATIC_CAST_SPD         | as is       | fixed casting speed override                          |
| M_ACCURACY              | as is       | magic accuracy                                        |
| M_EVASION               | as is       | magic evasion                                         |
| P_SKILL_EVASION         | as is       | chance to evade physical skills                       |
| M_SKILL_EVASION         | as is       | chance to evade magic skills                          |
| STATIC_SKILL_EVASION    | as is       | chance to evade static skills                         |
| ATK_MAX_TARGETS         | as is       | max targets of a normal attack (polearm)              |
| SHIELD_DEF_ANGLE        | as is       | shield block angle                                    |
| CAST_INTERRUPT_CHANCE   | as is       | chance that damage taken interrupts casting           |
| P_DEF_IGNORE            | as is       | relative share of the target's P. Def. ignored        |
| P_DEF_IGNORE_ADD        | as is       | flat P. Def. ignored                                  |
| SHIELD_DEF_IGNORE       | as is       | relative share of the target's shield defence ignored |
| SHIELD_DEF_IGNORE_ADD   | as is       | flat shield defence ignored                           |
| ACCESSORY_M_DEF         | as is       | M. Def. bonus of jewellery                            |
| ARMOR_P_DEF             | as is       | P. Def. bonus of armor pieces                         |
| REAR_DAMAGE             | as is       | damage multiplier when attacking from behind          |
| IGNORE_DAMAGE_REDUCTION | as is       | ignores the target's flat damage reduction            |
| AOE_DAMAGE              | as is       | damage multiplier of AoE skills dealt                 |
| AOE_DAMAGE_RES          | invert      | resistance to AoE damage (relative)                   |
| AOE_DAMAGE_ADD_RES      | invert      | resistance to AoE damage (flat)                       |
| IMMOBILE_DAMAGE         | as is       | damage bonus against immobilized targets              |
| IMMOBILE_DAMAGE_RES     | as is       | damage reduction while immobilized                    |
| REAL_DAMAGE_RES         | as is       | resistance to fixed (real) damage                     |
| M_DAMAGE_RES            | invert      | resistance to magic damage taken                      |
| COMBAT_POWER            | as is       | combat power rating                                   |

## Critical, blow, lethal

| constant                    | orientation | meaning                                              |
| --------------------------- | ----------- | ---------------------------------------------------- |
| CRIT_DAMAGE                 | as is       | physical critical damage (relative)                  |
| CRIT_DAMAGE_ADD             | as is       | physical critical damage (flat)                      |
| M_CRIT_DAMAGE               | as is       | magic critical damage (relative)                     |
| M_CRIT_DAMAGE_ADD           | as is       | magic critical damage (flat)                         |
| P_SKILL_CRIT_RATE           | as is       | critical rate of physical skills                     |
| P_SKILL_CRIT_DAMAGE         | as is       | critical damage of physical skills (relative)        |
| P_SKILL_CRIT_DAMAGE_ADD     | as is       | critical damage of physical skills (flat)            |
| CRIT_RATE_CAP_ADD           | as is       | raises the physical critical rate cap                |
| M_CRIT_RATE_CAP_ADD         | as is       | raises the magic critical rate cap                   |
| M_CRIT_RATE_BY_CRIT_RATE    | as is       | share of physical crit rate added to magic crit rate |
| CRIT_RATE_RES               | invert      | resistance to incoming physical crit rate (relative) |
| CRIT_RATE_ADD_RES           | invert      | same, flat                                           |
| CRIT_DAMAGE_RES             | invert      | resistance to incoming physical crit damage          |
| CRIT_DAMAGE_ADD_RES         | invert      | same, flat                                           |
| M_CRIT_RATE_RES             | invert      | resistance to incoming magic crit rate (relative)    |
| M_CRIT_RATE_ADD_RES         | invert      | same, flat                                           |
| M_CRIT_DAMAGE_RES           | invert      | resistance to incoming magic crit damage             |
| M_CRIT_DAMAGE_ADD_RES       | invert      | same, flat                                           |
| P_SKILL_CRIT_RATE_RES       | invert      | resistance to incoming physical-skill crit rate      |
| P_SKILL_CRIT_RATE_ADD_RES   | invert      | same, flat                                           |
| P_SKILL_CRIT_DAMAGE_RES     | invert      | resistance to incoming physical-skill crit damage    |
| P_SKILL_CRIT_DAMAGE_ADD_RES | invert      | same, flat                                           |
| BLOW_CHANCE_RES             | invert      | resistance to incoming blows                         |
| LETHAL_STRIKE_RES           | as is       | resistance to lethal strike                          |

## PvP / PvE (`_DEF` and `_DAMAGE_TAKEN` = damage-taken multipliers; as is)

| constant                 | meaning                                     |
| ------------------------ | ------------------------------------------- |
| PVP_P_DAMAGE             | PvP normal-attack damage                    |
| PVP_P_SKILL_DAMAGE       | PvP physical-skill damage                   |
| PVP_M_DAMAGE             | PvP magic damage                            |
| PVP_P_DEF                | PvP defence vs normal attacks               |
| PVP_P_SKILL_DEF          | PvP defence vs physical skills              |
| PVP_M_DEF                | PvP defence vs magic                        |
| PVE_P_DAMAGE             | PvE normal-attack damage                    |
| PVE_P_SKILL_DAMAGE       | PvE physical-skill damage                   |
| PVE_M_DAMAGE             | PvE magic damage                            |
| PVE_BOW_DAMAGE           | PvE bow normal-attack damage                |
| PVE_BOW_SKILL_DAMAGE     | PvE bow skill damage                        |
| PVE_P_DEF                | PvE defence vs normal attacks               |
| PVE_P_SKILL_DEF          | PvE defence vs physical skills              |
| PVE_M_DEF                | PvE defence vs magic                        |
| PVE_BOW_DEF              | PvE defence vs bow normal attacks           |
| PVE_BOW_SKILL_DEF        | PvE defence vs bow skills                   |
| PVE_RAID_P_DAMAGE        | damage vs raid bosses, normal attacks       |
| PVE_RAID_P_SKILL_DAMAGE  | damage vs raid bosses, physical skills      |
| PVE_RAID_M_DAMAGE        | damage vs raid bosses, magic                |
| PVE_RAID_P_DEF           | defence vs raid bosses, normal attacks      |
| PVE_RAID_P_SKILL_DEF     | defence vs raid bosses, physical skills     |
| PVE_RAID_M_DEF           | defence vs raid bosses, magic               |
| PVP_DAMAGE_TAKEN         | multiplier of all damage taken from players |
| PVE_DAMAGE_TAKEN         | multiplier of all damage taken from NPCs    |
| PVE_MONSTER_DAMAGE_TAKEN | same, from monsters                         |
| PVE_RAID_DAMAGE_TAKEN    | same, from raid bosses                      |

## Immunities, abnormal resistance

| constant        | orientation | meaning                                              |
| --------------- | ----------- | ---------------------------------------------------- |
| DEBUFF_IMMUNITY | as is       | immune to debuffs                                    |
| BUFF_IMMUNITY   | as is       | immune to buffs                                      |
| P_ABNORMAL_RES  | as is       | resistance to abnormals of basic property `PHYSICAL` |
| M_ABNORMAL_RES  | as is       | resistance to abnormals of basic property `MAGIC`    |

## Elemental spirits

| constant                     | meaning                |
| ---------------------------- | ---------------------- |
| ELEMENTAL_SPIRIT_FIRE_POWER  | fire spirit attack     |
| ELEMENTAL_SPIRIT_WATER_POWER | water spirit attack    |
| ELEMENTAL_SPIRIT_WIND_POWER  | wind spirit attack     |
| ELEMENTAL_SPIRIT_EARTH_POWER | earth spirit attack    |
| ELEMENTAL_SPIRIT_FIRE_RES    | fire spirit defence    |
| ELEMENTAL_SPIRIT_WATER_RES   | water spirit defence   |
| ELEMENTAL_SPIRIT_WIND_RES    | wind spirit defence    |
| ELEMENTAL_SPIRIT_EARTH_RES   | earth spirit defence   |
| ELEMENTAL_SPIRIT_CRIT_RATE   | spirit critical rate   |
| ELEMENTAL_SPIRIT_CRIT_DAMAGE | spirit critical damage |
| ELEMENTAL_SPIRIT_EXP_BONUS   | spirit EXP gain bonus  |

## Trait axes (`<SkillTrait>_POWER` attacker / `<SkillTrait>_RES` defender)

Attacker side `<SkillTrait>_POWER` and defender side `<SkillTrait>_RES`; every `_RES` follows `spec.md` §2 (a
vulnerability-oriented engine token is inverted by the host, a defence-oriented one maps as is).

| constant              | meaning                                 |
| --------------------- | --------------------------------------- |
| BLEED_POWER           | power to land bleed                     |
| BLEED_RES             | resistance to bleed                     |
| POISON_POWER          | power to land poison                    |
| POISON_RES            | resistance to poison                    |
| SHOCK_POWER           | power to land stun                      |
| SHOCK_RES             | resistance to stun                      |
| PARALYZE_POWER        | power to land paralysis                 |
| PARALYZE_RES          | resistance to paralysis                 |
| HOLD_POWER            | power to land root/hold                 |
| HOLD_RES              | resistance to root/hold                 |
| SLEEP_POWER           | power to land sleep                     |
| SLEEP_RES             | resistance to sleep                     |
| DERANGEMENT_POWER     | power to land mental effects            |
| DERANGEMENT_RES       | resistance to mental effects            |
| VALAKAS_POWER         | Valakas-trait attack                    |
| VALAKAS_RES           | Valakas-trait resistance                |
| DISARM_WEAPON_POWER   | power to land disarm                    |
| DISARM_WEAPON_RES     | resistance to disarm                    |
| PHYSICAL_BLOCKADE_RES | resistance to physical-blockade effects |
| BOSS_RES              | resistance to boss-trait skills         |
| GUST_RES              | resistance to gust                      |
| DEATH_RES             | resistance to death-trait skills        |
| TURN_STONE_POWER      | power to land petrification             |
| TURN_STONE_RES        | resistance to petrification             |
| ROOT_PHYSICALLY_RES   | resistance to physical root             |
| KNOCK_BACK_POWER      | power to land knock-back                |
| KNOCK_BACK_RES        | resistance to knock-back                |
| KNOCK_DOWN_POWER      | power to land knock-down                |
| KNOCK_DOWN_RES        | resistance to knock-down                |
| PULL_POWER            | power to land pull                      |
| PULL_RES              | resistance to pull                      |
| AIR_BIND_RES          | resistance to air bind                  |
| FEAR_POWER            | power to land fear                      |
| FEAR_RES              | resistance to fear                      |
| SILENCE_POWER         | power to land silence                   |
| SILENCE_RES           | resistance to silence                   |
| SUPPRESSION_POWER     | power to land suppression               |
| SUPPRESSION_RES       | resistance to suppression               |
| INFECTION_POWER       | power to land infection                 |
| INFECTION_RES         | resistance to infection                 |
| ANOMALY_POWER         | power to land anomaly                   |
| ANOMALY_RES           | resistance to anomaly                   |
| IMPRISON_POWER        | power to land imprison                  |
| IMPRISON_RES          | resistance to imprison                  |
| DEPORT_RES            | resistance to deport                    |
| CHANGE_BODY_RES       | resistance to body change               |
| ZONE_RES              | resistance to zone-trait skills         |
| PSYCHIC_RES           | resistance to psychic-trait skills      |

## Effect-category axes

| constant        | orientation | meaning                                  |
| --------------- | ----------- | ---------------------------------------- |
| DISPEL_POWER    | as is       | power of dispel skills                   |
| DISPEL_RES      | invert      | resistance to having buffs dispelled     |
| DEBUFF_POWER    | as is       | power to land debuffs in general         |
| DEBUFF_RES      | invert      | resistance to debuffs in general         |
| BUFF_RES        | invert      | resistance to being buffed               |
| MOVEMENT_POWER  | as is       | power of movement-impairing effects      |
| MOVEMENT_RES    | invert      | resistance to movement-impairing effects |
| DAMAGE_ZONE_RES | invert      | resistance to damage zones               |

## Weapon-type axes (`_RES` follows `spec.md` §2; `_POWER` as is)

| constant            | meaning                          |
| ------------------- | -------------------------------- |
| SWORD_RES           | resistance to swords             |
| BIG_SWORD_RES       | resistance to two-handed swords  |
| BLUNT_RES           | resistance to blunts             |
| BIG_BLUNT_RES       | resistance to two-handed blunts  |
| DUAL_BLUNT_RES      | resistance to dual blunts        |
| DAGGER_RES          | resistance to daggers            |
| DUAL_DAGGER_RES     | resistance to dual daggers       |
| BOW_RES             | resistance to bows               |
| CROSSBOW_RES        | resistance to crossbows          |
| POLE_RES            | resistance to polearms           |
| FIST_RES            | resistance to fists              |
| DUAL_FIST_RES       | resistance to dual fists         |
| DUAL_SWORD_RES      | resistance to dual swords        |
| RAPIER_RES          | resistance to rapiers            |
| ANCIENT_SWORD_RES   | resistance to ancient swords     |
| PISTOLS_RES         | resistance to pistols            |
| ETC_RES             | resistance to other weapons      |
| PET_RES             | resistance to pet attacks        |
| SWORD_POWER         | attack bonus with swords         |
| BLUNT_POWER         | attack bonus with blunts         |
| DAGGER_POWER        | attack bonus with daggers        |
| DUAL_DAGGER_POWER   | attack bonus with dual daggers   |
| BOW_POWER           | attack bonus with bows           |
| POLE_POWER          | attack bonus with polearms       |
| FIST_POWER          | attack bonus with fists          |
| DUAL_FIST_POWER     | attack bonus with dual fists     |
| DUAL_SWORD_POWER    | attack bonus with dual swords    |
| RAPIER_POWER        | attack bonus with rapiers        |
| ANCIENT_SWORD_POWER | attack bonus with ancient swords |
| PISTOLS_POWER       | attack bonus with pistols        |

## Race axes (`<NpcRace>_POWER` only)

Only the attacker side exists. There is no `<RACE>_RES`: defence against attackers of a race and "the holder is of
that race" are different engine concepts, so both travel raw.

| constant             | meaning                         |
| -------------------- | ------------------------------- |
| PLANT_POWER          | bonus damage vs plants          |
| BUG_POWER            | bonus damage vs insects         |
| ANIMAL_POWER         | bonus damage vs animals         |
| BEAST_POWER          | bonus damage vs beasts          |
| DRAGON_POWER         | bonus damage vs dragons         |
| GIANT_POWER          | bonus damage vs giants          |
| MAGIC_CREATURE_POWER | bonus damage vs magic creatures |
| UNDEAD_POWER         | bonus damage vs undead          |
| DEMON_POWER          | bonus damage vs demons          |

## Reflect, absorb, transfer (all as is)

| constant                  | meaning                                         |
| ------------------------- | ----------------------------------------------- |
| REFLECT_DAMAGE            | share of melee damage reflected to the attacker |
| REFLECT_DAMAGE_RES        | reduces damage reflected back at the actor      |
| REFLECT_P_SKILL_CHANCE    | chance to reflect a physical skill              |
| REFLECT_M_SKILL_CHANCE    | chance to reflect a magic skill                 |
| VENGEANCE_P_SKILL_CHANCE  | chance to return full physical-skill damage     |
| VENGEANCE_M_SKILL_CHANCE  | chance to return full magic-skill damage        |
| HP_ABSORB                 | share of dealt damage returned as HP            |
| HP_ABSORB_RES             | reduces HP absorbed from the actor              |
| MP_ABSORB                 | share of dealt damage returned as MP            |
| MANA_SHIELD               | share of damage taken from MP instead of HP     |
| DAMAGE_TRANSFER_TO_SUMMON | share of damage passed to the own summon        |
| DAMAGE_TRANSFER_TO_PLAYER | share of damage passed to a linked player       |

## Skill-use economy and resources (all as is)

| constant                | meaning                                   |
| ----------------------- | ----------------------------------------- |
| P_SKILL_MP_CONSUME      | MP cost of physical skills                |
| M_SKILL_MP_CONSUME      | MP cost of magic skills                   |
| STATIC_SKILL_MP_CONSUME | MP cost of static skills                  |
| SONG_DANCE_MP_CONSUME   | MP cost of songs/dances                   |
| BOW_MP_CONSUME          | MP spent per bow shot                     |
| SKILL_MASTERY           | Skill Mastery proc stat                   |
| SKILL_MASTERY_RATE      | Skill Mastery chance multiplier           |
| MAX_SOULS               | soul charge cap                           |
| MAX_CHARGES             | charge (momentum) cap                     |
| MAX_CUBICS              | simultaneous cubics                       |
| SOULSHOT_DAMAGE         | soulshot damage bonus                     |
| SPIRITSHOT_DAMAGE       | spiritshot damage bonus                   |
| SOULSHOT_DAMAGE_RES     | resistance to the soulshot damage bonus   |
| SPIRITSHOT_DAMAGE_RES   | resistance to the spiritshot damage bonus |

## Character economy, environment, slots

| constant                     | orientation | meaning                              |
| ---------------------------- | ----------- | ------------------------------------ |
| AUTOLOOT                     | as is       | picks dropped items up automatically |
| INV_LIMIT                    | as is       | inventory slots                      |
| EXP_SP_RATE                  | as is       | multiplier of EXP and SP from kills  |
| EXP_BONUS                    | as is       | EXP gain bonus                       |
| SP_BONUS                     | as is       | SP gain bonus                        |
| PET_EXP_BONUS                | as is       | pet EXP gain bonus                   |
| DROP_CHANCE                  | as is       | item drop chance multiplier          |
| DROP_AMOUNT                  | as is       | dropped item amount multiplier       |
| ADENA_DROP_AMOUNT            | as is       | adena amount multiplier              |
| SPOIL_CHANCE                 | as is       | spoil chance multiplier              |
| RAID_DROP_CHANCE             | as is       | raid boss drop chance multiplier     |
| LCOIN_DROP_CHANCE            | as is       | L-Coin drop chance multiplier        |
| FAME_RATE                    | as is       | fame gain multiplier                 |
| VITALITY_CONSUME_RATE        | as is       | vitality drain speed                 |
| VITALITY_EXP_RATE            | as is       | EXP bonus from vitality              |
| MAGIC_LAMP_EXP_RATE          | as is       | magic lamp gauge fill multiplier     |
| FISHING_EXP_SP_BONUS         | as is       | EXP/SP bonus from fishing            |
| FISHING_EXPERTISE            | as is       | fishing expertise                    |
| ENCHANT_CHANCE               | as is       | item enchant success bonus           |
| CRAFT_CHANCE                 | as is       | crafting success bonus               |
| CRAFT_CRIT_CHANCE            | as is       | crafting critical chance             |
| RESURRECTION_FEE_RATE        | as is       | resurrection fee multiplier          |
| EXPERTISE_GRADE              | as is       | expertise grade override             |
| PVP_EXP_LOSS_REDUCTION       | as is       | less EXP lost on PvP death           |
| PVE_EXP_LOSS_REDUCTION       | as is       | less EXP lost on death to a monster  |
| RAID_EXP_LOSS_REDUCTION      | as is       | less EXP lost on death to a raid     |
| PVP_DEATH_PENALTY_REDUCTION  | as is       | lower death-penalty chance, PvP      |
| PVE_DEATH_PENALTY_REDUCTION  | as is       | same, monster                        |
| RAID_DEATH_PENALTY_REDUCTION | as is       | same, raid                           |
| WEIGHT_LIMIT                 | as is       | carry weight capacity                |
| WEIGHT_PENALTY               | as is       | overweight penalty modifier          |
| BREATH                       | as is       | underwater breath gauge              |
| FALL_DAMAGE                  | as is       | fall damage modifier                 |
| PET_FEED_BONUS               | as is       | pet food efficiency                  |
| WAREHOUSE_LIMIT              | as is       | private warehouse slots              |
| FREIGHT_LIMIT                | as is       | freight slots                        |
| PRIVATE_SELL_LIMIT           | as is       | private store (sell) slots           |
| PRIVATE_BUY_LIMIT            | as is       | private store (buy) slots            |
| DWARVEN_RECIPE_LIMIT         | as is       | dwarven recipe book slots            |
| COMMON_RECIPE_LIMIT          | as is       | common recipe book slots             |
| TALISMAN_SLOTS               | as is       | talisman slots unlocked              |
| CLOAK_SLOT                   | as is       | cloak slot unlocked                  |
| BROOCH_JEWEL_SLOTS           | as is       | brooch jewel slots                   |
| AGATHION_SLOTS               | as is       | agathion slots                       |
| HENNA_SLOTS                  | as is       | dye slots                            |
| WORLD_CHAT_LIMIT             | as is       | world chat uses per day              |
| ELIXIR_LIMIT                 | as is       | elixir use limit                     |

## Skill characteristics

Values of a skill level (`SkillBasicProperty`), not bonuses.

| constant           | orientation | meaning                                                |
| ------------------ | ----------- | ------------------------------------------------------ |
| POWER              | as is       | skill power                                            |
| PVP_POWER          | as is       | skill power against players                            |
| PVE_POWER          | as is       | skill power against monsters                           |
| MAGIC_LEVEL        | as is       | magic level of the skill                               |
| BLOW_CHANCE        | as is       | chance of a blow skill to land                         |
| LETHAL_STRIKE_RATE | as is       | chance of a lethal strike                              |
| HALF_KILL_RATE     | as is       | chance of a half kill                                  |
| MP_CONSUME         | as is       | MP spent by the cast; on a weapon, MP spent per attack |
| MP_INITIAL_CONSUME | as is       | MP spent when the cast starts                          |
| HP_CONSUME         | as is       | HP spent                                               |
| CONSUMED_ITEM      | as is       | item spent per cast                                    |
| SOUL_CONSUME       | as is       | souls spent                                            |
| ENERGY_CONSUME     | as is       | energy spent                                           |
| CHARGE_CONSUME     | as is       | charges spent                                          |
| CAST_RANGE         | as is       | cast range                                             |
| EFFECT_RANGE       | as is       | range within which the effect still applies            |
| AOE_RANGE          | as is       | radius of the skill area                               |
| MAX_TARGETS        | as is       | max targets of the skill                               |
| FAN_START_ANGLE    | as is       | start angle of the skill fan area                      |
| FAN_RADIUS         | as is       | radius of the skill fan area                           |
| FAN_ANGLE          | as is       | angle of the skill fan area                            |
| CAST_TIME          | as is       | cast time                                              |
| COOL_TIME          | as is       | cool time after the cast                               |
| REUSE_DELAY        | as is       | reuse delay                                            |
| ABNORMAL_LEVEL     | as is       | level of the applied abnormal                          |
| ABNORMAL_TIME      | as is       | duration of the applied abnormal                       |
| ABNORMAL_TYPE      | as is       | type of the applied abnormal                           |
| ACTIVATE_RATE      | as is       | base land chance                                       |
| MIN_CHANCE         | as is       | lower bound of the land chance                         |
| MAX_CHANCE         | as is       | upper bound of the land chance                         |
| LEVEL_MODIFIER     | as is       | level-difference modifier of the land chance           |
| SAVE_VS            | as is       | base stat the target resists with                      |
| NEGATE_RATE        | as is       | chance to negate effects                               |
| AGGRO_POINTS       | as is       | hate added to the target                               |
| TARGET             | as is       | target type                                            |
| OPERATION          | as is       | operation type                                         |
| MAGIC              | as is       | magic type of the skill                                |
| OFFENSIVE          | as is       | offensive skill                                        |
| OVER_HIT           | as is       | over-hit is possible                                   |
| OLYMPIAD_USABLE    | as is       | usable in the Olympiad                                 |
| ENCHANTABLE        | as is       | can be enchanted                                       |
| REQUIRED_WEAPON    | as is       | weapon types the skill requires                        |

## NPC

| constant    | orientation | meaning                           |
| ----------- | ----------- | --------------------------------- |
| AGGRO_RANGE | as is       | distance at which the NPC aggroes |

## Item: weapon

Weapon properties, not stat functions, carried in `ItemStats.stats`. A weapon without the property carries no key;
the two keys of a reduced consumption pair travel together or not at all.

| constant                  | orientation | meaning                                                                        |
| ------------------------- | ----------- | ------------------------------------------------------------------------------ |
| RANDOM_DAMAGE             | as is       | random damage spread of the weapon, percent                                    |
| SOULSHOT_COUNT            | as is       | soulshots spent per attack                                                     |
| SPIRITSHOT_COUNT          | as is       | spiritshots spent per cast                                                     |
| MAGIC_WEAPON              | as is       | weapon is magic; the item carries it as the `magicWeapon` flag, not in the map |
| REDUCED_SOULSHOT_CHANCE   | as is       | chance, percent `[0, 100]`, that an attack spends `REDUCED_SOULSHOT_COUNT`     |
| REDUCED_SOULSHOT_COUNT    | as is       | soulshots spent when the reduction procs                                       |
| REDUCED_MP_CONSUME_CHANCE | as is       | chance, percent `[0, 100]`, that an attack spends `REDUCED_MP_CONSUME_COUNT`   |
| REDUCED_MP_CONSUME_COUNT  | as is       | MP spent when the reduction procs                                              |

## Stat modifier notes

- One engine handler may write several stats (N3), e.g. a shot bonus writes `SOULSHOT_DAMAGE` and
  `SPIRITSHOT_DAMAGE`; a "reduce drop penalty" handler by type writes the matching `*_EXP_LOSS_REDUCTION` /
  `*_DEATH_PENALTY_REDUCTION` stat (or all three PvP/PvE/raid stats for the "any" type).
- Per-magic-type handlers (MP cost, reuse, evasion) map to the `P_SKILL_` / `M_SKILL_` / `STATIC_SKILL_` /
  `SONG_DANCE_` variant; other magic types give `stat = null`.
- UI breakdown buckets of one value (active / passive experience bonus, magic-lamp bonus split) are not emitted;
  only the real stat is.
- Damage-taken-by-attacker-kind handlers map to `PVP_DAMAGE_TAKEN`, `PVE_DAMAGE_TAKEN`,
  `PVE_MONSTER_DAMAGE_TAKEN`, `PVE_RAID_DAMAGE_TAKEN`; slot-enlarge handlers by type map to `INV_LIMIT`,
  `WAREHOUSE_LIMIT`, `PRIVATE_SELL_LIMIT`, `PRIVATE_BUY_LIMIT`, `DWARVEN_RECIPE_LIMIT`, `COMMON_RECIPE_LIMIT`.
- Percent resist-abnormal / resist-dispel handlers by category are emitted as `PERCENT -amount` on `DEBUFF_RES` /
  `DISPEL_RES` (exact inversion, `spec.md` §2).
- Positional critical bonuses are `CRIT_DAMAGE` / `CRIT_RATE` with a modifier `conditionTree`
  `CASTER_POSITION_TO_TARGET{relativePositions}`.
- Two-handed weapon bonuses are one `STAT_MODIFIER` effect with N modifiers, each
  `conditionTree = AND(CASTER_HAS_EQUIPPED_TYPE{weaponTypes}, CASTER_HAS_TWO_HANDED_WEAPON)`.
- Level / base-stat / MP / movement-type / night bonuses are `STAT_MODIFIER` with a modifier `conditionTree` of
  `CASTER_LEVEL{min}` / `CASTER_BASE_STAT{stat,min,max}` / `CASTER_MAX_MP{min}` /
  `CASTER_MOVEMENT_STATE{movementStates}` / `WORLD_IS_NIGHT`.
- Element defence / attack handlers map to the existing `<ELEMENT>_RES` / `<ELEMENT>_POWER`; elemental-spirit
  handlers map to `ELEMENTAL_SPIRIT_<TYPE>_POWER` / `_RES`.
