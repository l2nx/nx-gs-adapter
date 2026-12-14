# Death, Server-Status & Ratings events

> Owner: @n1rmata

Cross-repo feature. Wire contracts originate in `nx-gs-adapter` (this repo);
platform-side work spans the host integration, `nx-tenants`, `nx-gameservers`,
`nx-social`, and the Kafka topic runbooks in `nx-infra`. The feature is split
into three independently-shippable milestones (A, B, C); each adds a new outbound
event shape plus its platform consumers.

## Summary

Milestone A: the host publishes a `CharacterDeathEvent` on the `character` events family for every death of a player
character: the victim as a `CharacterSnapshot` ([`045`](045-character-snapshot.md)), a typed killer (`killerType`:
`CHARACTER`, `NPC`, `SELF`; the killer character as a second snapshot `killer`, an NPC as `killerNpcId`), how the server
counted a kill by a character (`pvpKillType`, `pvpKillContext`) and the activity the character was in (`activity`, an
`ActivityType`, `null` when none). Consumers decide what to do (nx-social: the death push, boss wording from the gd npc
type of `killerNpcId`; nx-gameservers: stores kills by a character). Milestone B adds the
server start / stop facts, Milestone C the ratings family, Milestone D the store owner's adena on a purchase. A death
that the publisher fails to send is logged and lost; nothing retries it.

## Problem

Three gaps in the host event pipeline, each reproducing or extending behaviour
that the legacy Telegram bot had:

1. **Death** — players who leave a character on an activity (auto hunt, auto
   macro, fishing, an offline activity) want to know the moment that character
   dies, the way the legacy bot pinged them. Without a death event the only "your
   character is in trouble" signal is the involuntary _disconnect_ notification
   (`events.character`, `logoutReason = DISCONNECT`).

2. **Server lifecycle** — operators and players have no in-bot signal that a
   server came up or is going down. The platform only sees periodic population
   snapshots (`events.serveronline`) and a liveness heartbeat; there is no
   discrete "started" / "stopping" fact, no GM-only-startup awareness, and no
   place in the bot's information menu showing uptime / current online split.
   Maintenance restarts (the daily ~06:30 MSK restart) would spam a naive
   start/stop notifier twice a day.

3. **Fisher ratings** — a host may run a fishing championship with a live
   ranked leaderboard, but the ranking never leaves the game server, so the platform cannot store,
   chart, or surface it. More ranked leaderboards (PvP, raids, …) are expected
   later, so the platform-side store must not be fishing-specific.

Audience: players (death + server-status notifications via the Telegram
bot), operators (server-status menu section), and platform-side consumers
(ratings store for future surfaces).

## Requirements

> Sibling feature carrying the wire dispatch plumbing — UNCHANGED by this spec:
> [`messaging`](008-messaging.md) — `MessagingTopics.events.<family>` topic
> addressing, `Server-Id` connection-scoped header, `Message-Type`
> per-record header, UUIDv7 idempotency, host-pushed `NxEvents.publish(...)` +
> `EventTypeRegistry` binding pattern.

### Milestone A — Death event and notification

**Must:**

