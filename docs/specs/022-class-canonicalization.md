# Class / race / type canonicalization

> Owner: @n1rmata

- Date: 2026-06-13
- Issues: [l2nx/nx-gs-adapter#74](https://github.com/l2nx/nx-gs-adapter/issues/74) (classes of every chronicle),
  [l2nx/nx-gs-adapter#76](https://github.com/l2nx/nx-gs-adapter/issues/76) (contract slice), epic
  [l2nx/nx-platform#90](https://github.com/l2nx/nx-platform/issues/90).
- Counterparts: `nx-gamedata/docs/specs/031-classes.md` (`gd_class_templates`, `gd_class_names`,
  `gd_skill_classes`), `nx-gameservers/docs/specs/009-characters.md` (class roster),
  `nx-wiki/docs/specs/014-classes-page-design.md` and
  `nx-wiki/docs/specs/044-class-tree-inspector-root-design.md` (class tree), host integration (class id mapping).
- Delivery of the every-chronicle model: [`044`](044-chronicle-agnostic-contract-delivery.md) (one-time).

## Summary

The playable-class vocabulary of `nx-gs-adapter-api` is a set of closed enums with no numeric ids and no display text.
`CharacterClass` names a profession by its client name, once for every chronicle (Interlude, HighFive, Classic, Main
with Ertheia and Awakening, Essence); race, sex and tier are separate fields, so one token can stand on several tiers
or races (§2). `CharacterClassTier` is the depth in the profession tree, `CharacterRace` the race,
`CharacterClassType` fighter or mystic. A node of the profession tree travels as one value object, `CharacterClassRef`
(`clazz` + `tier`), in every record that names a character's class (§2.4). A host maps its engine's numeric class id to
a `CharacterClassRef`; the numeric id never crosses the wire, because it differs even between builds of one chronicle
(§3).

The gd entity `classtemplate` is one node of the profession tree, keyed by its `CharacterClassRef` + race and pointing
at its parent by a `CharacterClassRef` (§4). Display names and translations live on the platform, keyed by the token (§5). The failure
path: a playable class the host cannot map is a contract gap; the host logs a WARN and the fix is a new constant, never
a `null` token.

## 1. Principle

- `nx-gs-adapter-api` carries closed canonical enums only: no numeric source ids, no display strings, no localization.
- The source-id → token translation is a host detail and lives in the host provider.
- Display names (EN) and translations are platform data in nx-gamedata, keyed by the token.

## 2. Model

| Enum                 | Values                                                                               | Package                  |
| -------------------- | ------------------------------------------------------------------------------------ | ------------------------ |
| `CharacterClass`     | 189 professions of every chronicle (below)                                           | `domain.character.clazz` |
| `CharacterClassTier` | `BASE`, `FIRST`, `SECOND`, `THIRD`, `FOURTH`                                         | `domain.character.clazz` |
| `CharacterClassRef`  | value object `clazz` + `tier` (§2.4)                                                 | `domain.character.clazz` |
| `CharacterClassType` | `FIGHTER`, `MYSTIC`                                                                  | `domain.character.clazz` |
| `CharacterClassKind` | `MAIN`, `SUB` (slot, [`029`](029-character-class-state-sync.md))                     | `domain.character.clazz` |
| `CharacterRace`      | `HUMAN`, `ELF`, `DARK_ELF`, `ORC`, `DWARF`, `KAMAEL`, `ERTHEIA`, `SYLPH`, `HIGH_ELF` | `domain.character`       |
| `CharacterSex`       | unchanged                                                                            | `domain.character`       |

### 2.1 `CharacterClass`: token = profession by its client name

- **One closed enum of every chronicle.** 189 tokens: the 103 HighFive tokens plus 86 for Classic, Main (Ertheia,
  Awakening, Death Knight, Shine Maker, Warg, Samurai lines) and Essence. The 86 tokens with their client names and the
  chronicles that have them are listed in [`044`](044-chronicle-agnostic-contract-delivery.md) §3.1.
- **The token is the profession's name in the game client**, upper-snake. Race, sex and tier are not in the token: the
  tier travels with the token in `CharacterClassRef` (§2.4), race and sex are separate fields (`ClassTemplate.race`,
  `CharacterDisplayDbDto.race` / `.sex`).
- **One profession present in several chronicles is one token** (`DEATH_KNIGHT`, `SAMURAI`); one profession whose
  client name stays the same across tiers is one token with several tiers (`WARG`, `ELEMENT_WEAVER`).
- **Spelling follows the existing tokens**: `SOULBREAKER`, `SOULHOUND` (one word), `EVA_` without the apostrophe,
  `DOOMCRYER`, `SAYHAS_SEER`. A build that spells a profession differently (Classic / Essence `Warden` for `WARDER`,
  `Beserker` for `BERSERKER`) maps to the existing token.
- **The only exception to "token = client name" is `ESSENCE_ASSASSIN`**: the Essence Assassin line shares its client
  name with the HighFive `ASSASSIN`, the dark-elf second profession, which is a different profession.
- **The 103 HighFive tokens did not change.** The HighFive Kamael tokens that carry sex (`MALE_SOULBREAKER` /
  `FEMALE_SOULBREAKER`, `MALE_SOULHOUND` / `FEMALE_SOULHOUND`, `KAMAEL_MALE_SOLDIER` / `KAMAEL_FEMALE_SOLDIER`) stay
  next to the Classic / Essence `SOULBREAKER` / `SOULHOUND`: they are different client classes with their own names and
  skill trees, not one profession spelled twice.

### 2.2 `CharacterClassTier`

Depth of a class in the profession tree: `BASE`, `FIRST`, `SECOND`, `THIRD`, `FOURTH`. `FOURTH` is the stage past the
third profession: Main Awakening, Sigel Death Knight, Shine Maker, the fifth Warg stage. A tier never travels alone:
it is the `tier` of a `CharacterClassRef` (§2.4).

### 2.3 `CharacterRace`

Every playable race of every chronicle: the six HighFive races plus `ERTHEIA`, `SYLPH`, `HIGH_ELF`. A source race
outside the enum is `null`.

### 2.4 `CharacterClassRef`: a node of the profession tree

```
CharacterClassRef {
  CharacterClass     clazz;  // non-null
  CharacterClassTier tier;   // non-null
}
```

One value object names a node of the profession tree wherever a record carries a character's class, because the token
alone does not fix the node once one token spans several tiers. JSON shape: `{"clazz": "WARG", "tier": "SECOND"}`. Both
parts are required; a record that may lack a class has a nullable `CharacterClassRef`, never a ref with a `null` part.
Carriers (the field names stay, the type becomes `CharacterClassRef`):

| Record                        | Field(s)                                      | Spec                                                                               |
| ----------------------------- | --------------------------------------------- | ---------------------------------------------------------------------------------- |
| `CharacterDbDto`              | `classId` (active class), `baseClassId`       | [`029`](029-character-class-state-sync.md)                                         |
| `CharacterClassDbDto`         | `classId` (roster entry)                      | [`029`](029-character-class-state-sync.md)                                         |
| `CharacterRuntimeDto`         | `classId`                                     | [`029`](029-character-class-state-sync.md), [`006`](006-runtime-sync.md)           |
| `ChangeCharacterClassCommand` | `clazz`                                       | [`009-commands/change-character-class.md`](009-commands/change-character-class.md) |
| `ChangeCharacterClassResult`  | `previousClass`, `clazz`                      | [`009-commands/change-character-class.md`](009-commands/change-character-class.md) |
| gd `SkillLearn`               | `clazz` (nullable: a tree not keyed by class) | [`030`](030-gamedata-sync/skill-contract.md)                                       |
| gd `GearScoreContribution`    | `classIds` (list; nullable: every class)      | [`030`](030-gamedata-sync/skill-contract.md)                                       |
| `OlympiadMatchResultEvent`    | `clazz`, `opponentClazz`                      | [`015`](015-olympiad-events.md)                                                    |
| `HeroGrantedEvent`            | `clazz`                                       | [`015`](015-olympiad-events.md)                                                    |
| gd `ClassTemplate`            | `clazz` (identity with `race`), `parentClazz` | §4                                                                                 |

No separate tier field exists next to a token (`classTier`, `parentTier` of the first draft of this model): the ref
replaces them. The platform mirrors the shape in `CharacterClassShortDto` (nx-libs), the character class roster
(nx-gameservers) and `gd_skill_classes` (nx-gamedata). A field that names a profession rather than a node stays a
bare `CharacterClass` token: the skill condition parameter `characterClasses` of `CASTER_CLASS` / `TARGET_CLASS`
([`030`](030-gamedata-sync/skill-contract.md) §3.11) (Decisions).

## 3. Host mapping: numeric id → `CharacterClassRef`

Numeric class ids are build data: they differ even between builds of one chronicle (Warg is 247–250 on one build and
255–258 on another). The host (or a protocol adapter of the platform, for a headless producer) maps its
engine's id to a `CharacterClassRef` in one shared helper used by every provider that emits a class: the character
mapping (db-sync), the runtime mapping, the class template provider and the skill provider. A playable id with no
mapping is logged at WARN; the fix is a constant in `CharacterClass`.

## 4. `ClassTemplate` (gd entity `classtemplate`)

```
ClassTemplate {
  CharacterClassRef  clazz;        // the node (token + tier), non-null for a playable class
  CharacterRace      race;         // part of the identity where a branch differs by race, else null
  CharacterClassType type;         // FIGHTER / MYSTIC
  CharacterClassRef  parentClazz;  // the parent node, null for a base class
}
```

- **Identity is `clazz` (the ref) + race.** Race takes part only where a branch of one profession differs by race;
  elsewhere it is `null`. Platform storage keys `gd_class_templates` by `(tenant_id, server_id, clazz, tier, race)`.
- **The parent reference is the parent's `CharacterClassRef`**: a parent token alone is ambiguous when the profession
  spans several tiers.
- The gd-sync envelope `pk` follows the identity ([`030`](030-gamedata-sync/spec.md) §1.1); it stays diagnostic,
  consumers key by the payload.

## 5. Display names (platform)

The adapter sends no names. nx-gamedata keeps a global seeded table `gd_class_names(clazz PK, name JSONB)` with a
`LocalizedText` per token (EN seeded from client data, other languages merged later); nx-wiki joins
`gd_class_templates.clazz → gd_class_names.clazz` and returns `LocalizedText`. The 86 new tokens get their `en` names
from client data in the delivery of [`044`](044-chronicle-agnostic-contract-delivery.md).

## Decisions

- **Token = profession by client name; race, sex and tier separate** (owner, 2026-12-01..02,
  [#74](https://github.com/l2nx/nx-gs-adapter/issues/74)): later chronicles reuse one client name across tiers and
  races (reconstructed, unconfirmed). It replaces "canonical Salvation/HighFive class set", which fit one line only.
- **`ESSENCE_ASSASSIN` is the one name-rule exception**: it collides with the HighFive `ASSASSIN`, a different
  profession.
- **Existing tokens stay** (owner, 2026-12-02): the canon was already chosen for them; a build that spells the same
  profession differently maps onto it.
- **Numeric ids stay off the wire** (first decision of this spec, 2026-06-13): `CharacterClass` lost `id` / `byId`;
  the mapping lives in the host because ids are build data.
- **One value object `CharacterClassRef` for a node of the profession tree** (owner, 2026-12-02, Q21): every record that
  names a character's class carries the ref (§2.4). Rejected: a tier field next to each token (the first draft:
  `classTier`, `tier`, `parentTier`) — every carrier repeated the pair, and the records that lacked one
  (`baseClassId`, `SkillLearn`, the olympiad events, the class-change command) stayed ambiguous.
- **Ref where the token names a node, bare token where it names a profession** (owner, 2026-12-02): Q21 covers the
  carriers that name a node of a character's profession tree; a skill condition (`CASTER_CLASS.characterClasses`)
  names professions, whatever tier the character holds them at, so it stays a list of bare `CharacterClass` tokens.
  Rejected: refs in conditions (a condition would have to list every tier of a profession).
- **HighFive Kamael tokens with sex stay apart from `SOULBREAKER` / `SOULHOUND`** (owner, Q8): they are different
  client classes with different names and skill trees. Rejected: one token with sex as a field (would change the fixed
  103 tokens and merge two skill trees).
- **Class template identity is `CharacterClassRef` + race, the parent a `CharacterClassRef`** (owner, 2026-12-02): it was
  the token alone (`(tenant_id, server_id, clazz)`), which no longer identifies a node once one token spans several
  tiers.
- **Class → skills join on the ref**, columns `clazz` + `tier` on both platform tables (`gd_class_templates`,
  `gd_skill_classes`); no numeric class id anywhere.
- **Display names on the platform**, global and seeded, not per tenant. Rejected: names on the wire (the client strings
  of a build are misspelled and per-language).

## Out of scope

- **Numeric class ids on the wire**: removed with `byId`; a consumer that needs the id of a build has no use for it
  across builds.
- **Per-tenant class renaming**: an override on top of the global seed, the same pattern as item and skill name
  overrides, only when asked.

## Open questions

None.
