# nx-gs-adapter-api

Subproject of the `nx-gs-adapter` monorepo. See [`../CLAUDE.md`](../CLAUDE.md) for repo-wide
conventions (per-module versioning, Maven Central publishing, the one-release rule for breaking wire
changes, license).

This file is a **map plus the invariants**. It names packages and the contracts that are easy to get
wrong; it deliberately does not enumerate DTO fields — the classes are the source of truth and the
design rationale lives in `docs/specs/` (index: [`../docs/CLAUDE.md`](../docs/CLAUDE.md)). A prose
copy of the wire shape drifts silently; this one already had.

## Purpose

Contracts-only artifact: pure Java interfaces and POJOs defining the wire shape exchanged by the
L2NX game-server adapter and its consumers. Published as `app.l2nx:nx-gs-adapter-api`. Consumed by
`:nx-gs-adapter-core` and the sync modules on the adapter side, by `nx-tenants` (`/connect` handler)
and `nx-gameservers` / `nx-gamedata` on the platform side, and by host forks implementing the Tier-2
provider SPIs.

## Package map

Root package `app.l2nx.gs.adapter.api`.

| package                        | what lives there                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            | design                                |
| ------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------- |
| `rest`                         | `/connect` request/response, Kafka credentials, `SyncTopics`, `MessagingTopics`                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             | 001                                   |
| `kafka`                        | `NxHeaders` — the wire-level header contract                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                | 008                                   |
| `kafka.sync.db.<entity>`       | CDC per-entity DTOs                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         | 003, 005                              |
| `kafka.sync.gd.<entity>`       | static game-data catalog DTOs, payload of `GameDataSyncEvent<T>`                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            | 030                                   |
| `kafka.sync.runtime.<entity>`  | volatile runtime-state DTOs                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 | 006                                   |
| `kafka.sync.settings.<entity>` | host settings snapshots, payload of `SettingsSyncEvent<T>` (root of `kafka.sync.settings`)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                  | 038                                   |
| `kafka.events.<family>`        | outbound discrete-fact / snapshot event DTOs, grouped by family                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             | per family                            |
| `kafka.commands.<group>`       | inbound command DTOs; the package root holds `NxCommand`, `CommandInitiator`, `CommandResult`, `CommandStatus` (+ nested `Tier`), `CommandProblem` and the `OwnerVerified` marker                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           | 009                                   |
| `kafka.ops`                    | `HeartbeatEvent`; its stats and state payloads in `kafka.ops.model`                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         | 001                                   |
| `domain`                       | game vocabulary and value objects shared by wire forms; `domain.item`: `ItemSnapshot`, `ItemAugmentation`, `ItemSource`, `ItemSkillType`, `ItemType`, `EtcItemType`, `EnchantScrollType`, `EnchantFailureOutcome`; `domain.character`: `CharacterSnapshot`, `ExperienceSource`, `ActivityType`, `CharacterLockType`, `clazz` (`CharacterClass`, `CharacterClassRef`, ...); `domain.clan`: `ClanSnapshot`, `ClanSubunitType`; `domain.clan.division`: `ClanDivisionPartType`, `ClanDivisionPartKey`, `ClanDivisionCode` (the code validator); `domain.alliance`: `AllianceSnapshot`; `domain.party`: `PartySnapshot`; `domain.command.channel`: `CommandChannelSnapshot`; `domain.npc`: `NpcRespawnRule`, NPC vocabularies; `domain.residence`: `ResidenceSiege`; `domain.world`: `LocationType`, `KillerType`; `domain.server`: `Chronicle`; `domain.mail`: `MailRef` (the identity of one mail: id and expiry, one comparison `equals`); `domain.shop`: `ShopType`, `ShopOpenerType`, `ShopLimitScope`, `PointsType`, `ShopIngredient` | 014, 018, 022, 034, 042-045, 047, 050 |
| `spi`                          | `AdapterModule`, the two contexts, package-private `NoOp*`; sub-packages `provider`, `model` (+ `model.session`, `model.appsettings`, `model.receipt`), `capability`                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        | 002, 034                              |

Current entity / family / group names (the directory listing is authoritative — check it before
assuming):

- **db sync**: `alliance`, `announcement`, `ban`, `character`, `clan`, `item` (also `InventoryDbDto`, entity name
  `inventory`, on the item topic), `rating`; `character` also carries `TeleportBookmarksDbDto` (entity name `teleportbookmarks`, spec 051)
  and `AutoHuntDbDto` (entity name `autohunt`, spec 053; `AutoHuntSettings` and its enums in `character.model`)
- **gd sync**: `armorsettemplate`, `augmentation.lifestone` (entity `lifestone`), `augmentation.targetgroup` (entity
  `augmentationtargetgroup`), `attribute` (entity `attributestone`), `classtemplate`, `enchant` (entities `enchantscroll`, `enchantsupportitem`), `experiencelevel`, `fishing`
  (entities `fishingbait`, `fishingrod`, `fishingshot`), `gearscore`, `instancetemplate`, `itemoption`, `itemtemplate`, `location`, `npctemplate`,
  `recipetemplate`, `shop`, `skill`, `soulcrystal`; the gd root holds the envelope
  `GameDataSyncEvent` and `StatModifier`, shared by `skill` and `itemoption`
- **runtime sync**: `character`, `character.activity.usage` (entity name `characteractivityusage`: a per-character usage pack, also rides the db channel,
  routed by entity name)