- [wip] R1. `nx-gs-adapter-api.kafka.events.character.CharacterDeathEvent` MUST
  ship as a new message type on the **existing `character` family** (joining
  `CharacterPresenceEvent`, which is UNCHANGED), making `character` a multi-event
  family dispatched by `Message-Type`. Fields:
  - `UUID eventId` — REQUIRED. UUIDv7; upper 48 bits encode the death
    occurrence timestamp. Platform consumers dedupe on this id.
  - `CharacterSnapshot character` — REQUIRED. The character that died, as it was at
    death ([`045`](045-character-snapshot.md)). `character.characterId` is the partition
    key (8-byte big-endian) so a character's presence + death history land in one
    partition in occurrence order, identical to `CharacterPresenceEvent`.
  - `@Nullable KillerType killerType` — who killed the character (closed enum,
    constant name on the wire): `CHARACTER` (another character; a kill by its pet
    or summon counts for the owner), `NPC` (any NPC; whether it is a raid or epic
    boss consumers resolve from `killerNpcId` against the gd npc template), `SELF`
    (own skill, fall, environment). `null` when the source cannot attribute the
    death.
  - `@Nullable CharacterSnapshot killer` — the killer character at the moment of
    death; set only with `killerType = CHARACTER`.
  - `@Nullable Long killerNpcId` — NPC template id; set only with
    `killerType = NPC`. No killer name on the wire for an NPC: the platform resolves
    it from the template.
  - `@Nullable PvpKillType pvpKillType`, `@Nullable PvpKillContext pvpKillContext` —
    how the server counted a kill by a character and where it happened
    ([`045`](045-character-snapshot.md) R5); set only with `killer`.
  - `@Nullable ActivityType activity` — the activity the character was in at
    death ([`017`](017-character-runtime-activity.md)); `null` when none.

  POJO + hand-written Builder + `equals`/`hashCode`/`toString` + Java-8 source,
  constructor parameter names preserved for Gson `-parameters` deserialization.
  The position lives in each snapshot; the event carries no location of its own.

- [wip] R2. `KillerType` ships as a closed enum. It lives in `domain.world`, shared with `NpcDeathEvent`
  ([`014`](014-events-npc.md); moved there from `kafka.events.character.model` in the `npc` release). The open
  `metadata` map, `WellKnownDeathMetadata`, `WellKnownKillerTypes` and
  `WellKnownFarmModes` were removed in the same api release; the old-to-new value
  table is in [`044`](044-chronicle-agnostic-contract-delivery.md) §3.

- [done] R3. `nx-gs-adapter-core.events.EventTypeRegistry` MUST register
  `CharacterDeathEvent` → family `"character"`, message-type
  `"CharacterDeathEvent"`, partition-key extractor returning `character.characterId` as 8-byte
  big-endian (the same key as `CharacterPresenceEvent`). Host publishes
  through the existing generic `NxEvents.publish(Object)` — no new SPI method.

- [wip] R4. The host MUST publish a `CharacterDeathEvent` from the player
  death path for **every** death of a player character, with or without a client,
  on any activity or none. A death publisher is bound in the host events module's
  `onConnect` / released in `onDisconnect`, alongside the existing character
  presence publisher. The snapshots, `killerType`, `killerNpcId`, the PvP kill type and
  context, and `activity` are resolved on the game thread. Any uncaught `Throwable` is logged at DEBUG and swallowed
  (game-loop safety, identical to the other publishers).

- [todo] R5. `nx-gameservers` `CharacterPresenceEventConsumer` (topic
  `*.gs.events.character`) MUST dispatch on `Message-Type`: a death with
  `killerType = CHARACTER` is stored as a PvP kill (`nx-gameservers/docs/specs/096-pvp-kills.md`),
  every other death is skipped (no-op, not an error).

- [todo] R6. `nx-social` MUST deliver a death notification to the linked
  character's owners, gated by a new per-linked-character toggle:
  - New `LinkedCharacterNotificationType.DEATH`.
  - The character-family consumer dispatches on `Message-Type`; on
    `CharacterDeathEvent` it resolves subscribers with DEATH enabled and sends
    a localized message, reusing the existing `NotificationDispatcher` dedup
    (`tg_notification_dedup`, keyed by `eventId`).
  - DEATH toggle added to the character-notifications menu (the same place
    LOGIN / DISCONNECT / MAIL / PRIVATE_STORE_SALE are toggled).
  - The consumer decides which deaths to push: a death on an activity (the
    `activity` field) is the case players asked for; an attended death in the
    client is the consumer's choice, not filtered by the host.
  - The consumer takes the killer NAME from `killer.name` for `CHARACTER` (falling
    back to `CharacterRepository` by `killer.characterId`); `NPC` → NPC name from `killerNpcId` via the wiki npc-name
    resolver (per subscriber language, inside the render function), and the
    boss wording from the gd npc type of that template. `notifications.yml`
    ru + en + uk templates; PvP/PvE line when the killer resolves, HTML-escaped;
    killer-less generic otherwise.
  - The headline names the activity from `activity` ("Character X died on auto
    hunt" / "…on auto macro"); a death without one falls back to the
    activity-less headline. The dying character's name rides in the headline (it
    must survive the Telegram push preview), so the footer carries only the
    server name.

