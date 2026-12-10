# 044 — chronicle-agnostic contract: delivery across api, platform and host

> Owner: @n1rmata

- Date: 2026-12-02
- **One-time:** archived when every game server of the tenant runs the new host and the platform legacy mappings are
  dropped.
- Issues: [l2nx/nx-gs-adapter#76](https://github.com/l2nx/nx-gs-adapter/issues/76) (this slice),
  [l2nx/nx-gs-adapter#77](https://github.com/l2nx/nx-gs-adapter/issues/77) (trade canon),
  [l2nx/nx-gs-adapter#74](https://github.com/l2nx/nx-gs-adapter/issues/74) (classes of every chronicle),
  [l2nx/nx-gs-adapter#73](https://github.com/l2nx/nx-gs-adapter/issues/73) (`HEADLESS`); epics
  [l2nx/nx-platform#90](https://github.com/l2nx/nx-platform/issues/90) (chronicle-agnostic adapter api) and
  [l2nx/nx-platform#78](https://github.com/l2nx/nx-platform/issues/78) (trade canon).
- Counterparts:
  - `nx-gameservers/docs/specs/009-characters.md` (class roster, reputation, locks, intention),
    `nx-gameservers/docs/specs/043-sessions/spec.md` (session source, activity, close reasons),
    `nx-gameservers/docs/specs/086-offline-fishing.md` (activity usage, refusal reasons);
  - `nx-gamedata/docs/specs/031-classes.md` (`gd_class_templates`, `gd_class_names`, `gd_skill_classes`);
  - `nx-social/docs/specs/027-death-status-notifications/spec.md` (death push);
  - `nx-tenants/docs/specs/001-server-registration/spec.md` (heartbeat `adapterType`);
  - `nx-wiki/docs/specs/044-class-tree-inspector-root-design.md` (class tree);
  - `nx-pulse/docs/specs/001-headless-sessions/spec.md` (the `HEADLESS` producer);
  - `nx-l2/docs/specs/008-network.md` (client-protocol modules the headless producer builds on);
  - consumers without a spec of this change: nx-ai, nx-cube, nx-admin-web (§2 step 2); the host counterpart is the
    tenant's own (this repository does not name tenant hosts).

## Summary

One api release replaces the HighFive-shaped parts of the character contract with a model that fits every chronicle
(Interlude, HighFive, Classic, Main, Essence) and a headless producer: classes of every chronicle, a character's class
as one `CharacterClassRef` (token + tier) on every record that names it, three new races, a `HEADLESS` session source
and adapter type, a flat `LogoutReason`, the trade canon in `ActivityType` and the vocabularies that repeat it, a typed
death event for every death, a closed `Intention`, a signed `reputation`, typed locks and a `long` character id on
revive (§1, value tables in §3). Old members leave the api in the same release, with no `@Deprecated` copy.

The straddle lives on the platform: it ships first and reads both forms, the new one through the api classes and the
old one of a host that has not restarted yet through a private legacy mapping per consumer slice. The host switches in
one release. When every game server of the tenant has restarted on that host (the gate, §2), the platform drops its
legacy mappings and a second, small api release renames `ItemSource.PRIVATE_STORE` to `TRADE` (§4). The headless
producer starts on the new api and needs no straddle.

```mermaid
flowchart TB
    A[1. api release: new form only, old members removed] --> P[2. platform: reads both forms, migrates stored values]
    P --> H[3. host release: sends only the new form]
    H --> G{4. gate: every game server of the tenant restarted on the new host}
    G -- not yet --> P
    G -- yes --> D[platform drops legacy mappings]
    D --> T[api release: ItemSource PRIVATE_STORE becomes TRADE]
    A --> N[5. headless producer on the new api, no straddle]
```

## 1. What changes and which living spec owns it

| Contract                                                                                                                            | Living spec                                                                                                                                   |
| ----------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------- |
| `CharacterClass` (188), `CharacterClassTier` (`FOURTH`), `CharacterRace` (9)                                                        | [`022`](022-class-canonicalization.md), [`035`](035-character-display.md)                                                                     |
| `CharacterClassRef` (`clazz` + `tier`) on every class carrier                                                                       | [`022`](022-class-canonicalization.md) §2.4                                                                                                   |
| roster, active and base class, runtime class as refs                                                                                | [`029`](029-character-class-state-sync.md)                                                                                                    |
| `ClassTemplate` identity ref + race, parent ref; `pk` follows the identity; `SkillLearn`                                            | [`022`](022-class-canonicalization.md) §4, [`030`](030-gamedata-sync/spec.md), [`skill-contract.md`](030-gamedata-sync/skill-contract.md)     |
| olympiad `clazz` / `opponentClazz`, `HeroGrantedEvent.clazz` as refs                                                                | [`015`](015-olympiad-events.md), [`016`](016-character-online-hero.md)                                                                        |
| `ChangeCharacterClassCommand.clazz` and its result as refs                                                                          | [`009-commands/change-character-class.md`](009-commands/change-character-class.md)                                                            |
| `SessionSource.HEADLESS`, flat `LogoutReason` (19), presence `activity` per source                                                  | [`013`](013-character-core-extension.md) R15, R17                                                                                             |
| `ActivityType` (trade canon, auto hunt), `Intention` replaces `aiStatus`                                                            | [`017`](017-character-runtime-activity.md) R1, R2, R11                                                                                        |
| `ServerOnlineBucket.OFFLINE_TRADE`                                                                                                  | [`011`](011-events-online-snapshot.md) R3                                                                                                     |
| `AppSessionRefusalReason`: `IN_TRADE`, `NEGATIVE_REPUTATION`                                                                        | [`009-commands/offline-fishing.md`](009-commands/offline-fishing.md)                                                                          |
| `SkillEffectType.MODIFY_REPUTATION`                                                                                                 | [`skill-contract.md`](030-gamedata-sync/skill-contract.md) §3.10                                                                              |
| `CharacterDeathEvent`: `character`, `killer`, `killerNpcId`, `killerType`, `pvpKillType`, `pvpKillContext`, `activity`, every death | [`019`](019-death-status-ratings-events.md) Milestone A                                                                                       |
| `reputation` replaces `karma`, `CharacterLockType` (also on `UpsertCharacterLockCommand`)                                           | [`013`](013-character-core-extension.md) «Shipped», [`009-commands/catalog.md`](009-commands/catalog.md)                                      |
| vitality = Sayha's Grace                                                                                                            | [`006`](006-runtime-sync.md) R10                                                                                                              |
| `HeartbeatEvent.adapterType` (`AdapterType`), optional `enabledModules`                                                             | [`001`](001-adapter-bootstrap.md) R7a, [`002`](002-adapter-modules/spec.md) R6                                                                |
| `ReviveCharacterCommand.characterId`, `ChangeCharacterClassCommand.characterId` are `long`                                          | [`009-commands/revive-character.md`](009-commands/revive-character.md), [`change-character-class.md`](009-commands/change-character-class.md) |
| `ItemSource.TRADE` → `EXCHANGE`; later `PRIVATE_STORE` → `TRADE`                                                                    | [`043`](043-session-results.md)                                                                                                               |
| packages of the new types                                                                                                           | [`034`](034-api-package-layout.md)                                                                                                            |

Adapter modules that use a changed type are released with the api: core (presence, heartbeat), runtime-sync, db-sync
and gd-sync (the `classtemplate` `pk`) where their code names a changed member.

### Split between the two issues

- [l2nx/nx-gs-adapter#76](https://github.com/l2nx/nx-gs-adapter/issues/76): everything of §1 except the trade canon,
  including `AppSessionRefusalReason.KARMA` → `NEGATIVE_REPUTATION` and `SkillEffectType.MODIFY_KARMA` →
  `MODIFY_REPUTATION`.
- [l2nx/nx-gs-adapter#77](https://github.com/l2nx/nx-gs-adapter/issues/77) (trade canon): `ActivityType.TRADE` /
  `OFFLINE_TRADE`, `ServerOnlineBucket.OFFLINE_TRADE`, `AppSessionRefusalReason.IN_TRADE`, `ItemSource.TRADE` →
  `EXCHANGE`, and the later `ItemSource.PRIVATE_STORE` → `TRADE` (§4). Its renames of this release ship in the same
  api release as #76.

## 2. Migration note: order and gate

Canon: root `CLAUDE.md` «Breaking wire changes» — one api release, the old member removed, the straddle on the platform.

1. **api release.** New form only, every replaced member removed in the same release, no `@Deprecated`. Modules that
   use the changed types release with it. New enum values follow the order api → platform enum and CHECK → producer.
2. **Platform, before the host, reading both forms.** New form through the api classes; old form through a private
   legacy mapping (a private DTO or raw-JSON mapping inside the consumer slice, never adapter classes), each piece
   marked `TODO: drop once every game server of the tenant restarted on the host release of l2nx/nx-gs-adapter#76`
   with a `docs/TODO.md` item naming this gate. For a class field the old form is a bare token string, the new one a
   `CharacterClassRef` object. Stored values are migrated by Liquibase with CHECKs: activity values, close reasons,
   online buckets, refusal reasons, `karma` → `reputation` with the sign flipped, item sources; eternal aggregates
   (`*_15m`, `npc_drops_daily`) migrate their stored values by `UPDATE` in place. Platform → host commands
   keep the form the host understands: `UpsertCharacterLockCommand` is the same on the wire in both forms (the lock
   tokens and a JSON number id do not change); `ChangeCharacterClassCommand.clazz` changes its type (token string →
   ref object), which neither host form reads in the other, so the platform picks the form per server from the adapter
   version that server reports in its heartbeat, until the gate (owner, 2026-12-02).
   - nx-libs: `CharacterClassShortDto` carries the ref (`clazz` + `tier`); released before the services that use it.
   - nx-gameservers: the duplicate enums of api vocabularies go: `CharacterActivity` (mirror of `ActivityType`),
     `SessionSource` (its `isGameSession(activity)` rule becomes one function of the session domain), `SessionType`
     (derived from source + activity), `ActivityUsageUnit` (the api `UsageUnit`). `SessionCloseReason` splits: a host
     reason is the api `LogoutReason`; the platform's own enum keeps only its inferences `SUPERSEDED`,
     `SERVER_RESTART`, `LOST` (was `APP_LOST`) and `UNKNOWN_HOST_REASON` (was `OTHER`: the host sent a token this api
     lacks). A session carries exactly one of the two; REST keeps one `closeReason` string from the union. The
     character class roster stores the ref (`clazz` + `tier`); column `ai_status` → `intention`; `OFFLINE_AUTO_HUNT`
     stands next to `AUTO_HUNT` in the activity priority; `HEADLESS` sessions are journaled as ordinary rows (a game
     session stays `CLIENT` without activity); the admin label of `OFFLINE` is generic («Ушёл в офлайн»); the module
     map in `nx-gameservers/CLAUDE.md` changes with the code. API changelog for the frontend (`activity`,
     `closeReason`, class values).
   - nx-gamedata: `gd_class_templates` key becomes `(tenant_id, server_id, clazz, tier, race)`; `gd_skill_classes`
     keys by `clazz` + `tier`; `gd_class_names` gets the `en` names of the 85 new tokens from client data
     (`ESSENCE_ASSASSIN`: «Assassin»).
   - nx-social: the death push reads `killerType` / `activity` and is sent only with `activity != null` (today's
     behaviour); boss wording from the gd npc type via `killerNpcId`; a character killer's name from `killer.name`; texts for `OFFLINE_AUTO_HUNT` come with the feature
     that produces it.
   - nx-tenants: heartbeat `adapterType`, stored as `adapter_type` in `game_server_adapters`.
   - nx-ai: activity and close-reason values; the `karma` and `ai_status` columns in its sources.
   - nx-cube: the dimensions `karma`, `aiStatus`, `activity` and the copy of the api types it keeps
     (`nx-cube/docs/specs/007-online-buckets-and-activity-usage/`, `nx-cube/docs/specs/004-character-classes-cube.md`).
   - nx-wiki: the HighFive class tree stays exactly as before (checked before == after); chronicles with one name on
     several tiers or one class on several races: `TODO:` in code + a `docs/TODO.md` item. nx-wiki-web: `TODO:` +
     item.
   - nx-admin-web: compatibility only (close reasons, activities, intention tokens in bot criteria), shipped with the
     backend.
   - Player labels by the chronicle of the server (decision «`reputation` everywhere»): refusal, service and field texts
     show the chronicle's word (High Five «karma», Essence «reputation»), as vitality / Sayha's Grace.
3. **Host release.** Bumps the api and sends only the new form: class id → `CharacterClassRef`, race, intention,
   every death with its killer and activity, activities, buckets, refusal reasons, `reputation`, the new logout
   reasons, `EXCHANGE`. It reaches production through the tenant's own release flow and the next game-server restart.
4. **Gate: every game server of the tenant restarted on the host release of step 3**, checked per server by its logs
   or reported version, not only the servers built by the release workflow. Then the platform drops every legacy
   mapping of step 2 and closes their `docs/TODO.md` items; then the api release of §4.
5. **Headless producer** (nx-pulse): a new producer on the new api from its first release; no straddle, no gate.

Until the gate a consumer meets both forms for hours to days (the restart schedule), so step 2 must be on production
before step 3 is merged.

### 2.1 Delivery map

Every track of the work in one place; each delivery runs through `/spec-delivery` on the owner's command.

```mermaid
flowchart TB
    P1["P1 nx-l2#222: published protocol modules, codec split, p557 records"] --> A1["A1 nx-pulse: entry on the p557 adapter"]
    D1["D1 api of the adapter: #76 #77"] --> D2["D2 platform reading both forms"]
    D2 --> D3["D3 host switches to the new form"]
    D3 --> G1{"gate 1: every game server on the new host"}
    G1 --> D4["D4 legacy mappings dropped + api ItemSource TRADE"]
    D4 --> D5["D5 host sends ItemSource TRADE"]
    D5 --> G2{"gate 2"}
    G2 --> D6["D6 second legacy mapping dropped"]
    D1 --> A2["A2 nx-pulse: mapping to adapter DTOs"]
    A1 --> A2
    A2 --> A3["A3 nx-pulse: bridge to Kafka, platform commands"]
```

| #   | What                                                                                                                                                             | Repos                                                                                                              | After      |
| --- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------ | ---------- |
| D1  | the api of §1 and §3, released with the adapter modules that use the changed types                                                                               | nx-gs-adapter                                                                                                      | —          |
| D2  | §2 step 2: consumers read both forms, duplicates of api vocabularies removed, stored values migrated                                                             | nx-libs first, then nx-gamedata, nx-gameservers, nx-social, nx-tenants, nx-ai, nx-cube; nx-admin-web compatibility | D1         |
| D3  | §2 step 3                                                                                                                                                        | the host                                                                                                           | D2 on prod |
| D4  | legacy mappings dropped (l2nx/nx-gameservers#239, l2nx/nx-gamedata#71, l2nx/nx-social#72); api release of §4 with the platform reading both `ItemSource` forms   | platform, nx-gs-adapter                                                                                            | gate 1     |
| D5  | the host sends `ItemSource.TRADE`                                                                                                                                | the host                                                                                                           | D4         |
| D6  | the `ItemSource` legacy mapping dropped                                                                                                                          | nx-gameservers                                                                                                     | gate 2     |
| P1  | [l2nx/nx-l2#222](https://github.com/l2nx/nx-l2/issues/222)                                                                                                       | nx-l2                                                                                                              | —          |
| A1  | headless entry on `ProtocolAdapter` `p557`, AAC layer, registry by client protocol, login and crypt from nx-l2                                                   | nx-pulse                                                                                                           | P1         |
| A2  | mapping of the headless packets to the adapter DTOs of §3 (`nx-pulse/docs/specs/001-headless-sessions/protocol-essence-557.md` §9)                               | nx-pulse                                                                                                           | D1, A1     |
| A3  | bridge of nx-pulse to Kafka: publishing the DTOs of A2, the platform commands and their replies ([l2nx/nx-pulse#17](https://github.com/l2nx/nx-pulse/issues/17)) | nx-pulse                                                                                                           | A2         |

D1 and P1 are independent and start in parallel; A1 does not wait for the api.

### 2.2 D2 progress: decisions taken during delivery

Owner decisions taken while building D2 (2026-12-02), each refining a step 2 item above:

- **nx-libs `common` depends on the api** (`nx-gs-adapter-api` 0.142.0): no copies of api vocabularies in the shared
  library. `CharacterClassShortDto` carries the api `CharacterClassTier`, and its own six-value `CharacterRace` copy is
  dropped for the api enum.
- **REST `AppSessionSettingsResponse.privateStore` → `trade`**, following the settings key `app.session.trade.*`; the
  platform reads both settings fields until the gate (Kafka snapshot and stored `gs.settings` APP rows). Frontend:
  nx-miniapp-web schema compatibility plus an api changelog block.
- **nx-social treats `HEADLESS` presence like `APP`**: no login or disconnect push for a headless session.
- **Player labels by the server's chronicle** come from `ServerEntry.chronicle` of `tenants-client`
  (`game_servers.chronicle`), not from a platform setting.
- **nx-tenants stores `adapterType` as nullable** (`game_server_adapters.adapter_type`, `NULL` for an adapter on an api
  without #76) and needs no straddle: it is not exposed in any API or `tenants-client` snapshot, and a missing or
  unknown token is `NULL`.
- **Class-change command form per server**: the platform reads the adapter version a server reports in its heartbeat
  (threshold: core `0.59.0`) and sends the old or the new `ChangeCharacterClassCommand.clazz` form accordingly; old
  class-change receipts are not converted (a retry across the restart answers with an error, accepted).
- **Tier of a class on an old core** is `NULL` in the roster until the host restarts (re-synced after D3); olympiad
  events derive the tier from the server's class tree.

### 2.3 Delivery status

| Step   | State                                                                                                                                                                                                                                                                                                           |
| ------ | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| D1, P1 | released 2026-12-02                                                                                                                                                                                                                                                                                             |
| D2     | on prod 2026-12-02                                                                                                                                                                                                                                                                                              |
| D3     | the host on core 0.59.0, every game server restarted at the 2026-12-03 restart                                                                                                                                                                                                                                  |
| gate 1 | passed 2026-12-03: every game server except `purpose = TEST` reports core 0.59.0, the new form arrives                                                                                                                                                                                                          |
| D4     | on prod 2026-12-03: api 0.145.1, core 0.60.1, db-migrations 0.8.1; legacy mappings dropped; stored `PRIVATE_STORE` session result rows and aggregates renamed to `TRADE`, missing class tiers filled from the class templates (migration of nx-gameservers v0.266.0, both replicas stopped, 21 min of downtime) |
| D5     | the host on core 0.60.1 merged 2026-12-03, live after the 2026-12-04 restart                                                                                                                                                                                                                                    |
| gate 2 | passed 2026-12-04: every game server except `purpose = TEST` restarted on core 0.60.1, no `PRIVATE_STORE` item source on the wire                                                                                                                                                                               |
| D6     | nx-gameservers 0.269.1, on prod 2026-12-04 ([l2nx/nx-gameservers#255](https://github.com/l2nx/nx-gameservers/issues/255))                                                                                                                                                                                       |
| A1, A2 | done; A3 not started ([l2nx/nx-pulse#17](https://github.com/l2nx/nx-pulse/issues/17))                                                                                                                                                                                                                           |

## 3. Value tables (old → new)

### 3.1 `CharacterClass`

The 103 existing tokens are unchanged. 86 tokens are new (189 in total); a token is the profession's client name,
and the numeric class ids of each build stay in the host mapping (they differ between builds of one chronicle), so
they are not listed here. The class-level Javadoc "Canonical Salvation/High-Five class set" goes.

| Token                    | Client name                                  | Chronicles       |
| ------------------------ | -------------------------------------------- | ---------------- |
| `SIGEL_KNIGHT`           | Sigel Knight                                 | Main             |
| `TYRR_WARRIOR`           | Tyrr Warrior                                 | Main             |
| `OTHELL_ROGUE`           | Othell Rogue                                 | Main             |
| `YUL_ARCHER`             | Yul Archer                                   | Main             |
| `FEOH_WIZARD`            | Feoh Wizard                                  | Main             |
| `ISS_ENCHANTER`          | Iss Enchanter                                | Main             |
| `WYNN_SUMMONER`          | Wynn Summoner                                | Main             |
| `AEORE_HEALER`           | Aeore Healer                                 | Main             |
| `SIGEL_PHOENIX_KNIGHT`   | Sigel Phoenix Knight                         | Main             |
| `SIGEL_HELL_KNIGHT`      | Sigel Hell Knight                            | Main             |
| `SIGEL_EVA_TEMPLAR`      | Sigel Eva's Templar                          | Main             |
| `SIGEL_SHILLIEN_TEMPLAR` | Sigel Shillien Templar                       | Main             |
| `TYRR_DUELIST`           | Tyrr Duelist                                 | Main             |
| `TYRR_DREADNOUGHT`       | Tyrr Dreadnought                             | Main             |
| `TYRR_TITAN`             | Tyrr Titan                                   | Main             |
| `TYRR_GRAND_KHAVATARI`   | Tyrr Grand Khavatari                         | Main             |
| `TYRR_MAESTRO`           | Tyrr Maestro                                 | Main             |
| `TYRR_DOOMBRINGER`       | Tyrr Doombringer                             | Main             |
| `OTHELL_ADVENTURER`      | Othell Adventurer                            | Main             |
| `OTHELL_WIND_RIDER`      | Othell Wind Rider                            | Main             |
| `OTHELL_GHOST_HUNTER`    | Othell Ghost Hunter                          | Main             |
| `OTHELL_FORTUNE_SEEKER`  | Othell Fortune Seeker                        | Main             |
| `YUL_SAGITTARIUS`        | Yul Sagittarius                              | Main             |
| `YUL_MOONLIGHT_SENTINEL` | Yul Moonlight Sentinel                       | Main             |
| `YUL_GHOST_SENTINEL`     | Yul Ghost Sentinel                           | Main             |
| `YUL_TRICKSTER`          | Yul Trickster                                | Main             |
| `FEOH_ARCHMAGE`          | Feoh Archmage                                | Main             |
| `FEOH_SOULTAKER`         | Feoh Soultaker                               | Main             |
| `FEOH_MYSTIC_MUSE`       | Feoh Mystic Muse                             | Main             |
| `FEOH_STORM_SCREAMER`    | Feoh Storm Screamer                          | Main             |
| `FEOH_SOULHOUND`         | Feoh Soulhounds                              | Main             |
| `ISS_HIEROPHANT`         | Iss Hierophant                               | Main             |
| `ISS_SWORD_MUSE`         | Iss Sword Muse                               | Main             |
| `ISS_SPECTRAL_DANCER`    | Iss Spectral Dancer                          | Main             |
| `ISS_DOMINATOR`          | Iss Dominator                                | Main             |
| `ISS_DOOMCRYER`          | Iss Doomcryer                                | Main             |
| `WYNN_ARCANA_LORD`       | Wynn Arcana Lord                             | Main             |
| `WYNN_ELEMENTAL_MASTER`  | Wynn Elemental Master                        | Main             |
| `WYNN_SPECTRAL_MASTER`   | Wynn Spectral Master                         | Main             |
| `AEORE_CARDINAL`         | Aeore Cardinal                               | Main             |
| `AEORE_EVA_SAINT`        | Aeore Eva's Saint                            | Main             |
| `AEORE_SHILLIEN_SAINT`   | Aeore Shillien Saint                         | Main             |
| `ERTHEIA_FIGHTER`        | Ertheia Fighter                              | Main             |
| `ERTHEIA_WIZARD`         | Ertheia Wizard                               | Main             |
| `MARAUDER`               | Marauder                                     | Main             |
| `CLOUD_BREAKER`          | Cloud Breaker                                | Main             |
| `RIPPER`                 | Ripper                                       | Main             |
| `STRATOMANCER`           | Stratomancer                                 | Main             |
| `EVISCERATOR`            | Eviscerator                                  | Main             |
| `SAYHAS_SEER`            | Sayha's Seer                                 | Main             |
| `DEATH_SOLDIER`          | Death Soldier                                | Main             |
| `DEATH_WARRIOR`          | Death Warrior                                | Main             |
| `DEATH_BERSERKER`        | Death Berserker                              | Main             |
| `DEATH_KNIGHT`           | Death Knight                                 | Main, Essence    |
| `SIGEL_DEATH_KNIGHT`     | Sigel Death Knight                           | Main             |
| `DWARF_MAKER`            | Dwarf Maker                                  | Main             |
| `EARTH_MAKER`            | Earth Maker                                  | Main             |
| `WIND_MAKER`             | Wind Maker                                   | Main             |
| `SOUL_MAKER`             | Soul Maker                                   | Main             |
| `SHINE_MAKER`            | Shine Maker                                  | Main             |
| `WARG`                   | Warg                                         | Main, Essence    |
| `KAMAEL_FIGHTER`         | Kamael Fighter                               | Main             |
| `ASHIGARU`               | Ashigaru                                     | Main, Essence    |
| `HATAMOTO`               | Hatamoto                                     | Main, Essence    |
| `RONIN`                  | Ronin                                        | Main, Essence    |
| `SAMURAI`                | Samurai                                      | Main, Essence    |
| `JIN_KAMAEL_SOLDIER`     | Jin Kamael Soldier                           | Classic, Essence |
| `SOUL_FINDER`            | Soul Finder                                  | Classic, Essence |
| `SOULBREAKER`            | Soul Breaker                                 | Classic, Essence |
| `SOULHOUND`              | Soul Hound                                   | Classic, Essence |
| `SOUL_RANGER`            | Soul Ranger                                  | Essence          |
| `DEATH_PILGRIM`          | Death Pilgrim                                | Essence          |
| `DEATH_BLADE`            | Death Blade                                  | Essence          |
| `DEATH_MESSENGER`        | Death Messenger                              | Essence          |
| `SYLPH_GUNNER`           | Sylph Gunner                                 | Essence          |
| `SHARPSHOOTER`           | Sharpshooter                                 | Essence          |
| `WIND_SNIPER`            | Wind Sniper                                  | Essence          |
| `STORM_BLASTER`          | Storm Blaster                                | Essence          |
| `ORC_LANCER`             | Orc Lancer                                   | Essence          |
| `RIDER`                  | Rider                                        | Essence          |
| `DRAGOON`                | Dragoon                                      | Essence          |
| `VANGUARD_RIDER`         | Vanguard Rider                               | Essence          |
| `ELEMENT_WEAVER`         | Element Weaver                               | Essence          |
| `DIVINE_TEMPLAR`         | Divine Templar                               | Essence          |
| `BLOOD_ROSE`             | Blood Rose                                   | Essence          |
| `ESSENCE_ASSASSIN`       | Assassin (Essence, male and female, 4 tiers) | Essence          |

The HighFive Kamael tokens with sex in the name (`MALE_SOULBREAKER` / `FEMALE_SOULBREAKER`, `MALE_SOULHOUND` /
`FEMALE_SOULHOUND`, `KAMAEL_MALE_SOLDIER` / `KAMAEL_FEMALE_SOLDIER`) stay as they are, next to `SOULBREAKER` /
`SOULHOUND` (Decisions).

### 3.2 Other class and race enums

| Enum                 | Old                                          | New                                                     |
| -------------------- | -------------------------------------------- | ------------------------------------------------------- |
| `CharacterClassTier` | `BASE`, `FIRST`, `SECOND`, `THIRD`           | + `FOURTH`                                              |
| `CharacterClassRef`  | (absent)                                     | value object `clazz` + `tier`, both required            |
| `CharacterRace`      | six races, "Ertheia is intentionally absent" | + `ERTHEIA`, `SYLPH`, `HIGH_ELF`; the Javadoc line goes |
| `CharacterSex`       | unchanged                                    | unchanged                                               |

### 3.3 Class carriers: token → `CharacterClassRef`

Wire form: a token string becomes an object, `"WARG"` → `{"clazz": "WARG", "tier": "SECOND"}`. Field names stay.

| Record                                                         | Old                                                                               | New                                                                        |
| -------------------------------------------------------------- | --------------------------------------------------------------------------------- | -------------------------------------------------------------------------- |
| `CharacterDbDto`                                               | `classId`, `baseClassId` (`CharacterClass`)                                       | `classId`, `baseClassId` (`CharacterClassRef`)                             |
| `CharacterClassDbDto`                                          | `classId` (`CharacterClass`)                                                      | `classId` (`CharacterClassRef`)                                            |
| `CharacterRuntimeDto`                                          | `classId` (`CharacterClass`)                                                      | `classId` (`CharacterClassRef`)                                            |
| `ChangeCharacterClassCommand`                                  | `clazz` (`CharacterClass`)                                                        | `clazz` (`CharacterClassRef`)                                              |
| `ChangeCharacterClassResult`                                   | `previousClass`, `clazz` (`CharacterClass`)                                       | `previousClass`, `clazz` (`CharacterClassRef`)                             |
| gd `SkillLearn`                                                | `clazz` (`CharacterClass`)                                                        | `clazz` (`CharacterClassRef`)                                              |
| gd `GearScoreContribution` (in `Skill`)                        | `classIds` (`List<Integer>`, host class ids)                                      | `classIds` (`List<CharacterClassRef>`)                                     |
| `OlympiadMatchResultEvent`                                     | `clazz`, `opponentClazz` (`CharacterClass`), `classId`, `opponentClassId` (`int`) | `clazz`, `opponentClazz` (`CharacterClassRef`); the host class ids removed |
| `HeroGrantedEvent`                                             | `clazz` (`CharacterClass`), `classId` (`int`)                                     | `clazz` (`CharacterClassRef`); the host class id removed                   |
| gd `ClassTemplate`                                             | `clazz`, `tier`, `parentClazz` (token), identity `clazz`                          | `clazz`, `parentClazz` (`CharacterClassRef`), identity `clazz` + `race`    |
| `classtemplate` envelope `pk`                                  | `clazz.ordinal()`                                                                 | packed token, tier and race ([`030`](030-gamedata-sync/spec.md) §1.1)      |
| platform: `CharacterClassShortDto`, roster, `gd_skill_classes` | token                                                                             | token + tier                                                               |

### 3.4 `SessionSource`, `HeartbeatEvent.adapterType`

| Type                            | Old             | New                                                                              |
| ------------------------------- | --------------- | -------------------------------------------------------------------------------- |
| `SessionSource`                 | `CLIENT`, `APP` | + `HEADLESS`                                                                     |
| `HeartbeatEvent.adapterType`    | (absent)        | `AdapterType`: `GAME_SERVER` (inside the game server JVM), `HEADLESS` (nx-pulse) |
| `HeartbeatEvent.enabledModules` | required list   | optional; a `HEADLESS` sender sends an empty list                                |

### 3.5 `LogoutReason` (20 → 19)

| Old                          | New                      |
| ---------------------------- | ------------------------ |
| `LOGOUT`                     | `LOGOUT`                 |
| `DISCONNECT`                 | `DISCONNECT`             |
| `OFFLINE_PRIVATE_STORE`      | `OFFLINE`                |
| `SOLD_OUT`                   | `SOLD_OUT`               |
| `SERVER_STOP`                | `SERVER_STOP`            |
| `BANNED`                     | `BANNED`                 |
| `KICKED`                     | `KICKED`                 |
| `APP_TIME_UP`                | `TIME_UP`                |
| `APP_STOPPED`                | `STOPPED`                |
| `APP_STOPPED_BEFORE_RESTORE` | `STOPPED_BEFORE_RESTORE` |
| `APP_LOGIN`                  | `CLIENT_LOGIN`           |
| `APP_OUT_OF_BAIT`            | `OUT_OF_BAIT`            |
| `APP_BAIT_LEVEL_MISMATCH`    | `BAIT_LEVEL_MISMATCH`    |
| `APP_NO_ROD`                 | `NO_ROD`                 |
| `APP_DAILY_LIMIT`            | `DAILY_LIMIT`            |
| `APP_INVENTORY_FULL`         | `INVENTORY_FULL`         |
| `APP_OVERWEIGHT`             | `OVERWEIGHT`             |
| `APP_SOLD_OUT`               | `SOLD_OUT` (merged)      |
| `APP_INTERRUPTED`            | `INTERRUPTED`            |
| `APP_RESTORE_FAILED`         | `RESTORE_FAILED`         |

Platform-only close reasons (nx-gameservers, not on the wire): `APP_LOST` → `LOST`, `OTHER` → `UNKNOWN_HOST_REASON`;
`SUPERSEDED` and `SERVER_RESTART` unchanged.

### 3.6 `ActivityType` and presence `activity`

| Old                     | New                               |
| ----------------------- | --------------------------------- |
| `FISHING`               | `FISHING`                         |
| `OFFLINE_FISHING`       | `OFFLINE_FISHING`                 |
| `PRIVATE_STORE`         | `TRADE`                           |
| `OFFLINE_PRIVATE_STORE` | `OFFLINE_TRADE`                   |
| `AUTOFARMING`           | `AUTO_HUNT`                       |
| (absent)                | `OFFLINE_AUTO_HUNT`               |
| `AUTOMACRO`             | `AUTO_MACRO`                      |
| `READING`               | removed (no producer, no meaning) |

The usage metadata key `lots` follows: it applies to `TRADE` and `OFFLINE_TRADE` rows.

Presence `activity` by source: `APP` required (`OFFLINE_FISHING`, `OFFLINE_TRADE`); `CLIENT` `null` or the offline
activity of a native offline session (`OFFLINE_TRADE`, `OFFLINE_AUTO_HUNT`); `HEADLESS` `null` until the headless
producer runs auto hunt ([l2nx/nx-pulse#6](https://github.com/l2nx/nx-pulse/issues/6)).

### 3.7 Other vocabularies that repeat a renamed term

| Enum                                                     | Old                               | New                                         | Issue |
| -------------------------------------------------------- | --------------------------------- | ------------------------------------------- | ----- |
| `ServerOnlineBucket`                                     | `OFFLINE_PRIVATE_STORE`           | `OFFLINE_TRADE`                             | #77   |
| `AppSessionRefusalReason`                                | `IN_PRIVATE_STORE`                | `IN_TRADE`                                  | #77   |
| `AppSessionRefusalReason`                                | `KARMA`                           | `NEGATIVE_REPUTATION`                       | #76   |
| `PremiumService` (was the `WellKnownServices` constants) | `KARMA_RECOVER` (`karma_recover`) | `REPUTATION_RECOVER` (`reputation_recover`) | #76   |
| `SkillEffectType`                                        | `MODIFY_KARMA`                    | `MODIFY_REPUTATION`                         | #76   |

No `OFFLINE_AUTO_HUNT` online bucket is added until a producer of that activity exists. `MODIFY_REPUTATION` carries a reputation delta
with the reputation sign, as `CharacterDbDto.reputation` (one meaning per term): a HighFive effect that adds N karma is
sent as −N.

### 3.8 `CharacterRuntimeDto.aiStatus` → `intention`

| Old `aiStatus` (`WellKnownAiStatuses`) | New `intention` (`Intention`) |
| -------------------------------------- | ----------------------------- |
| `idle`                                 | `IDLE`                        |
| `active`                               | `ACTIVE`                      |
| `rest`                                 | `SIT`                         |
| `attack`                               | `ATTACK`                      |
| `cast`                                 | `CAST`                        |
| `moving`                               | `MOVE_TO`                     |
| `follow`                               | `FOLLOW`                      |
| `pick_up`                              | `PICK_UP`                     |
| `interact`                             | `INTERACT`                    |
| any other host token                   | `null`                        |

### 3.9 `CharacterDeathEvent`

| Old (`metadata` map)         | New (typed field)                                                                                                                  |
| ---------------------------- | ---------------------------------------------------------------------------------------------------------------------------------- |
| `killer_type` = `player`     | `killerType` = `CHARACTER`                                                                                                         |
| `killer_type` = `monster`    | `killerType` = `NPC`                                                                                                               |
| `killer_type` = `boss`       | `killerType` = `NPC` (boss resolved from `killerNpcId`)                                                                            |
| `killer_type` = `self`       | `killerType` = `SELF`                                                                                                              |
| `killer_id` (decimal string) | `killer` (`CharacterSnapshot`) for a character, `killerNpcId` (`Long`) for an NPC                                                  |
| `characterId`                | `character` (`CharacterSnapshot`, [`045`](045-character-snapshot.md)); partition key `character.characterId`                       |
| (absent)                     | `pvpKillType` (`PVP`, `PK`), `pvpKillContext` (`OPEN_WORLD`, `SIEGE`, `OLYMPIAD`, `DUEL`, `PVP_ZONE`, `EVENT`), only with `killer` |
| `farm_mode` = `autofarm`     | `activity` = `AUTO_HUNT`                                                                                                           |
| `farm_mode` = `auto_macro`   | `activity` = `AUTO_MACRO`                                                                                                          |
| only unattended deaths       | every death                                                                                                                        |

`killerType`, `killer` and `killerNpcId` are nullable: a death the producer cannot attribute carries none of them; `killer` comes only with `CHARACTER`, `killerNpcId` only with `NPC` (spec [`019`](019-death-status-ratings-events.md), [`045`](045-character-snapshot.md)). Removed: `metadata`,
`WellKnownDeathMetadata`, `WellKnownKillerTypes`, `WellKnownFarmModes`.

### 3.10 Character fields

| Old                                                                                                                                                                                                                                       | New                                                                                      |
| ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------- |
| `CharacterDbDto.karma` (`Integer`)                                                                                                                                                                                                        | `CharacterDbDto.reputation` (`Integer`, signed; HighFive sends `-karma`)                 |
| `CharacterLockDbDto.lockType` (`WellKnownCharacterLockTypes` string)                                                                                                                                                                      | `CharacterLockType`: `IP`, `HWID`, `ITEM`                                                |
| `UpsertCharacterLockCommand.lockType` (`String`)                                                                                                                                                                                          | `CharacterLockType`                                                                      |
| `CharacterLockState.lockType` (`String`, in `UpsertCharacterLockResult`)                                                                                                                                                                  | `CharacterLockType`                                                                      |
| every character id of the api (`int`): commands (revive, class change, offline fishing, app private store, store buy / sell), `AppSessionCheckResult.blockedByCharacterId`, `CharacterActivityUsagesDto.characterId`, the app-session SPI | `long` (a JSON number either way; the old host reads it)                                 |
| `CharacterDbDto.gearScore`                                                                                                                                                                                                                | unchanged; Javadoc: Essence Combat Power, custom on HighFive builds, `null` where absent |
| `CharacterRuntimeDto.curVit` / `maxVit`                                                                                                                                                                                                   | unchanged; Javadoc: vitality = Essence Sayha's Grace                                     |
| `expBlocked`, `accessLevel`                                                                                                                                                                                                               | unchanged                                                                                |

### 3.11 `ItemSource` (trade canon, two api releases)

| Old             | This api release | api release after the gate (§4) |
| --------------- | ---------------- | ------------------------------- |
| `TRADE`         | `EXCHANGE`       | `EXCHANGE`                      |
| `PRIVATE_STORE` | `PRIVATE_STORE`  | `TRADE`                         |

### 3.12 Host settings and stored host values

| What                                                            | Old                                                                             | New                                                                                                       |
| --------------------------------------------------------------- | ------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------- |
| app settings keys (`l2nx-app.properties`, `appsettings`)        | `app.session.private-store.enabled`, `.start-cooldown-minutes`                  | `app.session.trade.enabled`, `.start-cooldown-minutes`                                                    |
| app settings snapshot (`appsettings` sync, api types)           | field `privateStore`, `PrivateStoreSessionSettings`, `PrivateStoreSessionRules` | field `trade`, `TradeSessionSettings`, `TradeSessionRules`; the platform reads both fields until the gate |
| host table `l2nx_offline_sessions.activity`, `end_reason`       | old `ActivityType` / `LogoutReason` names                                       | new names, migrated by a changeset of `nx-gs-db-migrations` with a CHECK                                  |
| host table `l2nx_offline_sessions.result` (session result JSON) | item `source` `TRADE`                                                           | `EXCHANGE`, rewritten by the same changeset; class-change receipts are not converted (below)              |

The host's settings file changes in the host release of D3, next to the host code that reads the new keys
(the file ships with the tenant's game data). A host that kept an old key gets its whole app settings file rejected (one unknown key rejects the file):
it starts on the defaults for every key, not only the trade group, so every app session type is off.

A class-change receipt stored before the host restart keeps the old result form (bare tokens): a retry of that
command with the same `idempotencyKey` after the restart cannot replay it and gets an error reply; the class is not
changed twice. It is not converted, since the tier of a bare token is not known in SQL (owner, 2026-12-02).

## 4. Trade canon after the gate

`ItemSource.PRIVATE_STORE` becomes `TRADE` only in an api release after the gate of §2, so `TRADE` never carries two
meanings on the wire at once: until every game server restarted, an old host still sends `TRADE` for the window
exchange. The rename follows the order of §2 again: api release, platform reading both forms, host switch, gate,
legacy mapping dropped. Deferred: [l2nx/nx-gs-adapter#77](https://github.com/l2nx/nx-gs-adapter/issues/77).

## Decisions

- **One api release, the straddle on the platform** (root `CLAUDE.md` «Breaking wire changes», owner rule): the host
  switches in one release and its merges are scarce; the platform deploys any time. Rejected: a `@Deprecated` window in
  the api.
- **No duplicates of api vocabularies on the platform where the work touches** (owner): the platform enums that
  mirrored `ActivityType`, `SessionSource`, `UsageUnit`, the host part of the close reasons and the derived
  `SessionType` are removed, not renamed.
- **One `CharacterClassRef` on every class carrier** (owner, 2026-12-02, Q21): a token alone no longer names a node of
  the profession tree, and `baseClassId`, `SkillLearn`, the olympiad events and the class-change command were as
  ambiguous as the active class. Rejected: tier fields next to some tokens (`classTier`, `tier`, `parentTier`, the
  first draft), which left the other carriers ambiguous and repeated the pair on each record.
- **HighFive Kamael tokens with sex stay separate from `SOULBREAKER` / `SOULHOUND`** (owner, Q8): they are different
  client classes with different names and skill trees, so "one profession = one token" does not merge them, and the
  103 existing tokens stay fixed. Rejected: one token with sex as a field.
- **The `classtemplate` `pk` follows the identity** (owner, 2026-12-02): `clazz.ordinal()` repeated across tiers and
  races, so burst counts and logs saw duplicates. Rejected: keeping the ordinal because the `pk` is diagnostic only.
- **Presence `activity` per source** (owner, 2026-12-02): `CLIENT` is `null` or a native offline activity
  (`OFFLINE_TRADE`, `OFFLINE_AUTO_HUNT`, since `OFFLINE` covers any offline activity); `HEADLESS` is `null` until
  auto hunt ([l2nx/nx-pulse#6](https://github.com/l2nx/nx-pulse/issues/6)). A headless session that only stands in
  the world is an ordinary game session.
- **`killerType` / `killer` / `killerNpcId` nullable** (owner, 2026-12-02): the Essence `Die` packet carries no killer, so a
  headless producer cannot attribute a death. Rejected: a placeholder killer type for "unknown".
- **Character id is `long` on every command** (owner, 2026-12-02): "character id is long everywhere" covers
  every command (class change, revive, offline fishing, app private store) and the app-session SPI; a JSON number
  either way, so the old host reads it.
- **One lock vocabulary** (owner, 2026-12-02): `CharacterLockState.lockType` in the upsert result is
  `CharacterLockType` too, no second string vocabulary for the same locks.
- **`reputation` everywhere in code and on the wire, the chronicle's word for players** (owner, 2026-12-02): every api
  token of the mechanic uses the canonical term (`reputation`, `NEGATIVE_REPUTATION`, `MODIFY_REPUTATION`,
  `REPUTATION_RECOVER`); a player sees the name of their server's chronicle (High Five «karma», Essence «reputation»),
  as with vitality / Sayha's Grace. Labels by the server's chronicle are a platform display item of delivery 2, not a wire
  concern. Rejected: renaming only the signed field (two words for one mechanic in one api); `karma` as the canon (the
  name is wrong on Essence, where the positive part is earned reputation).
- **The server chronicle is the closed api enum `Chronicle`, identity only** (owner, 2026-12-02, values approved;
  `domain.server`, api 0.143.0, additive): `C1`, `C2`, `C3`, `C4`, `C5`, `INTERLUDE`, `KAMAEL`, `HELLBOUND`, `GRACIA`,
  `GRACIA_FINAL`, `GRACIA_EPILOGUE`, `FREYA`, `HIGH_FIVE`, `GODDESS_OF_DESTRUCTION`, `CLASSIC`, `ESSENCE`; no `OTHER`
  (an unknown chronicle is `null`). The names are the stored values of `game_servers.chronicle`. The enum carries no
  behaviour: player wording that differs by chronicle (karma / reputation, vitality / Sayha's Grace) is platform data,
  a concept → text variant → chronicles mapping, so a new divergence needs no api change. Rejected: a free-text
  chronicle with a label table on each consumer; a `pkTerm()`-style property per wording (every new divergence would
  be an api release).
- **`MODIFY_REPUTATION` is a delta with the reputation sign** (owner, 2026-12-02): one meaning per term, as
  `CharacterDbDto.reputation`. Rejected: keeping the karma sign under the reputation name.
- **Names and shapes** (owner, 2026-12-02): the enum type of `adapterType` is `AdapterType`; `killerNpcId` is `Long`;
  `Intention`, `KillerType`, `CharacterLockType`, `AdapterType` and `CharacterClassRef` sit in the packages of
  [`034`](034-api-package-layout.md); `UpsertCharacterLockCommand.lockType` becomes `CharacterLockType`, the same type
  as the lock record.
- **Trade and reputation terms in every vocabulary of this release** (owner, 2026-12-02, Q22): the online bucket, the
  session refusal reasons and the skill effect follow the renamed concepts in the same api release, so one concept has
  one token on the wire. Rejected: renaming only `ActivityType` and `LogoutReason` (the other enums would keep a
  second spelling of the same concept).
- **`ItemSource` renames in two releases** (§4): one release for both renames would give `TRADE` two meanings during
  the restart window.
- **Platform close reasons split from host reasons** (owner, 2026-12-02): a session carries either a host
  `LogoutReason` or a platform inference, never both, so a platform inference never poses as a host token.
- **Planned values of the former item-modification design are not part of this release** (owner, 2026-12-02):
  `ActivityType.OFFLINE_PHANTOM` and `LogoutReason.IDLE` / `SUPERSEDED` were plans of its app-phantom session. That
  design was replaced on 2026-12-10 by [`009-commands/enchant-item.md`](009-commands/enchant-item.md), which needs no
  character in the world, so the values are not planned any more.
- **Headless producer roles** (owner, 2026-12-02): a stop of a headless session by the player from the app is
  `STOPPED`, the producer's own logout is `LOGOUT`; `TIME_UP` stays unused until a session time limit exists.
- **The headless producer joins without a straddle**: it is new, so no old form of it exists.
- **The host class ids leave the olympiad events** (owner, 2026-12-02): `classId` / `opponentClassId` were the
  host's numeric ids, a fallback for hosts without the token; the ref replaces them and no consumer reads them.
- **App settings keys follow the trade canon** (owner, 2026-12-02): `app.session.private-store.*` becomes
  `app.session.trade.*` in this release; the host's settings file switches in the same host release.
- **Stored host values migrate with the release** (owner rule of §2 «stored values are migrated», applied to the host tables 2026-12-02): `l2nx_offline_sessions` keeps enum names, and an
  adapter that cannot read a row skips it, so without the changeset an open offline store would not restore after the
  host restart.

## Out of scope

- Two findings of epic [l2nx/nx-platform#90](https://github.com/l2nx/nx-platform/issues/90) outside this slice:
  nx-gameservers stores `accessLevel` as `INT` though the api says it is opaque (string roles on some builds); nx-wiki
  `ClassParents` hard-codes a host quirk (the `INSPECTOR` parent) that the host should send as the right parent.
- `ItemSource.PRIVATE_STORE` → `TRADE`: the api release after the gate (§4),
  [l2nx/nx-gs-adapter#77](https://github.com/l2nx/nx-gs-adapter/issues/77).
- The protocol-adapter layer of the headless producer (nx-pulse), the client-protocol modules of nx-l2 and the glossary
  change: their own deliveries.

## Open questions

None.