- **settings sync**: `app` (entity name `appsettings`), `game` (entity name `gamesettings`)
- **events**: `account`, `castle`, `character`, `characterlog`, `chat`, `clan` (+ `clan.division`), `clanhall`, `fortress`, `gameevents`,
  `mail`, `npc`, `olympiad`, `premiumpurchase`, `privatestore`, `privatetrade`, `schedule`,
  `server.online` (family key `serveronline`), `sync`; `push` — facts published by platform services (not the host) to
  `<tenant>.push.events` for nx-social pushes
- **commands**: `announcement`, `ban`, `captcha`, `character`, `character.revive`, `character.teleport` (`TeleportCharacterCommand`, `CancelTeleportCommand`), `character.autohunt` (`StartAutoHuntCommand`, `StopAutoHuntCommand`, `UpdateAutoHuntSettingsCommand`), `character.clazz.change` (`clazz`: `class` is a Java keyword), `chat`, `clan.division`, `gd`, `item`, `item.enchant` (`EnchantItemCommand`, `CheckEnchantItemCommand`), `item.attribute` (`EnchantItemAttributeCommand`, `CheckEnchantItemAttributeCommand`), `item.augmentation` (`RollItemAugmentationCommand`, `CheckRollItemAugmentationCommand`, `ApplyItemAugmentationCommand`), `item.use` (`SetItemEquippedCommand`, `UseItemCommand`), `shop` (`OpenShopCommand`, `BuyFromShopCommand`),
  `mail`, `offline.fishing`, `privatestore`, `session` (shared app-session refusal vocabulary, `AppSessionCheckResult`, and the session commands
  `StartSession` / `StopSession` / `SyncAccountCharacters` with `SessionCredential`, spec 009 `session.md`),
  `sync`, `telegram`

The command group is a code-organization bucket only — the commands topic stays single.

Layout rule (spec 034): inside a slice, two or more supporting types of one kind (value objects,
enums, vocabulary enums) live in `model/`; the slice root keeps its commands / events and
singles. Package-private helpers (`*Lists`, `NoOp*`) stay with the classes that use them — moving
them would force them public. Entity DTO aggregates (`sync.db.*`, `sync.gd.npctemplate`) stay flat; `sync.gd.skill` keeps the aggregate
in its root and splits effect / condition / learn / produced types into sub-packages.

## SPI tiers

- **Tier-1** `AdapterModule` (`spi`) — a module plugged into adapter-core via `ServiceLoader`.
- **Tier-2** (`spi.provider`, mapping types in `spi.model`) — the per-domain provider SPIs a host
  implements: `DbSchemaProvider` (+ `EntityMapping`,
  `PrimarySource`, `ChildSource`, `ParentRef`), `RuntimeStateProvider` (+ `RuntimeEntityMapping`,
  `RuntimeRow`), and the gd catalog providers (`ItemTemplateProvider`, `SkillProvider`, `FishingBaitProvider`,
  `FishingRodProvider`, `FishingShotProvider`, `EnchantScrollProvider`, `EnchantSupportItemProvider`, `AttributeStoneProvider`, `ShopProvider`, …, plus the singleton `GearScoreRulesetProvider` and the optional
  `GameDataReadinessProvider` — absent means "always ready", see spec 030), and `OfflineSessionHost` (+ `OfflineSession`,
  `OfflineSessionPlacement` in `spi.model.session`)
  — the game side of app sessions; none disables the engine, two fail it (spec 038), and `GameSettingsProvider` — the
  engine configuration for settings sync, called on connect and every 5 minutes; none publishes no `gamesettings`, two
  publish none (spec 041).
- **Tier-3** `JdbcConnectionSource` (`spi.provider`) — how a host hands the adapter a pooled
  connection. Read-only is the consumer's call after every borrow (db-sync reads, the migrator and the
  adapter's own stores write), so a provider must not force it.
- **`SchemaMigrator`** (`spi.provider`, + checked `SchemaMigrationException`) — migrates the adapter-owned
  `l2nx_*` tables; implemented by the adapter's `nx-gs-db-migrator-liquibase5`, not by the host (spec 037).
- **Capabilities** (`spi.capability`) handed to modules through `ConnectContext` / `CommandContext`:
  `NxEvents`, `NxCommands` (+ `CommandHandler`, `HostExecutor`, `DeferredReply`), `NxSync`,
  `NxGameData`, `NxAppSessions` (+ `AppSessionStartRequest`, `AppSessionStartOutcome`, `AppSessionCheckOutcome`,
  `ClientLoginOutcome` in `spi.model.session`; also reachable as the static `NxAdapter.appSessions()` for host code
  outside a module),
  `NxAppRules` (+ `AppRules` and its domain groups, `SpotOrder`, `ReviveTownMode` in `spi.model.appsettings`, the chat
  channel sets typed by the event vocabulary `ChatChannel`; the live `l2nx-app.properties` values, also
  the static `NxAdapter.appRules()`, spec 038 R20),
  `NxCommandReceipts` (+ `spi.model.receipt`; via `CommandContext` and the static `NxAdapter.commandReceipts()`, spec
  040), `NxAugmentationCandidates` (+ `spi.model.AugmentationCandidateRow`; only the static
  `NxAdapter.augmentationCandidates()`, OpenSpec capability `app/augmentation-command`), `NxRuntimeSync` (the runtime-sync start gate; via `ConnectContext` and the static `NxAdapter.runtimeSync()`,
  spec 006 R14). Each ships a `NoOp*` fallback so a context wired without that runtime never returns null; the receipts
  fallback throws instead of doing nothing, since a dropped receipt write loses money, and the runtime-sync one never
  fires, so a module on it gets no ticks. The candidate store is on no context, so it has no fallback.