### Milestone B — Server-status section & start/stop notifications

**Must:**

- [todo] R7. `nx-gs-adapter-api` MUST add two new message types to the **existing
  `serveronline` family** (joining `ServerOnlineSnapshotEvent`, UNCHANGED),
  making it a multi-event family dispatched by `Message-Type`:
  - `ServerStartedEvent` — `UUID eventId` (REQUIRED, UUIDv7) +
    `@Nullable Map<String,String> metadata` carrying `gm_only` ("true"/"false")
    under the `WellKnownServerStartMetadata.GM_ONLY` key.
  - `ServerStoppingEvent` — `UUID eventId` (REQUIRED, UUIDv7) +
    `@Nullable Map<String,String> metadata` carrying the same `gm_only` key
    (`WellKnownServerStartMetadata.GM_ONLY`). No stop-reason on the wire. The
    host always reports `gm_only`; the platform (not the host) decides to mute
    the stop notification for GM-only runs.

  Both POJOs follow the api conventions (builder, Java-8, `-parameters`).
  Partition key `null` (round-robin); consumers group by `Server-Id` and order
  by the UUIDv7 `eventId` timestamp.

- [todo] R8. `nx-gs-adapter-core.events.EventTypeRegistry` MUST register
  `ServerStartedEvent` and `ServerStoppingEvent` → family `"serveronline"`,
  message-types `"ServerStartedEvent"` / `"ServerStoppingEvent"`, partition-key
  extractor returning `null`.

