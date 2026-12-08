> Archived 2026-12-08: the common catalog `essence` export moved out of this public repository into the private `nx-gamedata` (module `tools/essence-export`, spec `nx-gamedata/docs/specs/033-essence-catalog-export.md`), because it decodes official client files; the module `nx-gs-mobius-essence` was removed. Issue: l2nx/nx-gamedata#82.

# Mobius Essence binding and common catalog export

> Owner: @n1rmataqq. Issues: [nx-gamedata#80](https://github.com/l2nx/nx-gamedata/issues/80) (first load),
> [nx-gs-adapter#81](https://github.com/l2nx/nx-gs-adapter/issues/81) (kit, automatic refresh).
> Counterpart: `nx-gamedata/docs/specs/032-gamedata-catalogs.md` §4, §7.

## Summary

Module `nx-gs-mobius-essence` binds the public L2J Mobius Essence 10.1 SamuraiCrow engine (protocol 542) to the
gd-sync SPI. It boots only the Mobius datapack parsers (no database, no network), maps their items and skills to the
adapter DTOs (`ItemTemplate`, `Skill` with `effectCategory`), fills names and skill descriptions from the DAT files of
the official client (icon names come from the datapack), and publishes one gd-sync snapshot per entity to
`platform.gd.sync` with header `Catalog-Slug: essence`. nx-gamedata writes it into the common catalog `essence`, which
every server with chronicle `ESSENCE` and no catalog of its own reads (§4 of the counterpart spec).

```mermaid
flowchart TB
    M[Mobius SamuraiCrow datapack] -->|SkillData, ItemData| P[MobiusSkillProvider, MobiusItemTemplateProvider]
    D[official client DAT, one directory per locale] -->|ClientDisplay| P
    P -->|Skill, ItemTemplate| E[EssenceCatalogExport]
    E -->|GameDataSnapshotPublisher + Catalog-Slug essence| K[platform.gd.sync]
    K --> G[nx-gamedata, common catalog essence]
```

Failure path: any send error, a datapack parse error or a display file that does not decode makes the export exit
non-zero. A snapshot whose `SNAPSHOT_COMPLETE` count does not match its receipts leaves the previous rows in place
(`COUNT_MISMATCH` in nx-gamedata), so a failed run never empties the catalog; a rerun with a new `syncId` replaces it.

## 1. Engine source

- Upstream `gitlab.com/MobiusDevelopment/L2J_Mobius`, folder `L2J_Mobius_Essence_10.1_SamuraiCrow`, pinned commit in
  `nx-gs-mobius-essence/gradle.properties` (`mobius.commit`). The build compiles its `java/` sources with a Java 27
  toolchain, from a local checkout named by Gradle property `mobiusEssenceDir`; the build fails when the checkout HEAD
  differs from `mobius.commit`. The effect and condition handlers under `dist/game/data/scripts` are compiled by
  Mobius' own `ScriptEngine` when the datapack boots, as on a game server.
- The module is included in the build only when `mobiusEssenceDir` is set and is never published: Mobius is GPLv3 and
  the module runs on the operator's machine only.

## 2. Mapping

- Same wire contract as every host: `030-gamedata-sync/spec.md` and `skill-contract.md`. The mapping is ported from the
  production host's providers to Mobius classes; vocabularies (effect handlers, stats, targets, conditions, skill
  types) map Mobius tokens to the api enums, an unknown token travels in its `*Raw` field. `ItemTemplate` has no `*Raw`
  fields for grade, equip slot and weapon / armor / etc type: an unmapped token there goes as `null` and is logged per
  snapshot (on the pinned datapack: 40 etc types, 1 equip slot), the raw shape is
  [#36](https://github.com/l2nx/nx-gs-adapter/issues/36).
- `effectCategory`: `null` for a passive skill (it shows no effect icon); otherwise first match: debuff → `DEBUFF`, triggered → `TRIGGERED`, dance or song → `SONG_DANCE`, toggle →
  `TOGGLE`, otherwise `BUFF`.
- Entities: `itemtemplate`, `skill`. Others (npc, recipes, sets) are not exported: nothing reads them for Essence yet.

## 3. Display

- Source: the official Lineage II Essence client, one language directory per locale (`system/eu` → `en`; a ru client
  later adds its own directory → `ru`). Package `client` reads it with its own reader, no third-party editor.
- Files: `L2GameDataName.dat` (item name table), `ItemName_ClassicAden-<lang>.dat`, `SkillName_ClassicAden-<lang>.dat`.
  The Essence client uses the ClassicAden data set: its ids and texts match the datapack (items 23458 of 25130, skill
  levels 69373 of 77645), the plain `ItemName-<lang>.dat` holds the other game line (7067 of 25130).
- Format `Lineage2Ver413`: a 28-byte UTF-16LE header, 128-byte RSA blocks (public client key, exponent `0x35`),
  a 20-byte trailer; the block payloads form a 4-byte inflated size and a zlib stream. A file that does not decrypt,
  inflate to its declared size or end at its `SafePackage` marker fails the load.
- Texts: `\n` escapes become line breaks, `%%` runs one `%`, blank and `none` become `null`. A skill description fills
  `$sN` from its own `;`-separated params; an empty description takes the text of the previous record in its chain
  (base level ← previous base level, enchant level ← previous enchant level of its route, first enchant level ← its
  base level) with its own params, or the supplier's params when its own are empty; `none` ends the chain.
- Merge: the client name when the client has the item (the skill at that level and sub-level), else the datapack name
  (`en` only); the skill level description from the client. Icons stay from the datapack. The ENGINE snapshot carries
  it (`ItemTemplate.name`, `SkillLevel.name/description`, the enchant route `node` included).
- `ItemTemplate` has no description and additional name fields yet: the client item description is read but not sent,
  the additional name is not read. Both join the wire, with item display rows written by the platform consumer, in
  [nx-gamedata#81](https://github.com/l2nx/nx-gamedata/issues/81); until then the common catalog items carry mechanics
  only.

## 4. Export

- `EssenceCatalogExport` (main, gradle task `exportEssenceCatalog`, arguments in `--args`): loads the client
  texts of every `--client <locale>=<language dir>` (at least one), boots the datapack, builds both snapshots, then
  either `--dry-run <dir>` (one `<entity>.jsonl` per entity, the bytes the topic would get, largest record logged) or
  `--publish`. Bootstrap servers and the SCRAM-SHA-512 user and password come from `L2NX_GD_LOADER_*` environment
  variables only.
- Publishing uses `GameDataSnapshotPublisher` over a `KafkaProducer` (`acks=all`, idempotent) that adds
  `Catalog-Slug: essence` to every record and serializes with `AdapterGson`. Every record carries one key derived from
  the catalog slug, so each burst stays on one partition and its `SNAPSHOT_COMPLETE` never overtakes its rows. The run
  waits for every send, fails on the first callback error, and exits explicitly: Mobius thread pools are not daemon
  threads.
- Preconditions of a publish: every closed vocabulary value the snapshot carries is known to the platform, that is
  the api release with it (`SOUL_RANGER` for this datapack) and nx-gamedata on that api with its class name seeded.
  Otherwise the platform reads the unknown token as `null` (a class-restricted learn becomes "any class").
- Every run replaces the catalog whole (the platform reconciles by `count` and `syncId`), so a reload after a client or
  datapack update is the same run; a failed run is safe to repeat. The operator's procedure (first load of a chronicle,
  reloads, the temporary Kafka user, checks) is `nx-gamedata/docs/runbooks/common-catalog-load.md`.

## 5. Threat model

- Boundary: writing the common catalog that every Essence server of every tenant reads.
- The writer is the platform operator with a temporary `KafkaUser` that has `Write`/`Describe` on `platform.gd.sync`
  only, created for the run and deleted right after it. Tenants cannot write `platform.*` (ACL by tenant prefix).
- Out of model: the operator's own machine and credentials.
- Baseline: shared reference data is written only by the platform operator (Steam: app metadata vs publisher data).

## 6. Decisions

- **Upstream Mobius, not `l2nx-essence`.** The fork is dead; upstream now carries Essence 542 (SamuraiCrow) and is
  maintained.
- **Display in the ENGINE snapshot.** The common catalog has one writer; a separate `CLIENT_PATCH` path into it would be
  code for a one-time load. Rejected: tenant ingester writing common (spec 032 forbids it).
- **Local source checkout instead of a published Mobius jar.** Nothing hosts a Mobius artifact and the module is never
  published.

## 7. Out of scope

- The generic kit (raw model, assemblers, token tables, conformance) and automatic refresh on a datapack release —
  #81.
- Icon images: names only here; missing images go to `nx-infra/platform-assets/icons` by its own tool.