They all live here so a host provider depends on the contracts artifact alone.

## Contracts worth calling out

- **Timestamps are UTC `Instant` only.** Every timestamp field in every wire DTO (`kafka.sync.*`,
  `kafka.events.*`, `kafka.commands.*`, `kafka.ops.*`, `rest.*`) MUST be `java.time.Instant` — never
  `OffsetDateTime`, `ZonedDateTime`, `LocalDateTime`, `LocalDate`, `LocalTime`, `java.util.Date`,
  `java.util.Calendar`, or `java.sql.{Date,Time,Timestamp}`. The platform operates strictly on UTC;
  any zoned/local type risks a host-timezone leak. Schema providers read source columns through
  `JdbcNulls.nullableInstantFromEpochMillis(...)` / `instantFromEpochMillisOrSentinel(...)` (in
  `:nx-gs-commons`), not `rs.getTimestamp(...).toLocalDateTime(...)`. Enforced at build time by
  `WireTimestampConformanceTest` (reflective classpath scan — the build fails on any violation).
- **SQL identifiers are validated, not quoted.** Anything passed via `EntityMapping` /
  `PrimarySource` / `ChildSource` (tableName / pkColumn / fkColumn / hashedColumns) MUST match
  `^[A-Za-z_][A-Za-z0-9_]{0,63}$`. Schema-qualified names, quoted identifiers, and anything outside
  that pattern are rejected at engine start — no runtime escaping is performed.
- **`SyncEvent` `DELETED` carries `payload=null`, and that is not a Kafka tombstone.** Topics use
  bounded retention, not log compaction, so consumers MUST handle the `DELETED` op explicitly rather
  than relying on the null-value tombstone protocol.
- **`SyncEvent.timestampEpochMs` is the read instant, not the publish time, on both channels** (db-sync-core 0.14.0+,
  spec 005 R12; runtime-sync-core 0.7.0+, spec 006 R5 SC1): consumers order the sync streams against command replies
  stamped with the host time of a change (`BanResult.observedAt`) by it, on one host clock.
- **Closed vocabularies are enums, constant name on the wire.** `ActivityType`, `CharacterLockType` (`domain.character`),
  `SessionSource`, `LogoutReason`, `KillerType`, `NpcRespawnStatus`, `PvpKillType`, `PvpKillContext`, `Intention`, `AdapterType`, `ServerOnlineBucket`, `UsageUnit`, `AppSessionRefusalReason`, `ReviveRefusalReason`, `ClassChangeRefusalReason`, `ClanDivisionRefusalReason`, `TeleportRefusalReason`, `AutoHuntRefusalReason`, `EnchantItemRefusalReason`, `EnchantItemAttributeRefusalReason`, `AttributeEnchantStopReason`, `ItemAugmentationRefusalReason`, `AugmentationRollOutcome`, `ItemUseRefusalReason`, `ShopRefusalReason`, `ShopType`, `ShopOpenerType`, `ShopLimitScope`, `PointsType`, `MailRefusalReason`, `MailType`, `MailDeletionSide`, `AutoHuntTargetMode`, `AutoHuntRangePreset`, `AutoHuntAoeMode`,
  `SendChatMessageRefusalReason`, `ItemSource`, `ExperienceSource`, `ClanSubunitType`, `Chronicle` (identity only, no behaviour: the names
  are the platform's stored `game_servers.chronicle` values, chronicle-dependent player wording is platform data), `ItemSkillType` (item-template and item-option
  skills: the pairing of `chancePercent` / `minEnchantLevel` with the type is checked by the builders only, spec 030
  §8.2). A new value is an api
  release first, then the platform enum and CHECK, then the host. A wire consumer must treat an unknown constant as
  data it cannot place (skip with a metric), never as a reason to stop a partition.
- **`CharacterPresenceEvent` is validated in the constructor, and Gson/Jackson may bypass it.** `source` is required;
  `activity` is required with `source=APP` (`OFFLINE_FISHING` or `OFFLINE_TRADE`), allowed with `CLIENT` only for a
  native offline session (`OFFLINE_TRADE`, `OFFLINE_AUTO_HUNT`) and forbidden with `HEADLESS`;
  `resumed` only on `online=true` + APP; `logoutReason` exactly when `online=false`; `result` only on `online=false`;
  `resultSequence` exactly with `result` (`>= 1`), `resultActivity` only with it.
  A consumer re-checks what it depends on. For an APP event `sessionId` is the app session id, `ip` the initiator IP of
  the app request and `hwid` the snapshot the character carried.