- [todo] R9. The host MUST emit `ServerStartedEvent` once the world is fully
  loaded, stamping `metadata.gm_only` (the host's GM-only startup flag), and
  `ServerStoppingEvent` on the graceful-shutdown path. Wiring
  lives in the host events module.

- [todo] R10. The host MUST suppress emission of **both**
  `ServerStartedEvent` and `ServerStoppingEvent` during the daily maintenance
  restart window, **hard-coded to 06:00–07:00 Europe/Moscow** (server time) in
  the lifecycle publisher. The platform applies no restart-related logic.
  Outside the window, start/stop emit normally.

- [todo] R11. `nx-gameservers` `ServerOnlineEventConsumer` MUST dispatch on
  `Message-Type`:
  - `ServerOnlineSnapshotEvent` → existing online-bucket ingest, UNCHANGED.
  - `ServerStartedEvent` → upsert a new `gs_server_status` row
    (`started_at` from `eventId`, `gm_only` read from `metadata`,
    `status='online'`).
  - `ServerStoppingEvent` → update `gs_server_status` (`status='stopping'`,
    `stopped_at`).

  New Liquibase migration creates `gs_server_status`
  (PK `(tenant_id, server_id)`), watermark-gated by `eventId` timestamp so
  out-of-order/replayed records do not regress state.

- [todo] R12. `nx-social` MUST add a **"Статус сервера"** section to the
  information menu (`InfoMenuHandler` / `InfoMenuRenderer` hub), mirroring the
  existing Events / Bosses / Castles sections:
  - Display: 🟢/🔴 status, uptime (`now − started_at`), and current online by
    bucket (`TOTAL` / `UNIQUE` / `OFFLINE_TRADE` / `FISHING`, plus `APP` / `OFFLINE_FISHING`).
  - Data read directly from the shared `nexus` DB via new read-only adapters:
    `gs_server_status` (status / started_at) + the existing online-bucket
    table(s) populated by `ServerOnlineIngestor`.
  - A 🔔/🔕 toggle for START/STOP notifications, persisted via the existing
    `ActivitySubscriptionService` under a new `ActivityType.SERVER_STATUS`
    (server-scoped `activity_key`, e.g. the serverId).
  - Gated by a new `MenuFeatures` flag `info-server` (default OFF) — see R26.

- [todo] R13. `nx-social` MUST deliver server START/STOP notifications via a
  **new event-driven path** (the existing time-driven `ActivityNotificationScheduler`
  does not fit push events):
  - A new Kafka consumer on the `*.gs.events.serveronline` family filtering
    `ServerStartedEvent` / `ServerStoppingEvent` (ignoring snapshots), fanning
    out to `SERVER_STATUS` subscribers of that server.
  - **Both STARTED and STOPPING notifications MUST be suppressed when
    `gmOnly = true`** (read from the event `metadata`, regardless of the
    subscriber's toggle) — GM-only runs are operator tests with frequent
    restarts. The filter lives on the platform (telegram), not in the host:
    the host always emits both facts with `gm_only` stamped.
  - Dedup by `eventId` (reuse the notification dedup machinery).
  - `info.yml` ru/en/uk templates for server up / server down (legacy copy:
    start = "update the client" reminder, stop = "23 техника устанавливают
    обновления").

- [todo] R26. The whole server-status feature MUST be gated by a new per-bot
  `MenuFeatures` flag `info-server`, **default OFF**. It gates all three entry
  points: the "📡 Статус сервера" hub button, the SS/TS section callbacks
  (bounce when off), and the event-driven START/STOP notifier (skip when off).
  Implemented as a flat sibling flag (config key `info-server`), not a nested
  `info.server`, so the live `bots.yml` `info: true` binding is not broken and
  no config-shape migration is required. Ships to prod OFF; flipped to `true`
  after review.

### Milestone C — Fisher ratings sync

> ⚠️ **SUPERSEDED (2026-06-17).** This events-based `ratings` family (`RatingSnapshotEvent` /
> `RatingEntry` under `kafka.events.ratings`) has been **removed**. Ratings now sync per-character via
> the db-sync CDC stream — `kafka.sync.db.rating.RatingDbDto` on `<tenant>.gs.sync.db.rating` — with
> rank computed at read time. See the generic-ratings design spec in
> `nx-gameservers/docs/specs/007-generic-ratings-sync-design.md`. The milestone
> below is kept for history only; the DTOs it references no longer exist.

**Must:**

- [todo] R14. `nx-gs-adapter-api` MUST ship a **new `ratings` family** under
  `kafka.events.ratings`:
  - `RatingSnapshotEvent` — `UUID eventId` (REQUIRED, UUIDv7),
    `String ratingType` (REQUIRED, open string), `List<RatingEntry> entries`
    (REQUIRED, full ranked snapshot).
  - `RatingEntry` — `long characterId`, `long score`, `int rank`. No character name
    (platform joins `gs_characters`).
  - `WellKnownRatingTypes` constants class: `FISHING = "fishing"` (the first
    ranked leaderboard; future rating types add constants here without an api
    release).

  POJOs follow api conventions (builder, Java-8, `-parameters`). Partition key
  `null` (round-robin); full-snapshot semantics, ordered per-server by the
  UUIDv7 `eventId` timestamp.

- [todo] R15. `nx-gs-adapter-core.events.EventTypeRegistry` MUST register
  `RatingSnapshotEvent` → family `"rating"`, message-type
  `"RatingSnapshotEvent"`, partition-key extractor returning `null`.

- [todo] R16. `nx-tenants` `AdapterController.connect()` MUST add
  `"rating" → "{slug}.gs.events.rating"` to the `messagingTopics.events` map,
  so `/connect` advertises the new family to adapters. This is the only change
  that requires a `/connect` contract addition in this spec (Milestones A and B
  reuse existing families). Wire family / topic is singular `rating` (the Java
  package is `events.ratings`).

- [todo] R17. `nx-infra` MUST provision the `rating` topic in **both** places:
  - Add `"gs.events.rating"` to the `STANDARD_TOPICS` array in
    `komodo/l2nx/prod-kafka/scripts/create-tenant.sh` so new tenants get it on
    creation.
  - Document the per-tenant `gs.events.rating` topic in the per-tenant
    Kafka runbooks (prod: 2 partitions, 3h retention; dev: 1 partition,
    1h retention), each with the `docker exec … kafka-topics --create` runbook
    command, matching the existing per-family sections.

- [todo] R18. The host MUST publish a `RatingSnapshotEvent` every 1 minute
  via a new `RatingSnapshotPublisher` (scheduled `scheduleAtFixedDelay`, bound in
  the host events module), reading the top 1000 of its fishing championship,
  mapping each `SnapshotEntry{rank, characterId, name, points}` → `RatingEntry`
  (dropping `name`, `points` → `score`), publishing with
  `ratingType = WellKnownRatingTypes.FISHING`. Fewer than 1000 active fishers
  yields a shorter list. Game-loop safety identical to the other publishers.

- [todo] R19. `nx-gameservers` MUST add a `rating` domain slice with a new
  `RatingsEventConsumer` (group `nx-gameservers-events-ratings`) that scope-
  replaces a **single unified** `gs_ratings` table on each snapshot:
  - Columns: `tenant_id`, `server_id`, `rating_type`, `char_id`, `score`,
    `rank`, `updated_at`. PK `(tenant_id, server_id, rating_type, char_id)`.
  - Replace is scoped to `(tenant_id, server_id, rating_type)` and
    watermark-gated by the `eventId` timestamp (stale snapshots ignored).
  - Character names resolved by JOIN to `gs_characters` on read — never stored
    in `gs_ratings` (consistent with the shared-DB no-snapshot convention).
  - New Liquibase migration creates `gs_ratings`.

### Milestone D — Private-store current-adena in trade notification

**Must:**

- [todo] R23. `nx-gs-adapter-api` MUST ship the enum `PrivateStoreMetadataKey` in
  `events.privatestore.model` with `STORE_OWNER_ADENA` (wire key `store_owner_adena`, via `key()`). The
  existing `PrivateStorePurchaseEvent.metadata` map carries it; no new field.

- [todo] R24. The host's private-store purchase publisher MUST stamp
  `metadata.store_owner_adena` = the **store-opener's** adena balance after the
  deal closed (decimal string). Store-opener = `ASK ? seller : buyer` (ASK = sell
  store opened by the seller; BID = buy store opened by the buyer) — i.e. the
  notification recipient. Read via `Player.getAdena()` at publish time.

- [todo] R25. `nx-social` `PrivateStoreEventsConsumer` / formatter MUST read
  `metadata.store_owner_adena` and append a "current adena" line to the trade
  notification (the recipient's balance now, since CDC character sync lags).
  ru/en/uk keys; line omitted gracefully when the key is absent.

- [todo] R26. **Fee metadata of the purchase event** (design, not released; commands side in
  [`009-commands/catalog.md`](009-commands/catalog.md) › Breaking changes of this release).
  `PrivateStoreMetadataKey` MUST add `BUYER_APP_FEE_ADENA` (`buyer_app_fee_adena`),
  `BUYER_APP_FEE_PERCENT` (`buyer_app_fee_percent`), `SELLER_APP_FEE_ADENA` (`seller_app_fee_adena`) and
  `SELLER_APP_FEE_PERCENT` (`seller_app_fee_percent`) (decimal strings, percent in whole percent; the market fee is always adena). The buyer fee
  is the burned surcharge on top of the lot price (platform buys only); the seller fee is withheld from
  the seller's proceeds and burned, on every sale from a store that carries a seller fee, in-game
  purchases included. Both are recorded per deal because the rates are platform configuration; the parsers read the adena entry as `Fee` (`PrivateStoreMetadata.sellerAppFee` / `buyerAppFee`, `null` when absent, unusable or `0`) and the percent entry as `Integer` (`sellerAppFeePercent` / `buyerAppFeePercent`), and reject a negative percent; `sellerAppFeePercent` also rejects one above `100` (proceeds cannot go negative), so the platform never stores it. The
  host stamps the seller fee from both the platform-buy path and the
  in-game purchase path. The `seller_app_fee_*` keys are omitted (not written as `0` or
  blank) when the store has no seller fee. The old `TAX_ADENA` (`tax_adena`) and `TAX_PERCENT` (`tax_percent`) constants are removed
  in the same release (a rename, no fallback).

- [todo] R27. **Buyer fee of an app buy store.** On every fill of a buy store started by `StartPrivateStoreBuyCommand` that
  carries a `buyerAppFeePercent` (a BID deal), the host MUST stamp `buyer_app_fee_adena` and `buyer_app_fee_percent` (the keys of the fee-metadata requirement, "Fee metadata of the purchase event")
  into `PrivateStorePurchaseEvent.metadata`: the store owner is the buyer and pays the burned surcharge on top of the
  listed price, so R26's "platform buys only" widens to "platform buys and fills of an app buy store". The keys are
  omitted when the store has no fee. A fill of an app buy store carries `source` `CLIENT` (no app command sells into a
  store yet). `nx-gs-adapter-api` MUST add `PrivateStoreMetadata.buyerAppFee(metadata)` and `buyerAppFeePercent(metadata)`, symmetric to the seller ones, returning
  the same `Fee` / `Integer` as the seller fee. The host re-validates
  the start (duplicate `itemTemplateId` is `DUPLICATE_ITEM_TEMPLATE_ID`; `Σ(count * priceAdena)` or the fee beyond its adena
  limit, computed exactly, is `ADENA_OVERFLOW`). Command side:
  [`009-commands/catalog.md`](009-commands/catalog.md) › `StartPrivateStoreBuyCommand`.

**Should:**

- [todo] R20. Death-notification template SHOULD distinguish PvP (`CHARACTER`)
  from PvE (`NPC`) killers when `killerType` is present, for a richer message;
  absent type falls back to a generic death line.

**Could:**

- [todo] R21. Death history beyond kills by a character (deaths by an NPC, `SELF`)
  in nx-gameservers — no consumer yet; kills by a character are stored
  (`nx-gameservers/docs/specs/096-pvp-kills.md`).
- [todo] R22. Additional rating types (PvP, raid contribution) on the same
  `ratings` family / `gs_ratings` table — the schema is built for it; no further
  api changes needed beyond a new `WellKnownRatingTypes` constant.

**Non-goals:**

- **Filtering deaths in the host.** The host reports every death; which ones
  reach a player is the consumer's rule. "Only unattended deaths" was the first
  contract and was reversed (owner, 2026-12-02): it baked one consumer's rule into
  every host and lost the deaths other consumers need (reconstructed, unconfirmed).
- **New `/connect` families for death or server-status.** Both ride existing
  families (`character`, `serveronline`) as new message types — no `/connect`
  change. Only `ratings` is a new family.
- **Platform-side restart-window logic.** The maintenance-window suppression is
  entirely the host's responsibility (R10). The platform never special-cases
  restart times.
- **Server-status broadcast to a fixed ops channel.** Server start/stop
  notifications are per-user opt-in via the menu toggle, not a channel broadcast.

### Edge cases

- **Death during reconnect.** The `NxEvents` façade has stable identity
  across reconnect; a death event built before reconnect and published after
  lands on the freshly-reconnected producer (existing AtomicReference swap).
- **Hard crash (no graceful shutdown).** `ServerStoppingEvent` is not emitted;
  liveness falls to the existing heartbeat-timeout mechanism. The bot's
  STOP notification therefore covers graceful shutdowns only — acceptable, as a
  crashed server has no JVM to emit anything.
- **GM-only startup.** `ServerStartedEvent` is still emitted (with `gmOnly=true`)
  and still upserts `gs_server_status` so the menu shows accurate status/uptime;
  only the bot's _notification_ is suppressed.
- **Start/stop inside the maintenance window.** No events emitted at all, so the
  menu's `status` may briefly lag reality during the daily restart — acceptable;
  the next snapshot/heartbeat reconciles.
- **Fewer than 1000 fishers / empty leaderboard.** Snapshot carries a shorter
  (possibly empty) `entries` list; nx-gameservers scope-replace empties the
  `(server, fishing)` slice — no stale rows linger.
- **Ratings replay / out-of-order snapshot.** Watermark gate on `eventId`
  timestamp discards a snapshot older than the last applied one.
- **`FishingChampionship` cache size.** `snapshotCurrentTop` caches only the top
  100 (`_cachedTop100`); requesting 1000 forces a rebuild from `_current`
  (a `values()` copy + partial sort) each tick. Bounded and acceptable at the
  1-minute cadence.
- **Death event on the `character` topic seen by nx-gameservers.** Must be
  skipped, not parsed as a presence event (R5) — otherwise the presence ingest
  would error on the unknown shape.

## Open questions

- [resolved, reversed 2026-12-02: the adapter first emitted only unattended
  deaths classified by `metadata.farm_mode`; it now emits every death with a
  typed `activity` ([l2nx/nx-gs-adapter#76](https://github.com/l2nx/nx-gs-adapter/issues/76)).]
- [resolved: death + server-status ride existing `character` / `serveronline`
  families as new message types; only `ratings` is a new family — user
  confirmed.]
- [resolved: GM_ONLY carried in `ServerStartedEvent.metadata` (`gm_only`), bot
  suppresses the start notification; maintenance restart suppressed at source by
  the host, window hard-coded 06:00–07:00 MSK (no config knob) — user
  confirmed.]
- [resolved, reversed 2026-12-02: killer info lived in `CharacterDeathEvent.metadata`
  (`killer_type` monster/player/boss/self + `killer_id`); it is typed again as
  `killerType` (`CHARACTER` / `NPC` / `SELF`), the boss distinction moved to consumers
  via the gd npc type. The same day `killerId` split into the killer snapshot `killer`
  and `killerNpcId`, so the character id is not carried twice ([`045`](045-character-snapshot.md)).]
- [resolved: private-store trade notifications carry the store-opener's post-deal
  adena in `PrivateStorePurchaseEvent.metadata` (`store_owner_adena`) so the bot
  can show current balance ahead of the lagging CDC sync — user requested
  (Milestone D).]
- [resolved: server start/stop notification is a per-user toggle inside a new
  "Статус сервера" info-menu section (uptime + online buckets), mirroring
  Events/Castles/Bosses — user confirmed.]
- [resolved: ratings is a unified `gs_ratings` table with a `rating_type`
  discriminator (open string, `WellKnownRatingTypes`), not a table per rating —
  user confirmed.]
- [resolved: `RatingEntry` carries no `charName`; source stamps `rank`; top 1000;
  `ratingType` value is `"fishing"` (`WellKnownRatingTypes.FISHING`) — user
  confirmed.]
- [resolved: GM-only source is the host's GM-only startup flag; fisher leaderboard
  source is the host's fishing championship top-N snapshot — confirmed.]
- [resolved: `ratings` goes in BOTH `create-tenant.sh` `STANDARD_TOPICS` AND the
  per-tenant `.md` runbook docs — user confirmed.]
- [ ] `gs_ratings` `score` column type: `BIGINT` assumed (championship `points`
      is a `long`); confirm during planning.

## Links

- Sibling feature (events runtime + per-family fanout):
  [`docs/specs/008-messaging.md`](008-messaging.md)
- Reference family + publisher pattern (snapshot-style, host-pushed):
  [`docs/specs/011-events-online-snapshot.md`](011-events-online-snapshot.md)
- Reference family + publisher pattern (multi-event family, discrete fact +
  snapshot), same killer scheme: [`docs/specs/014-events-npc.md`](014-events-npc.md)
- nx-tenants `/connect`:
  `app.l2nx.tenants.api.rest.adapter.AdapterController.connect()`
- Kafka topic runbooks: `nx-infra/komodo/l2nx/{prod,dev}-kafka/tenants/`
  </content>
  </invoke>
