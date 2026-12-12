# gd-sync enchant registry contract

Planned for api 0.160.0 / gd-sync 0.21.0 (not released). This file is the living, build-agnostic contract of the
enchant registry on the gd-sync stream: the entities `enchantscroll` and `enchantsupportitem`, and the rule that gives
an item template its enchant item subtype. It is kept in sync with the DTOs in `kafka.sync.gd.enchant` and with the
enums `domain.item.ItemType`, `domain.item.EtcItemType`, `domain.item.EnchantScrollType` and
`domain.item.EnchantFailureOutcome` in the same commit: any change to one updates the other. The module mechanics
(burst protocol, readiness, `null` vs empty snapshot) are in [`spec.md`](spec.md); the naming rules N1-N10 of
[`skill-contract.md`](skill-contract.md) apply here unchanged.

Counterparts: platform storage and consumer — the `enchant` module of `nx-gamedata`, `nx-gamedata/docs/specs/034-enchant-registry.md` (issue
[l2nx/nx-gamedata#87](https://github.com/l2nx/nx-gamedata/issues/87)); the scroll and support item picker of the app —
`nx-gameservers/docs/specs/088-item-enchant.md` §13; the enchant attempt itself —
[`../009-commands/enchant-item.md`](../009-commands/enchant-item.md). Related:
[l2nx/nx-gameservers#141](https://github.com/l2nx/nx-gameservers/issues/141).

## Summary

The host's engine keeps a registry of what it accepts in the enchant window: the enchant scrolls and the enchant
support items, each with the item type and grade it enchants, the enchant levels it accepts and, for a scroll, its type
and failure outcome. The host publishes that registry as two gd-sync entities (§1, §3), one record per registry item,
with the usual snapshot semantics: `null` while the host is not ready, an empty collection for a server with no
registry items of that kind.

The same registry decides the item subtype of an item template (`ItemTemplate.etcItemType`, the `item-subtype` of the
glossary): an item is an enchant scroll or an enchant support item on this server exactly when it is in the registry,
and its subtype comes from one mapping, `etcItemType()` of its registry record (§4). The host builds the registry
object once; its registry providers and its item-template provider both read it, so the two entities cannot disagree.
An item the engine types as enchant material but does not accept in the enchant window is demoted (§4.2). The failure
path is per record: a record the constructor rejects is skipped with a log line, the rest of the snapshot is sent
(§5).

```mermaid
flowchart TB
    R[host engine enchant registry] --> O[one host registry object]
    O --> SP[EnchantScrollProvider: EnchantScroll records]
    O --> SU[EnchantSupportItemProvider: EnchantSupportItem records]
    O --> IT[ItemTemplateProvider: etcItemType from the record's etcItemType]
    SP --> G[gd sync topic]
    SU --> G
    IT --> G
    G --> P[nx-gamedata: registry tables and item template subType]
```

## Problem

The gamedata catalog, the wiki and the app's enchant screen must show an item's real game function on the server. The
item subtype a host sent for enchant material came from the engine's datapack item type, which disagrees with what the
engine accepts in the enchant window: blessed scrolls typed as regular ones, regular scrolls typed as ancient crystals,
blessed or plain scrolls, registry scrolls typed `NONE`, and hundreds of items outside the registry (other chronicles'
scrolls, event and premium copies, plain mistypes) typed as enchant scrolls or support items. A consumer cannot pick
"the scrolls this server accepts" from the subtype, and the registry data itself (target, grade, levels, failure
outcome) did not reach the platform at all.

## 1. Entities

| `entityName`         | pk                                  | payload              | provider                     |
| -------------------- | ----------------------------------- | -------------------- | ---------------------------- |
| `enchantscroll`      | `EnchantScroll.itemTemplateId`      | `EnchantScroll`      | `EnchantScrollProvider`      |
| `enchantsupportitem` | `EnchantSupportItem.itemTemplateId` | `EnchantSupportItem` | `EnchantSupportItemProvider` |

Two entities, so `SNAPSHOT_COMPLETE` + `count` and the stale-row delete by `syncId` work per kind. A record exists for
every item the engine's enchant registry holds in that role and only for those: membership is the rule "this item is
an enchant scroll / enchant support item here". Each provider returns `null` until the host has loaded its registry and
an empty collection only when the registry holds no item of that kind (it then wipes the entity on the platform,
[`spec.md`](spec.md) §2). Both are optional: a host without them registers none, and its item templates carry no
enchant subtype (§4.3).

## 2. Packages

Prefix `app.l2nx.gs.adapter.api.`:

| package                 | types                                                                                                    |
| ----------------------- | -------------------------------------------------------------------------------------------------------- |
| `kafka.sync.gd.enchant` | `EnchantScroll`, `EnchantSupportItem`                                                                    |
| `domain.item`           | `ItemType` (renamed from `ItemClass`), `EtcItemType` (four new constants, §4.1)                          |
| `domain.item`           | `EnchantScrollType`, `EnchantFailureOutcome` (moved from `kafka.commands.item.enchant.model`, unchanged) |
| `spi.provider`          | the two providers of §1                                                                                  |

`kafka.sync.gd.enchant` is one catalog of two single-DTO entities and stays flat, as `kafka.sync.gd.fishing`
([`../034-api-package-layout.md`](../034-api-package-layout.md), the entity DTO rule). `EnchantScrollType` and
`EnchantFailureOutcome` are now shared by a command result and a gd DTO, so they move to the shared vocabulary package
`domain.item`, as `CharacterLockType` moved to `domain.character` when a DTO and a command shared it (034 R6). The move
is source- and binary-breaking for code that imports them and changes nothing on the wire.

## 3. DTOs

Hand-written immutable classes with a `Builder` and `toBuilder()`, as `LifeStone` (Java 8). A DTO that breaks a rule of
its table is not built: the constructor throws `IllegalArgumentException`, so a provider never emits it.

### 3.1 `EnchantScroll`

| field                   | type                    | null     | validation                                              | semantics                                                                                                             |
| ----------------------- | ----------------------- | -------- | ------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------- |
| `itemTemplateId`        | `int`                   | non-null | `> 0`                                                   | the scroll's item template; the scroll has no id of its own                                                           |
| `targetItemType`        | `ItemType`              | non-null | `WEAPON` or `ARMOR`                                     | the item type the scroll enchants; jewelry is `ARMOR` (§3.3)                                                          |
| `type`                  | `EnchantScrollType`     | non-null |                                                         | `REGULAR`, `BLESSED`, `SAFE` or `CURSED` (a success lowers the enchant level by one), as the enchant commands report it |
| `failureOutcome`        | `EnchantFailureOutcome` | non-null |                                                         | what a failed attempt with this scroll does to the item: `DESTROY`, `RESET`, `DECREASE`, `RETAIN`                     |
| `decreaseSteps`         | `Integer`               | nullable | `> 0`; present exactly when `failureOutcome = DECREASE` | how many enchant levels a failure takes off                                                                           |
| `targetGrade`           | `ItemGrade`             | non-null | main grade only                                         | the grade family the scroll enchants (§3.4); `NONE` = ungraded items only |
| `minEnchantLevel`       | `int`                   | non-null | `>= 0`                                                  | the lowest current enchant level of a target the scroll accepts, inclusive                                            |
| `maxEnchantLevel`       | `Integer`               | nullable | `>= minEnchantLevel`                                    | the highest current enchant level of a target the scroll accepts, inclusive; `null` = no cap                          |
| `stepMin`               | `int`                   | non-null | `>= 1`                                                  | the fewest enchant levels a success adds                                                                              |
| `stepMax`               | `int`                   | non-null | `>= stepMin`                                            | the most enchant levels a success adds; above `1` for a scroll that adds several levels at once                       |
| `targetItemTemplateIds` | `List<Integer>`         | non-null | each `> 0`, no repeats                                  | the only item templates the scroll accepts, on top of type and grade; empty = any item of the target type and grade   |

Derived, not a wire field: `EtcItemType etcItemType()` — `WEAPON` → `ENCHANT_SCROLL_WEAPON`, `ARMOR` →
`ENCHANT_SCROLL_ARMOR` (§4).

Not in the record, because the scroll alone does not decide them: the base success chance (it depends on the item and
its level) and the scroll's own chance bonus, and the level a `RESET` failure leaves (it depends on the server's
configuration and the item). `CheckEnchantItemCommand` reports the chance per target and `EnchantItemResult` the
level after a failure ([`../009-commands/enchant-item.md`](../009-commands/enchant-item.md)).

### 3.2 `EnchantSupportItem`

| field                    | type            | null     | validation             | semantics                                                                                                                                |
| ------------------------ | --------------- | -------- | ---------------------- | ---------------------------------------------------------------------------------------------------------------------------------------- |
| `itemTemplateId`         | `int`           | non-null | `> 0`                  | the support item's item template                                                                                                         |
| `targetItemType`         | `ItemType`      | non-null | `WEAPON` or `ARMOR`    | the item type it supports; jewelry is `ARMOR` (§3.3)                                                                                     |
| `targetGrade`            | `ItemGrade`     | non-null | main grade only        | the grade family it supports (§3.4); `NONE` = ungraded items only                                                                        |
| `minEnchantLevel`        | `int`           | non-null | `>= 0`                 | the lowest current enchant level of a target it is accepted with, inclusive                                                              |
| `maxEnchantLevel`        | `Integer`       | nullable | `>= minEnchantLevel`   | the highest current enchant level of a target it is accepted with, inclusive; `null` = no cap                                            |
| `baseChanceBonusPercent` | `double`        | non-null | `> 0`, finite          | percent of the scroll's base success chance it adds: the chance grows by `base * baseChanceBonusPercent / 100`, not by percentage points |
| `targetItemTemplateIds`  | `List<Integer>` | non-null | each `> 0`, no repeats | the only item templates it is accepted with, on top of type and grade; empty = any item of the target type and grade                     |

Derived, not a wire field: `EtcItemType etcItemType()` — `WEAPON` → `ENCHANT_SUPPORT_ITEM_WEAPON`, `ARMOR` →
`ENCHANT_SUPPORT_ITEM_ARMOR` (§4).

### 3.3 Target item type

`targetItemType` reuses `ItemType` (§4.4) and is restricted to `WEAPON` and `ARMOR`: an enchant registry enchants
equipment, and `ETC` is rejected. Jewelry is `ARMOR`, as in the client's split (jewelry sits in `armorgrp`) and in the
engines, which treat every non-weapon target alike.

### 3.4 Target grade and enchant levels

- **Grade family.** The engines always check the grade, and compare it by family: sub-grades of a main grade (`S80`,
  `S84` under `S`) match a scroll or support item of that main grade. `targetGrade` is therefore the main grade, a token
  of the `ItemTemplate.grade` vocabulary, and a consumer matches a target by the main grade of its own grade. `NONE`
  means the item enchants ungraded items only, never "any grade".
- **Levels are inclusive.** A target is accepted when `minEnchantLevel <= its current enchant level` and, with a cap,
  `its level <= maxEnchantLevel`. An engine that keeps an exclusive upper bound (the target must be strictly below it)
  sends that bound minus one.

## 4. Item subtype rule

### 4.1 Canonical enchant subtypes (`EtcItemType`, four new constants)

| constant                      | the item on this server                                           | replaces (removed, §6)                                                                   |
| ----------------------------- | ----------------------------------------------------------------- | ---------------------------------------------------------------------------------------- |
| `ENCHANT_SCROLL_WEAPON`       | an enchant scroll of the registry that enchants weapons           | `SCROLL_ENCHANT_WEAPON`, `BLESS_SCROLL_ENCHANT_WEAPON`, `ANCIENT_CRYSTAL_ENCHANT_WEAPON` |
| `ENCHANT_SCROLL_ARMOR`        | an enchant scroll of the registry that enchants armor and jewelry | `SCROLL_ENCHANT_ARMOR`, `BLESS_SCROLL_ENCHANT_ARMOR`, `ANCIENT_CRYSTAL_ENCHANT_ARMOR`    |
| `ENCHANT_SUPPORT_ITEM_WEAPON` | an enchant support item of the registry for weapons               | `SCROLL_INC_ENCHANT_PROP_WEAPON`                                                         |
| `ENCHANT_SUPPORT_ITEM_ARMOR`  | an enchant support item of the registry for armor and jewelry     | `SCROLL_INC_ENCHANT_PROP_ARMOR`                                                          |

The scroll type (`REGULAR` / `BLESSED` / `SAFE` / `CURSED`) lives only in the registry record (`EnchantScroll.type`), never in the
subtype. Attribute stones are not enchant registry items: their subtype `ATTRIBUTE_STONE` comes from their own registry ([`attribute-stone-contract.md`](attribute-stone-contract.md) §4).

The four constants are glossary-named (`item-subtype`); the other `EtcItemType` constants are still engine tokens and are
canonized value by value when a change touches them.

### 4.2 One mapping

- **The `ENCHANT_*` subtype of an item template comes only from `etcItemType()` of its registry record.** The host's
  item-template provider looks the template up in the same registry object its two registry providers read and, on a
  hit, sends that record's `etcItemType()`. It never computes an `ENCHANT_*` value itself, so the registry and the item
  template cannot diverge, and gd-sync needs no cross-entity check.
- **Demotion.** An item the engine types as enchant material but the registry does not hold is not enchant material on
  this server: an engine scroll token (regular, blessed or ancient crystal enchant scroll) becomes `SCROLL`, an engine
  support token (enchant chance increase) becomes `NONE`.
- A registry item whose engine item type was something else (`NONE`, a plain scroll) gets its `ENCHANT_*` value all the
  same: the registry decides.

### 4.3 A host without the registry providers

Sends no `ENCHANT_*` subtype and demotes every engine enchant token by §4.2: without a registry nothing tells which
items the enchant window accepts.

### 4.4 `ItemType` (`domain.item`, renamed from `ItemClass`)

`ItemTemplate.type`, the `item-type` of the glossary: a closed list `WEAPON` / `ARMOR` / `ETC`, the client's split into
`weapongrp` / `armorgrp` / `etcitemgrp`. It decides the item's data file, whether it can be equipped and which subtype
list applies (`weaponType`, `armorType`, `etcItemType`). The constants are unchanged; only the enum name changes, which
is not on the wire. `type` / `etcItemType` on `ItemTemplate` are the `item-type` / `item-subtype` pair.

## 5. Host guidance

- **One registry object.** Build it once from the engine's enchant registry after the datapack load; the two registry
  providers and the item-template provider read the same instance. A datapack reload rebuilds it before the host calls
  `NxGameData.publishSnapshot()`, so an in-game reload of the enchant registry republishes the gd catalog.
- **Failure outcome.** Fill `failureOutcome` and `decreaseSteps` with the same mapping the host's
  enchant command uses for `CheckEnchantItemResult.failureOutcome`, so the catalog and the command never disagree.
- **Levels and no cap.** Send the inclusive bounds of §3.4; an engine sentinel for "no maximum" (a very large maximum
  level, or `0`) is sent as `maxEnchantLevel = null`.
- **Grades.** `targetGrade` is the main-grade token the host sends in `ItemTemplate.grade` for the grade family the
  engine checks; the engine's default (ungraded items only) is `NONE`.
- **Decrease.** `decreaseSteps` is the number of levels the engine takes off on a `DECREASE` failure (its own default
  when the scroll sets none).
- **Isolate per-record failures.** Build each record on its own, catch the constructor's `IllegalArgumentException`,
  log the item template id with the reason and skip the record; a `snapshot()` that throws aborts the whole burst of
  the entity. A skipped record's item template falls back to the demotion of §4.2.
- **Not ready.** Each provider returns `null` until the registry is loaded ([`spec.md`](spec.md) §2).

## 6. Compatibility and rollout

- api 0.160.0 adds the two entities, DTOs and providers and the four `EtcItemType` constants. gd-sync 0.21.0 registers
  the two descriptors; an older gd-sync ignores the providers.
- **`ItemClass` → `ItemType`, `EnchantScrollType` / `EnchantFailureOutcome` → `domain.item`:** source- and
  binary-breaking, wire unchanged (package and class names are not on the wire). One release, no straddle, as
  [`../034-api-package-layout.md`](../034-api-package-layout.md) › Compatibility.
- **Breaking (wire): the eight old enchant constants of `EtcItemType` are removed in the same release**, with no
  `@Deprecated` copy (root `CLAUDE.md` › «Breaking wire changes»): `SCROLL_ENCHANT_WEAPON`, `SCROLL_ENCHANT_ARMOR`,
  `BLESS_SCROLL_ENCHANT_WEAPON`, `BLESS_SCROLL_ENCHANT_ARMOR`, `ANCIENT_CRYSTAL_ENCHANT_WEAPON`,
  `ANCIENT_CRYSTAL_ENCHANT_ARMOR`, `SCROLL_INC_ENCHANT_PROP_WEAPON`, `SCROLL_INC_ENCHANT_PROP_ARMOR`. A host switches
  in one release and sends only the canonical values from then on. The straddle is the platform's: until every game
  server of every tenant runs a host with the new adapter, the gd consumer reads an old token that the api enum reads as
  `null` with its own legacy mapping in the consumer slice (the raw token from the payload, stored as is), marked
  `TODO: drop once ...` with a backlog item naming that gate. No data migration: the next burst of each host rewrites
  the stored subtype.
- Order: adapter (api + gd-sync, migration note in `docs/public/{en,ru}/migration.md`) → platform readers of the new
  values and the consumer of the two entities, with their entity names routed → hosts. A consumer must route the two
  entity names before a host sends them; an unknown `entityName` is skipped by the platform consumer.

## Decisions

- **A separate enchant registry on the gd stream** (owner, 2026-12-11): two entities with their own records. Rejected:
  marker fields on `ItemTemplate` (target, grade, levels and failure outcome are registry data, not properties of the
  template); deriving membership from the item's use handler (it is set on many non-registry items, and support items
  have none).
- **The host fixes the subtype, not the datapack and not the platform** (owner, 2026-12-11). Rejected: fixing the
  datapack item types (needs each tenant's datapack owners, and other tenants stay wrong); deriving the subtype on the
  platform (a consumer compensating for the producer).
- **One mapping code: the registry record maps itself** (§4.2; owner, 2026-12-11). Rejected: two independent mappings
  (registry provider and item-template provider) with a cross-entity consistency check in gd-sync (the check exists
  only because of the second mapping).
- **Four canonical subtypes, the scroll type stays in the registry** (§4.1; owner, 2026-12-11). Rejected: the scroll
  type in the subtype (`ENCHANT_SCROLL_WEAPON_BLESSED`, ...): the same fact in two places.
- **Demotion of non-registry enchant material** (§4.2; owner, 2026-12-11): the catalog and the wiki show the item's real
  function on the server. Rejected: keeping the engine's enchant token for items the enchant window refuses.
- **`ItemClass` renamed `ItemType`, values unchanged** (§4.4; owner, 2026-12-11): the glossary pair `item-type` /
  `item-subtype` matches the DTO fields `type` / `etcItemType`. Rejected: renaming `ETC` (breaking on the wire, no
  gain).
- **`targetItemType` reuses `ItemType` restricted to `WEAPON` / `ARMOR`** (§3.3; owner, 2026-12-11). Rejected: a
  separate enchant target enum (a second vocabulary for the same split); a jewelry value (the client and the engines do
  not split it from armor).
- **No base success chance in the registry** (§3.1; owner, 2026-12-11): it depends on the item and its level and comes
  from `CheckEnchantItemCommand`; the scroll's own chance bonus goes with it. Rejected: a chance table per scroll (a
  copy of the engine rule that drifts).
- **No reset level in the registry** (§3.1; owner, 2026-12-11, after the code check): the level a `RESET` failure leaves
  depends on the server's configuration and the item, not the scroll; `EnchantItemResult` reports it. Was: a
  `resetEnchantLevel` field in the first draft.
- **`targetGrade` required, matched by grade family; levels inclusive on the wire** (§3.4; owner, 2026-12-11, after the
  code check): the engines always check the grade (ungraded by default) and compare by family, and an inclusive bound
  reads the same on every build. Was: a nullable grade meaning "any" and an exclusive maximum in the first draft.
- **`baseChanceBonusPercent`, a percent of the base chance** (§3.2; owner, 2026-12-11, after the code check): the
  engines scale the base chance by it. Was: `successBonusPercent` as percentage points in the first draft.
- **`targetGrade` is the typed `ItemGrade`**, as `FishingRod.shotGrade`: a closed list is an enum on the wire. It
  serializes to the same token as `ItemTemplate.grade`, so a consumer still joins scroll and item by equality.
  Rejected: a `String` like `ItemTemplate.grade` (that field is untyped for history, not by design; a typo would pass).
- **The eight old constants are removed in the release that adds the canonical ones; the straddle is the platform's**
  (§6; owner, 2026-12-11, after the code check): root `CLAUDE.md` › «Breaking wire changes». Was: keeping them
  `@Deprecated` in the api until every host switched (first draft). Rejected: that copy, because a deprecated member
  invites new code to keep using it.
- **`EnchantScrollType` and `EnchantFailureOutcome` move to `domain.item`** (§2; the package rule of [spec 034](../034-api-package-layout.md), canon):
  a vocabulary shared by a command and a gd DTO is a domain vocabulary. Rejected: a gd DTO importing from a command
  package.

## Out of scope

- A read API of the registry and a wiki page of enchant scrolls: platform side, no screen uses them yet; deferred in
  `nx-gamedata/docs/TODO.md`.
- Canonizing the other `EtcItemType` constants: [#87](https://github.com/l2nx/nx-gs-adapter/issues/87); they are canonized when a change touches them.
- Attribute stones ([`attribute-stone-contract.md`](attribute-stone-contract.md)) and the base success chance (§3.1).
- Target applicability per item instance: it stays `CheckEnchantItemCommand`; the registry tells which items are
  scrolls and support items and what they enchant in general, not whether a given item can be enchanted now.

## Open questions

None.