- **`SessionResult` travels in numbered blocks, and the end never depends on it** (spec 043). A running session sends
  `SessionResultCheckpointEvent` (family `character`, key `characterId`) every
  `l2nx.session.result.checkpoint-interval-seconds` and on every change of `ActivityType.primaryOf` (the one
  precedence for concurrent activities); the end carries the last block with `resultSequence`, empty sections when
  nothing accrued, so `result = null` means unknown. A missing number is a gap the platform marks `partial`. Every
  block fits `SessionResult.MAX_JSON_BYTES` on its own: a host folds `uniques` into `items`, and the adapter drops a
  checkpoint (or the end's block) still over it. On an app session the engine owns it: it cuts through
  `OfflineSessionHost.cutSessionResult`, writes the next number ahead into the row, `takeSessionResult` gives up the
  tail, the row stores it, and every send of the end is built from that text; `partial` is the engine's. A graceful
  stop stores the tail in the same column and a restore hands it back as `OfflineSession.getCarriedResult()`.
  `SessionResultExperience.source` is `null` only beside a non-blank raw `process`. List getters never return `null`.
- **A snapshot is what an item was, the event around it says what moved** (spec 042). `ItemSnapshot.attributes`: `null`
  = not reported, empty = none. `BuyLine` is the exception where the two mean the same: its optimistic lock compares
  `attributesForMatch()`, which reads empty as `null`. `CharacterSnapshot` (spec 045) is the same for a character, with
  `ClanSnapshot` and its nested `AllianceSnapshot`, `PartySnapshot` and `CommandChannelSnapshot` (group UUID required,
  `leaderCharacterId` optional): a `null` field means the source does not know it, never "erase".
  On `CharacterDeathEvent` `killer` is set exactly with `killerType = CHARACTER`, `killerNpcId` exactly with `NPC`, and
  `pvpKillType` / `pvpKillContext` only with `killer`; the constructor checks it.
- **`NpcDeathEvent` reflects the game's own drop-protection result** (spec 014): `participants[].damage` is only the
  damage counted toward drop-protection and `dropOwner` the protection owner, both from the calculation that handed out
  the drop; a group owner is `dropOwner.party` / `.commandChannel`. `participants`, `dropOwner`, `drops`: `null` =
  unknown to the source (a headless source), empty = none. Its killer pairing is checked by the constructor, as on
  `CharacterDeathEvent`. `NpcRespawnSnapshotEvent` is a full snapshot; `NpcRespawnRule` holds exactly one of `delay` /
  `schedule` (RRULE, several `RRULE` lines are a union) plus an optional `window`, and `windowStartAt` needs a window.
- **`characteractivityusage` is packed per character.** One row per `characterId`, payload = the COMPLETE set of that
  character's usage rows (`CharacterActivityUsagesDto`); the platform replaces the character's rows with it, so an
  empty list means "no rows", not "unchanged". At most one row per `(type, key)`.
- **`inventory` is a character's complete inventory** (`InventoryDbDto`, spec 049): every item it holds in `INVENTORY`
  and `EQUIP`, which the platform replaces wholesale; sent only by a provider that cannot see what left the inventory
  while it was away. The constructor checks one row per item, the owner and the two locations.
- **`LocationType` carries its display texts** (ru, en, uk, es) and `sortOrder()`, the only vocabulary that does:
  the platform renders the kind of a place as `{code, name}` from several services, and this enum is the one source of
  those texts. A new constant ships with all four texts (`LocationTypeTest`).
- **`location` records carry no ids** (spec 030 `location-contract.md`): a place is its `sourceKeys`, its parent any key
  of the parent, and the platform applies the snapshot whole, so the pk is only the position in the burst. Rings are
  flat closed `int[]` arrays (`x0, y0, ...`), copied in and out of `LocationPolygon`.
- **`ServerOnlineSnapshotEvent.buckets` keys are `ServerOnlineBucket` constant names.** Buckets are independent axes
  and overlap; `TOTAL` and `UNIQUE` are required, nothing is derived by summing.
- **Settings ride one topic.** `SyncTopics.settings` maps every settings entity to `<tenant>.gs.settings.sync`; the
  consumer routes by the envelope `entityName`. Each record is the full current settings of the server.
- **`OfflineSessionHost` is called from adapter IO threads, which block on it.** The host hops to its game thread
  itself (inline when already there). `NxAppSessions.start` / `stop` / `updateTypeState` return futures completed on
  the IO pool: wait on them from the consumer thread or a host thread, never from `ctx.io()`. A start never surfaces
  SQL: every table conflict is an `AppSessionStartOutcome` status. `onClientLogin` answers `PENDING` when its bounded
  wait runs out: the host refuses that login with "try again". `placeInWorld` returns the type state it changed instead
  of writing it, and `refusedForNow` makes a restore retry later. Sessions open before a restart are restored only after
  the host calls `NxAppSessions.hostReady()` once its world is loaded; a host that never calls it never gets them back.
  New app-session types use `characterId`, never `charId`
  (the legacy `charId` of older DTOs stays as it is on the wire).
- **Every command carries a required `initiator` (`CommandInitiator`, spec 009 R30).** Who triggered it: `source`
  (`user` or the sending platform service), `userId` iff `source = user`, optional `label`, `email`, `ip`. Gson bypasses
  the constructor, so adapter-core's `CommandsConsumer` validates it once at deserialization (`ip` through
  `ClientIdentifiers`) and refuses a missing or invalid one with `VALIDATION_FAILED` (`invalid-initiator`); an
  owner-scoped command (`OwnerVerified.ownerScoped()`, overridden by `SendChatMessageCommand`: only with a sender) also
  needs `source = user`. It is context for host rules and audit, never authorization. No
  command carries its own `masterAccountId` / `initiatorIp`; `BanCommand.issuedBy` / `SendCaptchaCommand.issuedBy` are
  the record's in-game display name, not attribution.
