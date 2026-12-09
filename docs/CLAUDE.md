# Specs index

Feature specs live in `docs/specs/NNN-<feature>.md`, or `docs/specs/NNN-<feature>/spec.md` when a
feature carries companion docs (`module-discovery.md`, `flow.md`, `catalog.md`, `guide.md`). `NNN` is
a zero-padded sequential id, and one feature keeps one living spec — iterations update it instead of
taking a new number.

**Commands live in [`specs/009-commands/`](specs/009-commands/spec.md), never as a top-level `NNN`.**
`spec.md` is the rail, `catalog.md` the wire contract of every command, `guide.md` the handler
author's guide; a new command or command family adds a `<command>.md` there (no number) plus its
catalog entry. A feature that also ships events keeps its event spec at the top level and links
across.

Any spec change (new spec, rename, re-scope, deletion) updates this table in the same pass. Deferred
work lives in [`TODO.md`](TODO.md). Retired specs: [`archive/`](archive/).

| #   | Feature                                                                                                                                                                                                         | Date       | File                                                      |
| --- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------- | --------------------------------------------------------- |
| 001 | adapter-bootstrap (heartbeat `adapterType` `GAME_SERVER` / `HEADLESS`)                                                                                                                                          | 2026-04-27 | [spec](specs/001-adapter-bootstrap.md)                    |
| 002 | adapter-modules                                                                                                                                                                                                 | 2026-04-28 | [spec](specs/002-adapter-modules/spec.md)                 |
| 003 | db-sync                                                                                                                                                                                                         | 2026-04-28 | [spec](specs/003-db-sync/spec.md)                         |
| 004 | jdbc-connection-source                                                                                                                                                                                          | 2026-04-28 | [spec](specs/004-jdbc-connection-source.md)               |
| 005 | cdc-engine                                                                                                                                                                                                      | 2026-04-29 | [spec](specs/005-cdc-engine/spec.md)                      |
| 006 | runtime-sync (ticks wait for the host's declared start)                                                                                                                                                         | 2026-05-01 | [spec](specs/006-runtime-sync.md)                         |
| 007 | per-server-sync                                                                                                                                                                                                 | 2026-05-02 | [spec](specs/007-per-server-sync.md)                      |
| 008 | messaging                                                                                                                                                                                                       | 2026-05-06 | [spec](specs/008-messaging.md)                            |
| 009 | commands (rail + every command; `CommandInitiator` on every command, owner scope, app-session check commands, chat send settings; group from the topic, a taken `Message-Type` refused)                         | 2026-11-18 | [spec](specs/009-commands/spec.md)                        |
| 011 | events-online-snapshot (closed `ServerOnlineBucket` with `OFFLINE_TRADE`; per-clan breakdown; started / stopping facts)                                                                                         | 2026-10-15 | [spec](specs/011-events-online-snapshot.md)               |
| 012 | snapshot-persistence                                                                                                                                                                                            | 2026-05-17 | [spec](specs/012-snapshot-persistence.md)                 |
| 013 | character-core-extension (presence `source` incl. `HEADLESS`, `activity`, flat `logoutReason`, `resumed`; `result`, offline sessions after a client leaves; `reputation`, typed locks)                          | 2026-10-15 | [spec](specs/013-character-core-extension.md)             |
| 014 | events-npc (family `npc`: `NpcDeathEvent` with killer, participants and counted damage, drop-protection owner, drops; full `NpcRespawnSnapshotEvent` with closed `NpcRespawnStatus` and RRULE schedule; replaces `raid`; `KillerType` in `domain.world`) | 2026-05-19 | [spec](specs/014-events-npc.md)                           |
| 015 | olympiad-events (class as `CharacterClassRef`)                                                                                                                                                                  | 2026-05-22 | [spec](specs/015-olympiad-events.md)                      |
| 016 | character-online-hero                                                                                                                                                                                           | 2026-05-29 | [spec](specs/016-character-online-hero.md)                |
| 017 | character-runtime-activity (activity usage, closed `ActivityType` with the trade canon and auto hunt; `Intention`; `ActivityMetadataKey`, store `lots`)                                                         | 2026-10-15 | [spec](specs/017-character-runtime-activity.md)           |
| 018 | residence-sync: castle, fortress, clan hall snapshots, one `ResidenceSiege` (RRULE schedule + moments), `complete` flag; castle siege result | 2026-05-30 | [spec](specs/018-residence-sync.md)                    |
| 019 | death-status-ratings-events (every death, typed `killerType`, victim and killer `CharacterSnapshot`, `killerNpcId`, `pvpKillType` / `pvpKillContext`, `activity`)                                               | 2026-10-22 | [spec](specs/019-death-status-ratings-events.md)          |
| 020 | stats: the `Stat` vocabulary (naming by the nx-l2 stat canon, `P_ATK_*` attack family, `_RES` orientation, every token in `tokens.md`)                                                                          | 2026-06-08 | [spec](specs/020-stats/spec.md)                           |
| 021 | force-resync                                                                                                                                                                                                    | 2026-06-12 | [spec](specs/021-force-resync.md)                         |
| 022 | class-canonicalization (`CharacterClass` of every chronicle, token = profession by client name; `CharacterClassRef` token + tier on every class carrier)                                                        | 2026-06-13 | [spec](specs/022-class-canonicalization.md)               |
| 023 | platform-sync-fixes-2026-06                                                                                                                                                                                     | 2026-06-29 | [spec](specs/023-platform-sync-fixes-2026-06.md)          |
| 025 | chat events (+ `api/v0.119.0`: `clanId` / `allianceId` fields on every channel, metadata keys removed; `UNDELIVERED`, enums)                                                                                    | 2026-10-28 | [spec](specs/025-chat-events.md)                          |
| 026 | item-augmentation-sync                                                                                                                                                                                          | 2026-07-18 | [spec](specs/026-item-augmentation-sync.md)               |
| 027 | etctype-consumable-market-signals                                                                                                                                                                               | 2026-07-22 | [spec](specs/027-etctype-consumable-market-signals.md)    |
| 028 | character-inventory-capacity                                                                                                                                                                                    | 2026-07-26 | [spec](specs/028-character-inventory-capacity.md)         |
| 029 | character-class-state-sync (roster, active and base class as `CharacterClassRef`)                                                                                                                               | 2026-07-27 | [spec](specs/029-character-class-state-sync.md)           |
| 030 | gamedata-sync (fishing gear entities; `ItemSkillType` for item and option skills, `soulcrystal`, reduced consumption `Stat` tokens; class template identity `CharacterClassRef` + race; `SkillLearn.clazz` ref; `location` entity) | 2026-08-15 | [spec](specs/030-gamedata-sync/spec.md)                   |
| 031 | character-log-events                                                                                                                                                                                            | 2026-09-01 | [spec](specs/031-character-log-events.md)                 |
| 034 | api-package-layout                                                                                                                                                                                              | 2026-10-02 | [spec](specs/034-api-package-layout.md)                   |
| 035 | character-display (`CharacterRace` of every chronicle)                                                                                                                                                          | 2026-10-06 | [spec](specs/035-character-display.md)                    |
| 036 | character-effects                                                                                                                                                                                               | 2026-10-08 | [spec](specs/036-character-effects.md)                    |
| 037 | schema-migrations (Liquibase 5 wrapper; host-owned `l2nx_*` tables under the host changelog)                                                                                                                    | 2026-11-18 | [spec](specs/037-schema-migrations.md)                    |
| 038 | app-offline-sessions (+ app settings file and its canon, `appSession` nullable, session-history read, `ClientIdentifiers`; acknowledged end, open-sessions snapshot, check mode; session result, capacity ends)                        | 2026-10-22 | [spec](specs/038-app-offline-sessions.md)                 |
| 039 | private-store-state-event (per-trader store state; replaces the book snapshot)                                                                                                                                  | 2026-10-16 | [spec](specs/039-private-store-state-event.md)            |
| 040 | command-receipts (adapter-side store of `l2nx_command_receipts`; claim reopens before it inserts)                                                                                                               | 2026-10-16 | [spec](specs/040-command-receipts.md)                     |
| 041 | settings-sync (`appsettings` + `gamesettings`, 5-minute tick, `GameSettingsProvider`; `chat` and `fishing` groups)                                                                                              | 2026-10-28 | [spec](specs/041-settings-sync.md)                        |
| 042 | item-snapshot (`ItemSnapshot`, `ItemAugmentation`, every item form migrated, `charId` to `characterId` on item commands)                                                                                        | 2026-11-04 | [spec](specs/042-item-snapshot.md)                        |
| 043 | session-results (`result` on the session end, `ItemSource` with `EXCHANGE`, `ExperienceSource`, `takeSessionResult`, native store sessions)                                                                     | 2026-11-04 | [spec](specs/043-session-results.md)                      |
| 044 | chronicle-agnostic contract delivery (one-time: api, platform straddle, host, gate; old → new value tables incl. class refs and the Q22 renames)                                                                | 2026-12-02 | [spec](specs/044-chronicle-agnostic-contract-delivery.md) |
| 045 | character-snapshot (`CharacterSnapshot`, `ClanSnapshot`, `AllianceSnapshot`, nested `PartySnapshot` / `CommandChannelSnapshot` with `leaderCharacterId`; `PvpKillType` / `PvpKillContext` on the death event) | 2026-12-02 | [spec](specs/045-character-snapshot.md)                   |
| 047 | clan-sync (composition: subunits, members with `ClanSubunitType`, `membersComplete` / `leftCharacterIds`; `CharacterDbDto.clanId` removed) | 2026-12-07 | [spec](specs/047-clan-sync.md) |
| 048 | clan-log-events (`ClanLogEvent`, family `clan`, typed snapshots of people and clans) | 2026-12-07 | [spec](specs/048-clan-log-events.md) |
| 049 | inventory-sync (`InventoryDbDto`, entity `inventory` on the item topic: a character's complete inventory, replaced wholesale) | 2026-12-08 | [spec](specs/049-inventory-sync.md) |
| 050 | clan-divisions (`ClanDivisionSnapshotEvent` on family `clan`, host-owned set with `LocalizedText` names, `complete` flag; division `parts` (`SIEGE` / `EPIC_BOSS` / `RAID_BOSS` + boss `npcId`, with `castleIds` / `npcIds`) and partial clans with their `missing` keys; the command adds and removes parts, combination rules are the platform's; command in `009-commands/clan-divisions.md`) | 2026-12-08 | [spec](specs/050-clan-divisions.md) |
| 051 | teleport-bookmark-sync (`TeleportBookmarksDbDto`, entity `teleportbookmarks` on the character topic: a character's complete `teleport-bookmark` list and `max`; command in `009-commands/teleport-character.md`) | 2026-12-08 | [spec](specs/051-teleport-bookmark-sync.md) |
| 052 | character-cast (`CharacterRuntimeDto.cast`: the character's own cast, `startedAt` / `endsAt`, carried while it lasts, `null` clears) | 2026-12-08 | [spec](specs/052-character-cast.md) |
| 053 | auto-hunt-sync (`AutoHuntDbDto`, entity `autohunt` on the character topic: `active`, `AutoHuntSettings` as concepts with nullable extensions (`null` = not on the server), `zoneCenter`; commands in `009-commands/auto-hunt.md`) | 2026-12-09 | [spec](specs/053-auto-hunt-sync.md) |

Companion docs of the folder-form specs:

- `002-adapter-modules/module-discovery.md` — general SPI mechanics for any tier (`ServiceLoader`,
  service descriptors, common authoring mistakes).
- `003-db-sync/module-discovery.md` — Tier-2 `DbSchemaProvider` discovery for schema authors.
- `005-cdc-engine/flow.md` — block diagrams of the two-phase cycle.
- `020-stats/tokens.md` — every `Stat` token by meaning, shared stats first.
- `030-gamedata-sync/skill-contract.md`, `030-gamedata-sync/augmentation-contract.md` — living wire contracts of the
  `skill` entity and of the augmentation catalog (`itemoption`, `lifestone`, `augmentationtargetgroup`); the item-skill
  type and the `soulcrystal` entity are in `030-gamedata-sync/spec.md` §8;
  `030-gamedata-sync/fishing-gear-contract.md` — contract of the fishing gear catalog (`fishingbait`,
  `fishingrod`, `fishingshot`); `030-gamedata-sync/location-contract.md` — contract of the world places entity
  `location`.
- `009-commands/catalog.md` — per-command wire contract (inputs, results, error statuses).
- `009-commands/guide.md` — handler author's guide (lifecycle, threading, registration).
- `009-commands/<command>.md` — one per command family: `send-mail`, `send-player-mail`, `accept-mail`, `read-mail`,
  `ban`, `send-chat-message`, `character-admin`, `captcha`, `offline-fishing`, `item-modification` (also the app-phantom
  session type and the enchant / attribute / augmentation-fee catalog), `revive-character`, `change-character-class`, `session` (start, stop, account character sync), `clan-divisions`, `teleport-character` (teleport by a typed
  destination, cancel of the cast), `auto-hunt` (start, stop, settings update).
