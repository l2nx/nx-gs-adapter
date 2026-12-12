# gd-sync attribute stone registry contract

Planned for the api / gd-sync release with item attribute enchant (not released). This file is the living,
build-agnostic contract of the attribute stone registry on the gd-sync stream: the entity `attributestone` and the rule
that gives an item template the subtype `ATTRIBUTE_STONE`. It is kept in sync with the DTO in
`kafka.sync.gd.attribute` and with the enums `domain.Attribute`, `domain.item.AttributeStoneType` and
`domain.item.EtcItemType` in the same commit. The module mechanics (burst protocol, readiness, `null` vs empty
snapshot) are in [`spec.md`](spec.md); the naming rules N1-N10 of [`skill-contract.md`](skill-contract.md) apply. The
pattern is the enchant registry ([`enchant-contract.md`](enchant-contract.md)).

Counterparts: platform storage and the stone picker (`GET /items?sub-type=ATTRIBUTE_STONE`) —
`nx-gamedata/docs/specs/035-attribute-stone-registry.md`; the attribute enchant itself —
[`../009-commands/enchant-item-attribute.md`](../009-commands/enchant-item-attribute.md). Issue:
[l2nx/nx-gameservers#302](https://github.com/l2nx/nx-gameservers/issues/302).

## Summary

The host's engine keeps a table of the items it accepts as attribute stones, each with the attribute it carries and its
stone type. The host publishes that table as one gd-sync entity, one record per stone item template, with the usual
snapshot semantics: `null` while the host is not ready, an empty collection for a server without attribute stones. The
same table decides the item subtype `ATTRIBUTE_STONE` of an item template (§4), so the registry and the catalog cannot
disagree. Applicability and caps per item are not registry data: `CheckEnchantItemAttributeCommand` answers them.

```mermaid
flowchart TB
    R[host engine attribute stone table] --> O[one host registry object]
    O --> SP[AttributeStoneProvider: AttributeStone records]
    O --> IT[ItemTemplateProvider: etcItemType ATTRIBUTE_STONE]
    SP --> G[gd sync topic]
    IT --> G
    G --> P[nx-gamedata: registry table and item template subType]
```

## 1. Entity

| `entityName`     | pk                              | payload          | provider                 |
| ---------------- | ------------------------------- | ---------------- | ------------------------ |
| `attributestone` | `AttributeStone.itemTemplateId` | `AttributeStone` | `AttributeStoneProvider` |

A record exists for every item the engine's attribute stone table holds and only for those. The provider returns
`null` until the host has loaded the table and an empty collection only when it holds no stone (it then wipes the
entity on the platform, [`spec.md`](spec.md) §2). The provider is optional: a host without it registers none, and its
item templates carry no `ATTRIBUTE_STONE` subtype (§4.3).

## 2. Packages

Prefix `app.l2nx.gs.adapter.api.`:

| package                   | types                                                                         |
| ------------------------- | ----------------------------------------------------------------------------- |
| `kafka.sync.gd.attribute` | `AttributeStone`                                                              |
| `domain.item`             | `AttributeStoneType` (renamed from `AttributeItemType`), `EtcItemType` (§4.1) |
| `spi.provider`            | `AttributeStoneProvider`                                                      |

## 3. DTO `AttributeStone`

Hand-written immutable class with a `Builder` and `toBuilder()`, as `EnchantScroll` (Java 8). A record that breaks a
rule is not built: the constructor throws `IllegalArgumentException`.

| field            | type                 | null     | validation | semantics                                                                                                  |
| ---------------- | -------------------- | -------- | ---------- | ---------------------------------------------------------------------------------------------------------- |
| `itemTemplateId` | `int`                | non-null | `> 0`      | the stone's item template                                                                                  |
| `attribute`      | `Attribute`          | non-null |            | the attribute the stone carries: the one it adds to a weapon; an armor receives its opposite (engine rule) |
| `type`           | `AttributeStoneType` | non-null |            | the stone type, the cap tier of `gamesettings.attribute.limits`                                            |

Derived, not a wire field: `EtcItemType etcItemType()` — always `ATTRIBUTE_STONE` (§4).

Not in the record: the caps (per grade, item and server configuration: `gamesettings.attribute.limits` and
`CheckEnchantItemAttributeCommand`), the chance (per character), the items it fits (per instance: the check command).

## 4. Item subtype rule

### 4.1 The attribute subtypes of `EtcItemType`

| constant                | the item on this server                                    | replaces (removed, §6) |
| ----------------------- | ---------------------------------------------------------- | ---------------------- |
| `ATTRIBUTE_STONE`       | an item of the attribute stone registry                    | `SCROLL_ENCHANT_ATTR`  |
| `ATTRIBUTE_CHANGE_ITEM` | an item that changes the attribute of an item (no registry) | `CHANGE_ATTR`          |

Glossary-named (`item-subtype`; terms `attribute-stone`, `attribute-change-item`). `ATTRIBUTE_CHANGE_ITEM` is a value
rename only: the host maps the engine's attribute change token to it as it mapped it to `CHANGE_ATTR`; it has no
registry and no command.

An attribute stone's item template is `type` (`item-type`) = `ETC` and `etcItemType` (`item-subtype`) =
`ATTRIBUTE_STONE` exactly when its template has an `attributestone` record: the same invariant as the enchant scrolls
([`enchant-contract.md`](enchant-contract.md) §4).

### 4.2 One mapping

- The subtype `ATTRIBUTE_STONE` of an item template comes only from `etcItemType()` of its registry record: the
  host's item-template provider looks the template up in the same registry object the `attributestone` provider reads.
- **Fallback.** An item the engine types as an attribute stone but the table does not hold is not one on this server:
  it becomes `NONE` (owner, 2026-12-12, Q10). These are mostly ores of other chronicles, fragments and practice items
  the engine never accepts in the attribute window; they are not scrolls either, so not `SCROLL`.
- A registry item whose engine item type was something else gets `ATTRIBUTE_STONE` all the same: the registry decides.

### 4.3 A host without the provider

Sends no `ATTRIBUTE_STONE`: every engine attribute stone token falls back to `NONE` by §4.2.

## 5. Host guidance

- **One registry object**, built after the datapack load from the engine's stone table (custom stone tables included);
  a reload rebuilds it before `NxGameData.publishSnapshot()`.
- **Stone type.** Map the engine's stone kind into `AttributeStoneType` with the same mapping the host uses for
  `gamesettings.attribute.limits`, so the registry and the settings never disagree.
- **Isolate per-record failures:** catch the constructor's `IllegalArgumentException`, log the template id and skip
  the record; the skipped template falls back to `NONE` by §4.2.
- **Not ready:** `null` until the table is loaded.

## 6. Compatibility and rollout

- The api release adds the entity, DTO and provider; gd-sync registers the descriptor;
  an older gd-sync ignores the provider.
- **`AttributeItemType` → `AttributeStoneType`:** source- and binary-breaking, wire unchanged (all seven values
  unchanged).
- **Breaking (wire): `SCROLL_ENCHANT_ATTR` → `ATTRIBUTE_STONE` and `CHANGE_ATTR` → `ATTRIBUTE_CHANGE_ITEM` in
  `EtcItemType`, the old constants removed in the same release**, no `@Deprecated` copy (root `CLAUDE.md` › «Breaking
  wire changes»), as the enchant subtypes were ([`enchant-contract.md`](enchant-contract.md) §6). The host carries no
  straddle: it switches in one release and sends only the new values from then on. The straddle is the platform's:
  until every game server of every tenant runs a host on the new adapter, the gd consumer and its readers read the old
  tokens with their own legacy mapping in the consumer slice, marked `TODO: drop once ...`, until the gate
  [l2nx/nx-gamedata#89](https://github.com/l2nx/nx-gamedata/issues/89). Stored `etc_item_type` values with the old
  tokens get no data migration: the next snapshot of each host rewrites them.
- Order: adapter (api + gd-sync, migration note in `docs/public/{en,ru}/migration.md`) → platform reader of the new
  value and the consumer of `attributestone` → hosts.

## Decisions

- **A registry of its own, the enchant registry pattern** (owner, 2026-12-12, A8): `SCROLL_ENCHANT_ATTR` was left out
  of the enchant registry on purpose; attribute stones get their record "item template → attribute + stone type".
  Rejected: marker fields on `ItemTemplate`; folding stones into the enchant registry (different data, different
  command).
- **No caps or applicability in the registry** (A8): they depend on the item, its grade and the server configuration;
  the check command answers them. Rejected: a cap table per stone (a copy of the engine rule).
- **`type` reuses the settings vocabulary, all seven values** (owner, 2026-12-12, Q6, Q8). Rejected: a second enum
  for the same tiers.
- **Non-registry stones fall back to `NONE`** (owner, 2026-12-12, Q10): they are not scrolls. Rejected: `SCROLL` (the
  enchant registry's demotion, right there only because those items are scrolls).
- **`CHANGE_ATTR` renamed `ATTRIBUTE_CHANGE_ITEM` in the same release** (owner, 2026-12-12): one breaking window for
  both attribute subtypes. Rejected: leaving the engine token until a later change.
- **`ATTRIBUTE_STONE` replaces `SCROLL_ENCHANT_ATTR`, registry-decided** (this spec, by the enchant registry's §4 and
  the glossary rule that a touched closed value is canonized): the picker reads "the stones this server accepts".

## Out of scope

- A registry or command for attribute change items (`ATTRIBUTE_CHANGE_ITEM` is renamed only); life stones.
- A wiki page of attribute stones.

## Open questions

None.