- **Every app-session type a player starts ships a `Check<Type>Command`** (spec 009 R31): the start's payload without
  `idempotencyKey`, every player choice optional, result `AppSessionCheckResult`. A refusal is `OK` with
  `allowed = false`; a `CommandProblem` means the check itself failed. The host runs the start's path through
  `NxAppSessions.check(...)` (`AppSessionCheckOutcome`, no side effects) and stops before the first side effect.
- **`AppSessionsSnapshotEvent` is keyed by the server** (`character` family): the full set of open session ids every
  60 s and at module start; a server without an id from `/connect` publishes none. A session opened at or after
  `takenAt` may be missing, so a consumer never closes one on that basis (spec 038 R25).
- **`NxCommandReceipts` is the host's only door to the receipts table.** Operations taking a `Connection` run inside
  the host's transaction and never commit, roll back or close it; `...OwnTx` ones report a database failure as
  `false`. Every call throws `IllegalStateException` until the schema is migrated in the JVM. Status names
  (`ReceiptStatus`) are stored values.
- **App-session command refusals** carry `reason` (an `AppSessionRefusalReason` name), plus `retryAt` (ISO-8601
  instant), `scope` (`AlreadyActiveScope`) with the optional `blockedByCharacterId` or the numbers `requiredSlots` / `freeSlots`, `requiredWeight` / `freeWeight`
  where the reason defines them; `AppSessionCheckResult` requires each pair exactly with its reason, and carries the
  nullable `usage` (`ActivityUsage`) on an allowed and on a refused check once the host found the character. The `CommandStatus`
  per reason is on the enum.
- **App settings follow one canon** (spec 038, App settings file): the `AppSettings` root holds only domains
  (`appSession`, `character`, `chat`, `mail`) and `updatedAt`; a domain holds shared fields and feature groups; a feature group
  holds every field of the feature, `enabled` included; the key, the snapshot field and the `AppRules` getter share one
  path. Never a root field, a flag list or a feature prefix in a field name; only a group added after the canon is
  nullable (`character.classChange`, `character.itemEnchant`, `character.itemEnchant.attemptFee`, `character.itemAttribute`, `character.itemAugmentation`, `character.shop`, the `mail` domain), plus the `appSession` domain: `null` from a host that runs no app sessions, read
  as "no app sessions on this server" (038 R29), so consumers null-check it.
- **Revive refusals** carry `reason` (`ReviveRefusal.REASON`, a `ReviveRefusalReason` name), a separate vocabulary from
  the app-session one; `ReviveCharacterCommand.restartPoint` stays a `String` (open `RestartPoint`), so an older host
  refuses a newer token instead of failing to deserialize.
- **Teleport refusals** carry `reason` (`TeleportRefusal.REASON`, a `TeleportRefusalReason` name), a vocabulary of their
  own; `TeleportDestination.type` stays a `String` (open `TeleportDestinationType`, lenient `fromToken`), so an older
  host refuses a newer type with `DESTINATION_UNSUPPORTED` instead of failing to deserialize. The reply comes after the
  arrival; cast progress rides `CharacterRuntimeDto.cast` (spec 052); `CancelTeleportCommand` answers `cancelled = false`
  when nothing is pending (spec `009-commands/teleport-character.md`).
- **Auto hunt settings are concepts, `null` = the server has no such setting** (spec 053): the three core concepts of
  `AutoHuntSettings` are required, every other one nullable, never "off"; there is no capability flag. `AutoHuntDbDto` is
  the complete state, replaced wholesale. The commands (`009-commands/auto-hunt.md`) reply with the state the game
  confirmed (`AutoHuntResult`, `StopAutoHuntResult` with `stopped = false` when nothing ran); Update carries the full
  settings. Refusals carry `reason` (`AutoHuntRefusal.REASON`, an `AutoHuntRefusalReason` name) and, for a settings
  refusal, the concept under `AutoHuntRefusal.FIELD`; `REFUSED_BY_GAME` is the fallback, never a substitute for a
  known reason.
- **Enchant refusals** carry `reason` (`EnchantItemRefusal.REASON`, an `EnchantItemRefusalReason` name; status per
  reason on the enum). `NO_HEADLESS_SESSION` (headless host) replaced `NOT_IN_GAME` in all three refusal enums
  (teleport, auto hunt, enchant), no deprecated copy. `OUTCOME_UNKNOWN` is final: the command is never resent. The
  list reply's `scrollType`, `failureOutcome` and `successChancePercent` are `null` when the host cannot disclose them
  before an attempt. The check names no support item: each target's `supportOptions` carries every fitting support item
  stack with its chance, `null` = not disclosed, the target's own chance is the one without a support item (spec
  `009-commands/enchant-item.md`).
- **Attribute enchant is a batch** (`EnchantItemAttributeCommand.count`): the result carries the success and fail counts
  and the `AttributeEnchantStopReason` (`LIMIT_REACHED` only when the cap cut the batch short); refusals carry `reason`
  (`EnchantItemAttributeRefusal.REASON`, an `EnchantItemAttributeRefusalReason` name), a vocabulary of its own. The
  check answers flat `entries` of item and stone pairs the engine accepts now, `power < nextPower <= maxPower` (spec
  `009-commands/enchant-item-attribute.md`).
