# Stats — the `Stat` vocabulary

Counterpart: the stat canon of nx-l2, `nx-l2/docs/public/en/glossary-stats.md` (tokens of canonized stats, their
meaning, engine names and client labels). Consumers: `nx-gamedata` (gd-sync), `nx-wiki`.

## Summary

`app.l2nx.gs.adapter.api.domain.stat.Stat` is the one closed, build-agnostic stat vocabulary of the adapter. Every
stat value that crosses the wire is keyed by a `Stat` token: the numeric map of an item template (`ItemStats.stats`),
NPC template stats, skill characteristics and skill stat modifiers. Each host provider translates its engine's stat
names and weapon accessors into `Stat` at source and sends the raw token alongside where the DTO has one; every
downstream layer passes the token through unchanged. An engine stat with no `Stat` constant is dropped and logged
once (item map) or sent with `stat = null` and its raw token (stat modifier), so the vocabulary stays closed.

```mermaid
flowchart TB
    engine[engine stats and weapon accessors] --> host[host provider: engine token to Stat]
    host --> wire[gd-sync DTOs keyed by Stat]
    wire --> gamedata[nx-gamedata]
    gamedata --> wiki[nx-wiki and frontends]
```

Naming of a token follows the stat canon (§1); `_RES` orientation (§2); where a stat applies (§3); every token (§4).

## 1. Naming

- A token is `UPPER_SNAKE`. A stat canonized in nx-l2 (`glossary-stats.md`) takes its canonical token; a new
  constant of a canonized family follows the family (normal attack is `P_ATK_*`: `P_ATK_SPD`, `P_ATK_RANGE`,
  `P_ATK_RADIUS`, `P_ATK_ANGLE`, `P_ATK_DIRECTION`).
- A template parameter and the stat function that changes it are one stat with one token: the weapon
  `getBaseAttackRange()` and the stat function on the attack range are both `P_ATK_RANGE`.
- A constant is a general L2 concept present in HighFive or Essence; build customs stay raw (`statRaw`).

## 2. `_RES` orientation

On the wire every `_RES` stat means "higher = more resistant". An engine stat oriented the
other way (vulnerability-style stats, crit-defence stats, cancel/debuff/damage-zone vulnerability, resist-abnormal
percent stats) maps to `_RES` only through an exact inversion done by the host:

- `ADD x` and `SUBTRACT x` swap (value untouched);
- `PERCENT x` becomes `PERCENT -x` (exact: percents of one stat are summed linearly);
- `MULTIPLY`, `DIVIDE`, `SET`, `BASE_MULTIPLY` on such a stat give `stat = null`, `statRaw` kept.

Stats already "higher = more resistant" in the engine (element resistances, trait defences, magic success
resistance, abnormal resistances, real-damage resistance, shot resistances) map as is. Each group in §4 states the
orientation.

## 3. Where a stat applies

- **One token for every entity.** A stat the character, an NPC, an item and a skill modifier share (`P_ATK`, `MAX_HP`)
  is one constant; [`tokens.md`](tokens.md) groups the shared stats first and keeps entity-only stats in their own
  blocks. Character stats reuse these tokens when they reach the wire.
- **Item template** — `ItemStats.stats` (`Map<String, Double>`): stat-function bonuses and weapon mechanics alike in
  one map; `magicWeapon` stays a boolean beside it. `stats == null` for an item without a stat profile. A weapon
  mechanic the weapon lacks is absent, never `0`.
- **NPC template** — the stats map of `NpcTemplate`.
- **Skill** — characteristics of `SkillBasicProperty` and `StatModifier.stat` of skill and option stat modifiers
  (`030-gamedata-sync/skill-contract.md` §2.6); an engine stat outside `Stat` is `stat = null` with `statRaw` kept.

## 4. Tokens

Every token with its meaning and orientation, shared stats first: [`tokens.md`](tokens.md). A new constant lands there in the same
commit as the enum.

## Decisions

- **Canonicalization at source** — the host provider maps engine tokens; the enum and the wire carry no
  build-specific mapping. Rejected: mapping on the platform (every consumer would learn every engine).
- **One vocabulary for items, NPCs and skills** — the enum started as item-only `ItemStat` and was widened. Rejected:
  a vocabulary per entity (one stat would carry several tokens).
- **Tokens follow the nx-l2 stat canon**, the normal-attack family is `P_ATK_*` even without a magic pair (owner,
  2026-11-30). Was: short community shorthand (`ATK_SPD`, `ATK_RANGE`, `ATK_ANGLE`); changed so the family reads
  together with `P_ATK` and the platform has one token per stat.
- **Weapon mechanics live in the item map** (`SOULSHOT_COUNT`, `MP_CONSUME`, `RANDOM_DAMAGE`, `P_ATK_RANGE`,
  reduced shot / MP consumption). Rejected: a typed weapon block (a second home for weapon numbers).
- **Reduced shot / MP consumption are four tokens**, a count and a chance per pair (owner, 2026-11-26). Rejected:
  one composite token (the map holds one `Double` per key).
- **Unmapped item stat functions are dropped and logged once** — the map stays closed.

## Out of scope

- Labels of the tokens: the stat canon of nx-l2 holds the ru/en client labels, consumers render them.
- `FAN_START_ANGLE` / `FAN_RADIUS` / `FAN_ANGLE` are the area geometry of a skill, not weapon parameters; the weapon
  attack area is `P_ATK_RADIUS` / `P_ATK_ANGLE` / `P_ATK_DIRECTION`.

## Open questions

- Casting family (`CAST_SPD`, `CAST_RANGE`, `STATIC_CAST_SPD`) and `STATIC_ATK_SPD`: not canonized yet.