- **Augmentation is a roll, then an apply** (OpenSpec capability `app/augmentation-command`).
  `RollItemAugmentationCommand` answers `APPLIED` (nothing to compare, the augmentation is on the item) or `CANDIDATE`
  (the item keeps `previousAugmentation`, the candidate waits); `ApplyItemAugmentationCommand` carries the candidate it
  expects, so an apply never puts on what the player did not see. The check answers flat `entries` of stone and item
  pairs and the pending `candidate`. Refusals carry `reason` (`ItemAugmentationRefusal.REASON`, an
  `ItemAugmentationRefusalReason` name; status per reason on the enum) and `appFee` / `gameFee` where the reason defines
  them. `ItemAugmentation` is compacted in engine order: no option is `null`, never `option1Id = 0`.
- **Equip names a state, use takes one piece** (OpenSpec capability `app/item-use-command`). The client has one packet for
  both and it toggles, so `SetItemEquippedCommand.equipped` is the wanted state and an item already in it is `OK` without a
  packet. `ItemTemplate.equippable` / `usable` are the host's own verdict (`null` = it does not know); a runner refuses
  anything that is not `true`, because the server opens, reads or puts on whatever it is given. Refusals carry `reason`
  (`ItemUseRefusal.REASON`, an `ItemUseRefusalReason` name; status per reason on the enum) and `reuseRemainingMs`.
- **`NxAugmentationCandidates` is the host's only door to the candidate table**: one row per character, `put` upserts,
  `deleteIfRollKey` removes only the row of that roll, `pruneOld(age)` (hosts pass `candidateTtl()`) keeps rows whose roll receipt is open. Same
  rules as the receipts store: `Connection` methods join the host's transaction, every call throws until the schema
  is migrated. The row holds no game rule; validity is the host's.
- **`LIFE_STONE` comes only from the life stone registry record** (`LifeStone.etcItemType()`, derived, not on the
  wire), the same rule as the attribute stones. Contract: OpenSpec capability `gamedata/augmentation-catalog`.
- **Player mail** (`kafka.commands.mail`, capability `app/mail-command`: `openspec/specs/app/mail-command/spec.md`): six owner-scoped commands
  (`SendPlayerMailCommand`, `AcceptMailCommand`, `ReturnMailCommand`, `CancelMailCommand`, `DeleteMailCommand`,
  `ReadMailCommand`); the contract holds only what a game client sees. A command on an existing mail and every lifecycle
  event name it by `domain.mail.MailRef`. The family has one refusal vocabulary: `MailRefusal.REASON` (a
  `MailRefusalReason` name, its javadoc names the `CommandStatus` of each reason) and the numbers under the other
  constants of `MailRefusal`; a reader tolerates an unknown reason, and on a command that spends or moves reads it as an
  unknown outcome, never as a refusal. Events: `kafka.events.mail` (`MailSentEvent` may repeat with more facts, one
  notification per server and `MailRef`; the other five carry `MailRef`), supporting types in `kafka.events.mail.model`
  (`MailContent`, `MailParty`, `MailType`, `MailItemMovement`, `MailDeletionSide`). The sender of a system mail has no id.
- **App fees** (`FeeRules` / `FeeSettings`: `character.itemEnchant.attemptFee`, `character.itemAttribute.attemptFee`,
  `character.itemAugmentation.rollFee`, `mail.sendFee`, `mail.acceptFee`) are
  taken by the host inside the command, in the same unit of work as the action and its receipt (enchant, attribute
  enchant and augmentation roll: after the outcome, for the attempts made, never for an unknown one); a character that cannot
  pay is refused with `INSUFFICIENT_FEE` (the `appFee` extension, a `Fee`) before anything is taken,
  an unknown or non-stackable fee item refuses the paid command with `FEATURE_DISABLED`, never runs it free. The api
  holds no item knowledge (specs `009-commands/enchant-item.md` and the capability `app/mail-command`).
- **Fee standard**: every fee on the wire is `domain.fee.Fee` (`itemTemplateId`, `itemTemplateCount`, both positive; zero
  is `null`) under the names `appFee` / `gameFee` / `<role>AppFee` / `*AppFeePercent` / `acceptedGameFee`; results hold
  the fee actually taken, refusals carry it under the same name (`APP_FEE` / `GAME_FEE`). No bare adena number, no flat
  `itemTemplateId` / `feeAdena` keys. Exception, the percent fee (`PercentFeeRules` / `PercentFeeSettings`:
  `character.shop.buyFee`): `BuyFromShopResult.appFee` and its refusal are a list of `Fee`, empty when nothing was taken. Canon: spec `009-commands/guide.md` § Fees.
- **Class-change refusals** carry `reason` (`ClassChangeRefusal.REASON`, a `ClassChangeRefusalReason` name), a vocabulary
  of their own; `ChangeCharacterClassCommand.clazz` is a `CharacterClassRef`, never a numeric id or a slot. Gson
  bypasses the ref's constructor, so a token this api lacks arrives as a ref whose `clazz` or `tier` is `null`: the host
  checks both parts and refuses such a command with `VALIDATION_FAILED`.
- **Clan divisions belong to the host** (spec 050, command `009-commands/clan-divisions.md`): `ClanDivisionSnapshotEvent`
  (`clan` family, unkeyed) lists every division with its `parts` (`SIEGE` / `EPIC_BOSS` / `RAID_BOSS`, boss `npcId` per list) and every clan
  holding at least one part with the keys of the parts it is `missing`, `complete` as on residence snapshots; the
  division `code` (UPPER_SNAKE, unique per snapshot) is the identifier, `name` is display only. A part is identified by
  its `ClanDivisionPartKey` (`type` + `npcId`, `domain.clan.division`) and names what it opens (`castleIds` on
  `SIEGE`, `npcIds` on a shared boss list). `ChangeClanDivisionsCommand` carries `add` + `remove` part refs
  (`ClanDivisionPartRef`: `code` + key) for one clan (a move is one atomic command, a partial assign too), no
  `idempotencyKey`. The host checks only that divisions and parts exist: allowed combinations are platform policy, no
  game rule in the adapter. Refusals carry `reason` (`ClanDivisionRefusal.REASON`) and the first offending ref under
  `part`.
- **`BanRecord.source` / `BanRef.source` are `String` tokens of the open `BanSource`**, required and non-blank, so a
  Jackson consumer does not fail a whole `BanResult` / `UnbanResult` on a newer token. The source names the id space
  (`STANDARD` = host ban row id, sync entity `ban`; `SHADOW` = char id, sync entity `shadowban`): a ban is source + id.
- **`SendChatMessageCommand.offlineDelivery` is a boxed `Boolean` on purpose**: `null` (a platform older than the
  field) reads as `true`, the old behaviour; a primitive would turn every old command into a refusal. It is the last
  constructor parameter, away from the primitive `ownerVerified`. Refusals carry `reason`
  (`SendChatMessageRefusal.REASON`, a `SendChatMessageRefusalReason` name; status per reason on the enum).
- **Chat delivery is `SendChatMessageResult.targetInGame`, not `recipients`** (spec 009 send-chat-message R34):
  `WHISPER` only, `true` = packet sent to the addressee's game client, `false` = app only, `null` = other channel or
  older host. `recipients` is best-effort telemetry and may be `0`.
- **Chat channels stay strings on the wire** (`ChatMessageEvent.channel`, `SendChatMessageCommand.channel`): a build's
  unnamed channel travels as `ChatChannel.unknownToken(int)` (`UNKNOWN_<int>`), which `ChatChannel.fromToken` reads as
  `null`. `ChatChannel.sendableFromApp()` / `sendableOffline()` are the only list of app-sendable channels.
- **A character's class is a `CharacterClassRef` (token + tier) on every record that names a node of the profession
  tree** (spec 022 §2.4): both parts required, a record without a class carries a `null` ref; a received ref with a
  `null` part names a token this api does not know (Gson skips the constructor). The numeric class id is
  host data and never crosses the wire. A field that names a profession rather than a node (the skill condition
  `characterClasses`) stays a bare `CharacterClass` token. Gd `ClassTemplate` is keyed by its ref + `race`.
- **`CharacterRuntimeDto` must keep exactly ONE constructor.** It binds through implicit
  constructor-parameter names; adding an overload (even a back-compat one) makes creator detection
  ambiguous and consumers silently stop deserializing the whole channel.
- **Presence is encoded by omission.** `CharacterRuntimeDto.online`: `null`/omitted = ONLINE (byte
  budget), explicit `false` = one-shot OFFLINE tombstone, explicit `true` is allowed but redundant.
  Consumers MUST read omitted/`null` as `true`.
- **Clan membership travels only in `ClanDbDto`** (spec 047; `CharacterDbDto` has no clan). `membersComplete = true`:
  `members` replaces the stored composition and `leftCharacterIds` is `null`; `false`: upsert the listed members and
  remove only `leftCharacterIds`; `null` `members` touches nothing. Residence snapshots (`castle`, `fortress`,
  `clanhall`, spec 018) carry the same idea as `complete`: a partial snapshot deletes no residence.
- **`CharacterDbDto.classes` is the full roster, and it does not say which class is active.** Exactly
  one entry is `MAIN`; the class being played is `CharacterDbDto.classId`. Per-class `exp` / `sp` are
  deliberate UNHASHED ride-alongs — read in `mapRow` but absent from `hashedColumns()`, because they
  tick on every kill — so they never trigger a sync event and are only as fresh as the source's last
  full store. The runtime channel carries the live values.
- **`CharacterDbDto.display` null ≠ empty appearance.** `null` = the provider does not sync
  appearance (the consumer keeps what it stored); a present object with `null` fields = "this value is
  unknown / not set" and overwrites. Colors are only what the player set persistently, in RGB — never
  the color a host renders after its own overrides (spec 035).
- **Partition keys are per event TYPE, not per family.** A family can mix keyed and round-robin
  types (`npc`: `NpcDeathEvent` keys on `npcTemplateId`, `NpcRespawnSnapshotEvent` uses `null`). The
  authoritative mapping is one `register(...)` line per type in adapter-core's `EventTypeRegistry` —
  read it there; the same file also holds the `Message-Type` value used for polymorphic dispatch.
- **Augmentation chances are the host's own roll, not a model to replay.** `AugmentationOutcome.chancePercent` is the
  final marginal of one slot; slot marginals are not combinable, and `LifeStone` rejects outcomes of unlisted groups,
  repeats and slot sums over 100. Contract: OpenSpec capability `gamedata/augmentation-catalog`.
- **An `ENCHANT_*` item subtype comes only from the enchant registry record.** `EnchantScroll.etcItemType()` /
  `EnchantSupportItem.etcItemType()` is the one mapping (derived, not on the wire); the host's item-template provider
  reads the same registry object and never computes the value itself. The records validate in the constructor with
  `IllegalArgumentException` (the host skips a rejected record), and the target rules both share live in the
  package-private `EnchantTargets`. Contract: `docs/specs/030-gamedata-sync/enchant-contract.md`.
- **`ATTRIBUTE_STONE` comes only from the attribute stone registry record** (`AttributeStone.etcItemType()`, derived,
  not on the wire), the same rule as the enchant subtypes; an engine attribute stone outside the registry is `NONE`.
  Contract: `docs/specs/030-gamedata-sync/attribute-stone-contract.md`.
- **Shop records are keyed by payload `type` + `id`, not by pk.** A multisell list and a buy list may share an id; the
  entity pk packs `type.ordinal()` with `id` and is diagnostic. `Shop.openers` is a set (a repeated opener is collapsed by the consumer): one shop opens in several
  ways. Contract: `docs/specs/030-gamedata-sync/shop-contract.md`.
- **A shop command names the clicks, not the catalog** (OpenSpec capability `app/shop-command`): `opener` + `path`, replayed
  from the opener on every command. `commands.shop.model.ShopOpener` is not the catalog's `sync.gd.shop.ShopOpener`: it
  takes only `NPC` and `COMMUNITY_BOARD`. `HtmlDialog.html` and the labels of its `buttons` are untrusted. `BuyFromShopResult.appFee` is a list of `Fee`
  (`PercentFeeRules`, one per item template), empty when none; both commands refuse through `BuyFromShopRefusal`
  (`ShopRefusalReason`; status per reason on the enum), and `OUTCOME_UNKNOWN` is final.
- **`SNAPSHOT_COMPLETE count=0` deletes on the platform**: all rows of the entity for that server (reconcile is
  skipped when count != rows received). A gd provider with nothing to give yet must return `null` (burst aborted, no
  marker), never an empty collection. See spec 030 §2.
- **`ConnectContext.io()` / `CommandContext.io()` (binary-breaking for external implementers).**
  `CommandContext.io()` is abstract — any external implementer (test doubles, alternate adapters)
  MUST implement it. `ConnectContext` has one canonical constructor that grows with every capability (`io`,
  `appSessions`, ...): build it with the builder. Blocking IO (JDBC, HTTP) MUST hop onto these
  executors. Sanctioned exception: the db-sync resync handlers resolve cascades synchronously because
  the ack needs the counts, bounded by `ResyncRowsCommand.MAX_PKS`.

## Conventions

- **Enum-like open-string fields are `UPPER_SNAKE_CASE`**; free-form identifiers (effect-handler
  names, icon paths, localized text) stay verbatim. Icon names are emitted as-is — the platform
  lowercases them consumer-side.
- **Item-template references are `itemTemplateId`** (+ `itemTemplateCount`); a concrete item instance
  is `itemId`.
- **Units live in the field name** — `respawnSec`, `reuseDelayMs`, `chancePercent`. Non-physical
  counts / ids stay unsuffixed.
- **Boolean fields carry no `is` prefix.**
- **Vocabularies are enums** (root `CLAUDE.md` → Naming conventions): an open vocabulary gets a lenient
  `fromToken(String)` returning `null` for an unknown token (delegate to `Vocabularies.fromToken(Class, String)`, never a hand-written loop), because hosts MAY publish tokens outside the canonical
  set and consumers must tolerate them. Legacy `WellKnown*` constant classes convert when their family is touched
  ([#33](https://github.com/l2nx/nx-gs-adapter/issues/33)).

## Constraints

- **Java 8 source + target** — no `var`, no `Stream.toList()`, no records, no `Map.of`, no text
  blocks, no switch expressions, no pattern matching. Stream API + lambda + Optional are fine.
- **Zero runtime dependencies** — pure JDK. No Spring, no Lombok, no Jackson, no Gson; JSON binding
  is the consumer's business. One exception: `org.jspecify:jspecify` for `@Nullable` / `@NonNull` —
  `RetentionPolicy.CLASS`, so no runtime cost. Wired as `api(libs.jspecify)` so consumers get the
  annotations transitively and can run their own nullness checking against the wire types.
- **POJOs, not records** (records are Java 14+): final fields, static `builder()`, `equals`/`hashCode`.
  Every multi-field DTO ships a hand-written `Builder`. The all-args constructor of a wire DTO stays public: platform
  consumers deserialize it with Jackson, which needs a visible creator. Producers build through `builder()`.
- **Public API → Javadoc mandatory**, by substance (semantics, units, null-rules, invariants), never
  a restatement of the field name.
- **No framework annotations** — `@Component`, `@JsonProperty`, `@NotBlank` and friends are forbidden;
  the artifact is consumed by both Spring and non-Spring sides.
- **Constructor parameter names are preserved** (`-parameters` javac flag) so parameter-name-binding
  deserializers build the POJOs without annotations.

## Versioning

Slash-namespaced tag `api/vX.Y.Z` releases this module independently. Fallback when no
`-Pnx-gs-adapter-api.version=...` is passed: the literal in this module's `build.gradle.kts`. Release
flow and the breaking-change rule (one release, no `@Deprecated`) live in [`../CLAUDE.md`](../CLAUDE.md). The only
exception is the ban command fields (owner-approved 2026-11-24, `docs/specs/009-commands/ban.md` R13, R14).

## Testing

- **Naming**: `methodName_shouldExpectedBehavior` or `methodName_shouldExpectedBehavior_whenCondition`
- JUnit 5, no Mockito (pure DTOs — nothing to mock)
- Test what builders / `equals` / `hashCode` actually guarantee, not framework code
