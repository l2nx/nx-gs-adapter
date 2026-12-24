# CLAUDE.md

Guidance for Claude Code (claude.ai/code) when working in this repository.

This file is a **map plus the non-obvious**: where things live, which invariants are not
negotiable, and which traps have already been paid for. It deliberately does **not** restate wire
contracts, DTO fields, or class structure — those live in the code and in `docs/specs/`
(index: [`docs/CLAUDE.md`](docs/CLAUDE.md)). A doc that mirrors code always drifts.

## First principle: a multi-tenant interface for any build

The adapter is the platform's interface to **any** game-server build (L2J / Lucera / Essence and forks), not to one
host. Every wire and SPI decision is checked against "how does a different build, with no tenant ingester of its
own, fill this".

- **The wire describes the game, not an engine.** Canonical vocabularies (skill types, effect categories,
  conditions, stats, skill-tree kinds, ...) are enums in `nx-gs-adapter-api`; each host provider maps its engine's
  tokens into them and sends the raw token alongside. Platform consumers never learn engine-specific tokens.
- **Cover everything the engine loads, presentation included** (names, descriptions, icons). A tenant without a
  custom ingester must still get a complete catalog; a tenant ingester only adds what the engine never loads
  (client patch).
- **No single-build assumptions in the contract**: enchant-route numbering, the base level of enchant chances,
  the set of skill trees, which fields exist. What a build lacks is `null`; consumers degrade, they don't break.
- **Every model must fit both HighFive and Essence.** This is a policy for the whole adapter, not for one feature:
  every DTO, enum, SPI and module is designed and reviewed against both lines, so a new tenant on another build
  needs only its host provider, not adapter changes. Check against public open-source builds of both lines, not
  only the host at hand. A vocabulary value is a general L2 concept from either line; build customs stay raw.
- **Proactively look for parts that would not fit another build.** When working in any area, check its existing
  contracts for single-build assumptions and propose a refactor; record each finding as an issue with a
  `docs/TODO.md` line.
- **The gd contracts are living docs.** Any change to the `Stat` enum updates `docs/specs/020-stats/` (`tokens.md` for
  a constant); any change to the `gd.skill` DTOs or the skill vocabulary enums updates
  `docs/specs/030-gamedata-sync/skill-contract.md`, and any change to the `gd.itemoption` / `gd.augmentation` DTOs or
  their enums, or `EtcItemType.LIFE_STONE`, updates the OpenSpec capability `gamedata/augmentation-catalog`
  (`openspec/specs/gamedata/augmentation-catalog/spec.md`, through a change), and any change to the `gd.fishing*` DTOs
  updates `docs/specs/030-gamedata-sync/fishing-gear-contract.md`, and any change to the `gd.location` DTOs updates
  `docs/specs/030-gamedata-sync/location-contract.md`, and any change to the `gd.enchant` DTOs, `ItemType` or the
  enchant constants of `EtcItemType` updates `docs/specs/030-gamedata-sync/enchant-contract.md`, and any change to
  the `gd.attribute` DTO, `AttributeStoneType` or the attribute constants of `EtcItemType` (`ATTRIBUTE_STONE`,
  `ATTRIBUTE_CHANGE_ITEM`) updates
  `docs/specs/030-gamedata-sync/attribute-stone-contract.md`, and any change to the `gd.shop` DTOs or the `domain.shop`
  enums updates `docs/specs/030-gamedata-sync/shop-contract.md`, in the same commit.
- Platform storage follows meaning, not the writer: see `nx-gamedata/CLAUDE.md` → first principle.
- **The adapter is transport plus a generic session engine: no game rules live in it.** The engine (spec 038) owns
  the session table, idempotency, `active_ms`, end by time, the restore and one session per character / one character
  per spot; it never decides who may start. Game rules (cooldowns, per-account or per-device limits, duration bounds)
  are host rules; a policy the platform decides per tenant (a maximum fee percent, a price range) stays on the
  platform. A DTO validates only what makes the value meaningful on the wire (non-null where required, a percent is not
  negative, an id is positive, a product does not overflow); the host guards its engine's invariants (adena limit,
  inventory, arithmetic). A business rule found in the api is a bug.
- **The adapter owns the app settings file `l2nx-app.properties`** (spec 038 R20, package `core.appsettings`; the
  reference file with every key is in the repo root): key catalog, defaults, whole-file validation, hot reload, the
  settings snapshot; the host reads the values typed through `NxAppRules`. A key enters it only when it is
  tenant-agnostic; host-only rules stay in the host's own config. A catalog change updates the reference file in the
  same commit (`AppSettingsFileTest` fails otherwise).
- **Every hwid / IP crossing the wire passes `ClientIdentifiers`** (`nx-gs-commons`, spec 038 R22):
  placeholders (`N/A`, `0`, `-`, ...) become `null` at the boundary. A new hwid or IP field joins the list in 038.

## Workflow

- Always confirm before creating or modifying files — never write code without user approval
- Keep `CLAUDE.md`, `README.md`, and `docs/` in sync with code changes
- Do not run `compile`/`build` after every change — only when explicitly asked or all changes are
  complete

## Project

`nx-gs-adapter` is the multimodule Gradle project hosting the runtime modules of the L2NX
game-server adapter. The adapter embeds into the JVM of a game-server core (L2J / Lucera / Essence
and forks), connects to the L2NX platform via outbound HTTPS, and synchronizes data via Kafka.

Design lives per feature in `docs/specs/NNN-<feature>.md` (or `docs/specs/NNN-<feature>/spec.md`
when a feature carries companion docs). `NNN` is a zero-padded sequential id; the index is
[`docs/CLAUDE.md`](docs/CLAUDE.md) and any spec change updates it in the same pass.

## Modules

| module                          | package root                            | what it is                                                                                                                                                                                                  | primary specs                          |
| ------------------------------- | --------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------- |
| `:nx-gs-adapter-api`            | `app.l2nx.gs.adapter.api`               | wire contracts (REST + Kafka DTOs) and the SPI tiers. Zero runtime deps.                                                                                                                                    | see `nx-gs-adapter-api/CLAUDE.md`      |
| `:nx-gs-commons`                | `app.l2nx.gs.commons`                   | shared utilities for adapter modules and tenant providers                                                                                                                                                   | —                                      |
| `:nx-gs-kafka`                  | `app.l2nx.gs.kafka`                     | lightweight Kafka client facade (producer/consumer, static headers)                                                                                                                                         | 008-messaging                          |
| `:nx-gs-adapter-core`           | `app.l2nx.gs.adapter.core`              | runtime: config, `/connect`, heartbeat, module discovery, events, commands, the app-session engine (built-in module `app-sessions`), settings sync (built-in module `settings`), the command-receipts and augmentation-candidate stores | 001, 002, 008, 009, 011, 038, 040, 041 |
| `:nx-gs-db-sync-core`           | `app.l2nx.gs.db.sync`                   | DB-sync module: CRC32 two-phase CDC engine over the Tier-2 schema SPI                                                                                                                                       | 003, 004, 005, 007, 012, 021           |
| `:nx-gs-runtime-sync-core`      | `app.l2nx.gs.runtime.sync`              | runtime-sync module: in-memory snapshot+diff over the Tier-2 state SPI                                                                                                                                      | 006-runtime-sync                       |
| `:nx-gs-gd-sync-core`           | `app.l2nx.gs.gd.sync`                   | gd-sync module: static game-data catalog snapshots                                                                                                                                                          | 030-gamedata-sync                      |
| `:nx-gs-db-migrations`          | `app/l2nx/gs/db/migrations` (resources) | Liquibase changelog of the adapter-owned `l2nx_*` tables; no code                                                                                                                                           | 037-schema-migrations                  |
| `:nx-gs-db-migrator-liquibase5` | `app.l2nx.gs.db.migrator.liquibase5`    | `SchemaMigrator` on Liquibase 5.x, Java 17; `liquibase-core` is `compileOnly`, the host brings it                                                                                                           | 037-schema-migrations                  |
| `:nx-gs-log`                    | `app.l2nx.gs.log`                       | internal logging facade — NOT published, bundled into the jars above                                                                                                                                        | —                                      |

**Wire protocols** live in `protocols/`, one folder per protocol with its parts inside (`game/p557/packet`), next to the
shared `protocols/codec`; capability `adapter/wire-protocol` (`openspec/specs/adapter/wire-protocol/spec.md`). The Gradle project name
is the artifact id (`:l2-protocol-game-p557-packet`), not the folder path. A packet record carries the client's own name of the packet with its
direction letter (`S_USER_INFO` → `SUserInfo`), the opcode constant the same name without the letter. The codec and the `packet` modules never
depend on an adapter module, and no Java 8 module depends on any of them. Platform commands are played through the packets by
scenarios (capability `adapter/command-scenario`): the contract in `game/scenario`, one scenario per command in the protocol's
`mapper`, next to its `packet`; these two kinds depend on `:nx-gs-adapter-api`. Html of the game's dialogs is read, clicked and sanitized only through
`game/html` (`L2Html`, capability `app/html-dialog`), by scenarios and by the platform alike. Their shared build is `build-logic/`. `nx-l2` still builds its own copy of them until
[nx-l2#259](https://github.com/l2nx/nx-l2/issues/259); new `p557` records land here only.

Every published `nx-gs-*` module shadow-includes `:nx-gs-log`. Library code never imports SLF4J directly:
the facade auto-detects it by reflection and falls back to console output.

SPI tiers: Tier-1 `AdapterModule` (a module), Tier-2 the per-domain provider SPIs the host
implements (`DbSchemaProvider`, `RuntimeStateProvider`, the gd catalog providers, `OfflineSessionHost`), Tier-3
`JdbcConnectionSource`, plus `SchemaMigrator` (implemented by the adapter's own wrapper module, not the host). All of
them are declared in `:nx-gs-adapter-api` so a host provider depends on the contracts artifact alone.

**Planned external Tier-1 consumer.** `nx-sac-agent-adapter` (repo `nx-sac`) is planned to implement
`AdapterModule` from outside this repository. Today the SAC packet-capture agent is started by the
host itself (`nx-sac/docs/specs/003-sac-agent.md` §11) and does not
depend on the adapter. Once it lands it uses the module lifecycle only — its Kafka producer, queue
and thread are its own. Keep Tier-1 SPI changes backwards compatible or coordinate with that spec.

## Cross-cutting gotchas

Things that cost time to learn and are not visible from the code you are editing:

- **`ConnectContext.io()` / `CommandContext.io()` is mandatory for blocking IO.** JDBC / HTTP must
  hop onto the adapter IO pool — never the game thread, never the Kafka consumer thread. Sanctioned
  exception: the db-sync resync handlers resolve cascades synchronously because the ack reply needs
  the counts, and `ResyncRowsCommand.MAX_PKS` bounds the stall.
- **Capability façades survive reconnect.** `NxEvents` / `NxCommands` handed out via
  `ConnectContext` hold an `AtomicReference` swapped to the live publisher on every reconnect, so
  host modules cache the reference once at `start()` and never re-acquire it.
- **The host registers its game-thread executor via `NxAdapter.hostExecutor(Executor)` BEFORE
  `start()`** — that is what backs `ctx.host().sync(...)` hops in command handlers.
- **A `Message-Type` binds once per handshake.** `ctx.commands().on(...)` throws for a taken type (same class or same
  simple name), and the command registry starts empty on every handshake because `onConnect` reruns on new module
  instances. A module that goes `FAILED` loses every binding it registered, and the commands consumer starts only after
  every module has connected and started, so nothing is polled into a half-filled registry. A host's own command
  classes carry a host-specific prefix. The commands consumer group is `<commandsTopic>.<serverSlug>` for every host
  type, and a topic outside the tenant prefix disables commands. See 009 R9, R10, R16, R17.
- **Events drop-policy defaults to `newest`** (drop the incoming envelope on overflow, preserving
  queue order). `oldest` is still selectable but over-counts `dropped-total` under multi-producer
  contention: the displaced envelope is counted on the eviction path even when concurrent enqueuers
  race for the same slot.
- **JDBC fetch-size is dialect-dependent and silently wrong if ignored.** MySQL Connector/J
  (`jdbc:mysql:`) honours only `Integer.MIN_VALUE` streaming for large result sets; MariaDB
  Connector/J 3.x rejects a negative `fetchSize` and needs `useCursorFetch=true` in the URL for a
  true server-side cursor; Postgres and others take the configured value as a cursor-batch hint.
  The engine auto-detects from the URL.
- **SQL identifiers are validated, not quoted.** Everything passed through `EntityMapping` /
  `PrimarySource` / `ChildSource` — plus `entityName()` and `schemaName()`, which are interpolated
  into the on-disk snapshot path — must match `^[A-Za-z_][A-Za-z0-9_]{0,63}$`. Schema-qualified or
  quoted names are rejected at engine start.
- **Two adapter JVMs must not share a snapshot dir.** db-sync takes a `FileChannel.tryLock` on
  `<persist.dir>/.lock`; losing it puts the module in `FAILED` rather than corrupting snapshots.
- **runtime-sync emits no tombstone on logout.** "Permanently gone" is db-sync's semantics; the
  runtime channel only carries volatile state.
- **The adapter owns its `l2nx_*` tables.** Their DDL lives only in the `nx-gs-db-migrations` changelog: append-only
  changesets, new ones as formatted SQL files the XML root includes (a `dbms:` changeset per engine family where
  PostgreSQL, MariaDB and MySQL differ), adoption guards for tables a host created before. A game-server
  `start()` migrates on the connect thread before connecting and goes `FAILED` on error; a host reading those tables
  in its own boot calls `NxAdapter.migrateSchema()` first (once per JVM). See 037.
- **The prefix is not ownership: a host may keep its own `l2nx_*` tables through its OWN Liquibase changelog** with its
  own history tables (`l2nx_host_databasechangelog` / `l2nx_host_databasechangeloglock`, for example). The adapter
  never reads or touches the host's changelog or its tables; the host never touches the adapter's changelog, its
  history tables or the tables it creates, and never reuses an adapter table name. See 037 R10.
- **The host never touches an adapter-owned `l2nx_*` table itself.** Command receipts go through
  `NxAdapter.commandReceipts()` (`NxCommandReceipts`): no SQL and no table names in the host. Operations taking a `Connection` join the host's
  transaction; every call throws until `migrateSchema()` has succeeded, never a silent no-op. See 040. Augmentation
  candidates follow the same rules through `NxAdapter.augmentationCandidates()` (`NxAugmentationCandidates`, OpenSpec
  capability `app/augmentation-command`); the host prunes them next to the receipts.
- **The app-session engine boots before the platform connect.** Right after the schema migration, on the connect thread,
  so `NxAdapter.appSessions().onClientLogin(...)` finds a character's open session even while the platform is down;
  presence events of that window are buffered until the `app-sessions` module connects. The restore runs only once the
  module has started AND the host has called `NxAppSessions.hostReady()` (its world loaded), whichever comes last; no
  timer, no fallback, so a host that never calls it never gets its sessions back.
  The engine calls `OfflineSessionHost` from IO threads and blocks on it: the host hops to its game thread itself, and
  `onClientLogin` must not run on the thread those hops target unless they run inline. A type state the placement
  changed goes back in `OfflineSessionPlacement.placed(spotId, typeState)` and is stored with the spot; an
  `updateTypeState` on the engine's thread inside a host callback of the same session runs inline (from a hop it
  queues behind the callback: do not wait for it there). A `PENDING` login outcome means
  the host refuses that login with "try again". The engine holds at most half of `l2nx.io.workers` at once (restore
  batches are capped to it), and a session end the table refused is retried until it lands, the character staying busy
  meanwhile. See 038.
- **Runtime sync waits for the host.** Ticks start only after the module start and `NxAdapter.runtimeSync().hostStarted()`,
  whichever comes last; no timer, no fallback, so a host that never calls it sends no runtime data. See 006 R14.
- **A failure of the `result` column never ends a session.** The engine logs and counts it: a failed read means
  `partial`, a failed clear a stale block. See 043.
- **`SNAPSHOT_COMPLETE` is a reconcile point.** A provider that is not ready returns `null` (burst
  aborted, nothing reconciled; a `null` lasting past the readiness window is an ERROR); a registered
  provider whose catalog is legitimately empty returns an empty collection — a `count=0` marker, on
  which the platform deletes all rows of the entity for that server (030-gamedata-sync §7). So an empty
  collection from a host that is still loading wipes the catalog until the next burst: return `null`
  until ready. See 030-gamedata-sync §2, §7.

## Threading model

Adapter-owned threads (all daemon — never block JVM exit):

| Thread name                 | Count        | Purpose                                                                                                                                                                 |
| --------------------------- | ------------ | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `nx-adapter-connect`        | 1            | `POST /connect` + reconnect retries (±25% jitter)                                                                                                                       |
| `nx-adapter-heartbeat`      | 1            | Periodic heartbeat POSTs                                                                                                                                                |
| `nx-gs-kafka-shutdown`      | 1            | JVM shutdown hook                                                                                                                                                       |
| `nx-gs-kafka-health`        | 1            | Persistent `AdminClient.describeCluster` health ticks                                                                                                                   |
| `nx-events-publisher`       | 1            | Bounded-queue fan-out for `NxEvents`                                                                                                                                    |
| `nx-commands-consumer`      | 1            | Kafka poll + dispatch for `NxCommands`                                                                                                                                  |
| `nx-commands-deferred`      | 0-1          | Publishes deferred replies + expiry timer (lazy)                                                                                                                        |
| `nx-io-N`                   | configurable | Adapter-owned IO pool (`ctx.io()` for JDBC/HTTP hops)                                                                                                                   |
| `nx-cdc-pool-<schema>-N`    | configurable | Shared CDC engine pool (db-sync, all entities)                                                                                                                          |
| `nx-runtime-sync-pool-N`    | configurable | Shared runtime-sync engine pool (all entities)                                                                                                                          |
| `nx-gd-sync-scheduler`      | 0-1          | gd-sync host-readiness polling + periodic resync                                                                                                                        |
| `nx-app-sessions-scheduler` | 0-1          | App-session restore batches, end-by-time timers, session-result checkpoint timers, `active_ms` flush tick with the republish of unacknowledged ends, 60 s open-sessions snapshot (work hops to `nx-io-N`) |
| `nx-app-sessions-stop`      | 0-1          | One batched write of the running results at a graceful stop, apart from the IO pool                                                                                     |
| `nx-app-settings-watcher`   | 0-1          | Polls `l2nx-app.properties` (~5 s, by content) and swaps in a valid file (game server only)                                                                             |
| `nx-settings-tick`          | 0-1          | 5-minute unconditional resend of every settings snapshot (work hops to `nx-io-N`)                                                                                       |
| Kafka producer I/O          | 1            | Internal to `KafkaProducer` (kafka-clients-managed)                                                                                                                     |

Pool sizing keys: `l2nx.io.workers`, `l2nx.cdc-engine.workers`, `l2nx.runtime-sync.workers` (all
default `max(2, cores/2)`, or `max(2, min(entities, cores/2))` for the engines). Per-engine config
namespaces are independent on purpose — `l2nx.cdc-engine.*`, `l2nx.runtime-sync.*`,
`l2nx.gd-sync.*` — because the engines tick at different cadences.

## Constraints

- **Maximally tenant- and build-agnostic — model generic L2 game concepts, not one core's logic.**
  The contracts (Kafka / REST DTOs, SPI types, enums) describe _what_ a value means in generic
  Lineage 2 terms; they never encode _how_ a specific host / core decides it. Classification,
  detection cascades, and build-specific rules belong to the integration (host) code — the adapter
  ships only the shared vocabulary + its generic semantics. Example: `WellKnownNpcTypes` defines
  `RAID_BOSS` / `EPIC_BOSS` and what each means; the host decides which value a given boss gets —
  never bake boss-division names, `instanceof` / engine-API detection (`getReflection()`, `isRaid()`), or
  other core-specific logic into adapter Javadoc / spec. Generalizes the proprietary-schema rule
  (Distribution & licensing) from table/column names to _logic_: we focus on L2 game logic, not a
  specific core's implementation.
- **Java 8 source + target** — host JVMs span Java 8 to 25+. Exceptions: `nx-gs-db-migrator-liquibase5` (Java 17,
  because Liquibase 5 is) and the `l2-protocol-*` modules (Java 21 bytecode from a JDK 25 toolchain: hosts run Java 23);
  no Java 8 module may depend on them. In the Java 8 modules: no `var`, no `Stream.toList()`, no
  records, no `Map.of`, no text blocks, no switch expressions, no pattern matching. Stream API +
  lambda + Optional + `try-with-resources` are fine.
- **No Spring** — the adapter loads into a host JVM that may have its own classpath; Spring would
  clash.
- **Minimum dependencies** — only what is justified: `nx-gs-adapter-api` (contracts), `nx-gs-kafka`
  (Kafka facade), `gson` (JSON for `/connect`), `slf4j-api` (compileOnly, never imported directly),
  JDK `HttpURLConnection` for HTTP, JDK `java.util.Properties` for config.
- **Never block game-server threads** — connect / heartbeat / sync run on dedicated daemon threads.
  Any uncaught exception must be caught and logged, never propagated to the host JVM.
- **No reflection-heavy DI** — wiring is plain `new`. Constructor injection only.
- **No Lombok in the `nx-gs-*` modules** — keep bytecode plain to avoid surprise across host classloaders.

## Distribution & licensing

Open-core. This repo and every artifact published from it is public under Apache 2.0 and published
to `maven-oss`; protocol files with an MIT header keep it (`LICENSES/MIT.txt`) and their POM names both licenses. The vanilla sync modules (`nx-gs-db-l2j`, `nx-gs-dp-lucera`, …) — when they land —
ship from this repo on the same terms.

Per-client overrides (`nx-gs-db-l2j-<client>`, `nx-gs-dp-<core>-<client>`) live in private repos and
are shipped privately to that client only — never to `maven-oss` — to avoid leaking
client-proprietary DB schemas / datapack layouts. They extend a vanilla module via the
template-method pattern.

Implication: nothing committed to this repo may reference client-proprietary schemas, table names,
or column layouts.

## Versioning

Per-module independent versioning via slash-namespaced git tags: `api/`, `commons/`, `kafka/`,
`core/`, `db-sync/`, `runtime-sync/`, `gd-sync/`, `db-migrations/`, `db-migrator-liquibase5/` + `vX.Y.Z`; future `db-l2j/`, `dp-l2j/`, … CI parses
the tag, maps the prefix to its subproject, passes `-P<subproject>.version=X.Y.Z`, and publishes
ONLY that module — the others stay at the fallback literal in their own `build.gradle.kts`.
The one exception is `protocols/vX.Y.Z`: it releases all `l2-protocol-*` modules together, their shared fallback is in
`build-logic/src/main/kotlin/l2-protocol.conventions.gradle.kts`.
`nx-gs-log` is internal-only (no tag namespace, no publication).

**The release commit bumps the module's fallback literal to the version being tagged.** CI passes
`-P` only for the tagged module, so every other module's POM pins this one at whatever its
`build.gradle.kts` fallback says — a stale literal ships a dependency pin at a version that predates
the code. The publish workflow refuses to release when the two disagree.

Local builds default to the per-module fallback (no `local-SNAPSHOT`). The publish target is `maven-oss`
on `artifacts.l2nx.online`: anonymous read, `allow_once`, 10 latest releases per module. Older versions
stay on Maven Central, which takes no new ones. CI signs with `signingKey` / `signingPassword` (GPG) and
writes as `maven-oss-deploy` (`L2NX_MAVEN_OSS_USERNAME` / `L2NX_MAVEN_OSS_PASSWORD`). A version resolves as soon as
the run is green; a re-run of a published version fails with 409, so a broken release takes a new patch.

### Breaking wire changes: the host switches in one release, the adapter removes the old member in the same release

Renaming or removing anything on the wire (a DTO field, a getter, a whole DTO, an enum constant) is **one** api
release, with no `@Deprecated` copy and no second "removal" release:

1. **The adapter ships the new shape and removes the old one in the same release.** Nothing is kept alongside
   "for a while": a deprecated member would only invite new code to keep using it.
2. **The host switches in one release.** It sends only the new form from that release on.
3. **The straddle lives on the platform, not in the adapter.** Until the gate "every game server of the tenant
   restarted on the new host" the platform (and any other wire consumer, for example nx-social for presence) reads the
   old form of a not-yet-restarted host with its own private legacy DTO or raw-JSON mapping inside the consumer slice,
   never with adapter classes. Each such piece is marked `TODO: drop once ...` with a backlog item naming the gate; when
   the gate fires the platform deletes it.

The reason is deploy ordering, not politeness: the platform is always deployed **before** the schema
providers that feed it (nx-gameservers, then adapter-api to `maven-oss`, then the tenant fork). So
there is always a window in which a new consumer reads events emitted by an old producer. A one-shot
rename without the platform's legacy mapping makes the new consumer blind to that traffic for the whole window -
silently, since an unknown JSON field just deserializes to `null`. The game-server restart
schedules make the window hours-to-days wide, not seconds. Keeping that window on the platform keeps the adapter api
free of dead members.

A closed vocabulary (an enum) follows the same order for a NEW value: adapter enum (api release), then the platform enum
and its CHECK, then the host - the platform must know a value before a host can send it.

Add the migration note to the release's spec with the gate spelled out. Precedent of an older, two-release shape that
shipped before this rule: `docs/specs/029-character-class-state-sync.md` (`subclasses` -> `classes`).

## Commands

```bash
./gradlew build                           # compile + test all modules
./gradlew :nx-gs-adapter-core:test        # core tests only
./gradlew :nx-gs-adapter-core:shadowJar   # fat JAR for drop-in deployment
./gradlew publishToMavenLocal             # publish all modules to ~/.m2
```

SonarQube Cloud (project `l2nx_nx-gs-adapter`, public) analyzes every push of `master`: `.github/workflows/sonar.yml`, with a token by
OIDC, so no secret is stored. Its findings are read, they block nothing.

## Testing

- **Naming**: `methodName_shouldExpectedBehavior` or `methodName_shouldExpectedBehavior_whenCondition`
- JUnit 5 + Mockito for unit tests; the `l2-protocol-*` modules are on JUnit 6 + AssertJ
- WireMock for HTTP integration (the adapter is a `/connect` client)
- nx-gs-kafka itself is exercised end-to-end via Testcontainers in its own repo — adapter tests treat
  the Kafka facade as a unit-under-test only at the wiring level

## Naming conventions

- **Enum-like vocabulary values are `UPPER_SNAKE_CASE`.** Any open-string field standing for a
  closed vocabulary (`type`, `kind`, `category`, `element`, `operateType`, `skillType`, `targetType`,
  `trait`, drop-category, …) carries UPPER_SNAKE: map a core enum via `.name()`, or translate a
  bitmask / int into a canonical token. Never lowercase / camelCase / PascalCase. Single-token codes
  (`A1`, `TG`) are fine as-is.
  Free-form identifiers are NOT enum-like and stay verbatim: effect-handler names (`p_attack`),
  icon / resource names, localized text. Icon names are emitted verbatim — the platform lowercases
  them consumer-side (nx-gamedata `IconPaths.normalize`); do NOT normalize in the adapter.
- **Vocabularies are enums, not `WellKnown*` constant holders.** A set of wire tokens (reason codes, metadata keys,
  statuses, types) is a Java enum whose `name()` is the token (or a `key()` / `value()` for lower-case wire strings).
  An open vocabulary (the host may send a token the platform does not know yet) gets a lenient
  `static @Nullable X fromToken(String)` that returns `null` for an unknown token, delegating to the shared
  `Vocabularies.fromToken(Class, String)`; consumers tolerate it. Legacy
  `WellKnown*` classes are converted when their family is touched. A mechanical touch of every command (one field
  added to all of them, such as `initiator`) is not touching a family and does not trigger the conversion
  ([#33](https://github.com/l2nx/nx-gs-adapter/issues/33)).
- **Any field/column referencing an item template is `itemTemplateId` / `item_template_id`** — never
  `itemId`, `itemConsumeId`, `consumeItemId`. It is an FK to the item-template entity; the
  accompanying quantity is `itemTemplateCount`. A reference to a concrete item instance is `itemId`.
  Example: a skill level that consumes an item on cast carries `itemTemplateId` +
  `itemTemplateCount`.
- **Units live in field names, not comments** — `respawnSec`, `reuseDelayMs`, `chancePercent`.
  Non-physical counts / ids (`level`, `weight`, coordinates, stat values) stay unsuffixed.
- **No `_` in the names of new fields, parameters and locals**, neither as a prefix nor inside. `UPPER_SNAKE` constants
  and `method_shouldX_whenY` test names are not variables.

## Imports and dependencies

- **No fully qualified names where an import works**, in code, Javadoc and annotations. The only exception is two classes
  with the same simple name in one file: import the more used one.
- **Dependencies go through the version catalog**, and a dependency line carries no comment: it goes stale on the first
  bump. A build-file comment explains build mechanics only (task order, a plugin workaround, the reason for an
  `exclude`).

## Comments

- **Comment only the non-obvious — _why_, not _what_.** A legitimate comment explains a non-obvious
  approach, edge case, workaround, constraint, invariant, reason for a choice, units, or
  null-semantics. Code that is clear from names and signatures gets no comment.
- **No comments that restate the code.** Junk like `// inject mapper`, `// loop over rows`,
  `// serialize to JSON`, or obvious headers over trivial blocks — delete them. If a comment line
  paraphrases the line below it, remove it.
- **Don't comment DTO/POJO fields** when name + type already say it. Javadoc on the public wire
  contract is required, but by substance (semantics, units, null-rules, invariants) — never a
  restatement of the field name.
- **Default to fewer comments.** When in doubt, leave it out — rename a variable or extract a method
  instead of explaining with a comment.

## Docs

- [`docs/CLAUDE.md`](docs/CLAUDE.md) — the spec index, auto-loaded each session. Source of truth for
  which specs exist.
- `docs/specs/NNN-<feature>.md` — one living spec per feature; iterations update the existing spec
  rather than adding a new number. A feature that grows companion docs becomes
  `docs/specs/NNN-<feature>/spec.md` + siblings. Populated by the `spec-authoring` skill.
- **Commands are the exception to "one feature, one `NNN`":** every legacy command spec lives in
  `docs/specs/009-commands/<command>.md` (no number) next to the rail `spec.md`, `catalog.md` and
  `guide.md`. Never open a top-level `NNN` for a command.
- **OpenSpec (since 2026-12-17).** New behaviour is specified as native OpenSpec: living specs in
  `openspec/specs/<group>/<name>/spec.md`, one change per task in `openspec/changes/<id>/` (skill `spec-authoring`). A
  new command family is its own capability (first: `app/augmentation-command`) with a pointer entry in
  `009-commands/catalog.md`; a legacy `docs/specs` spec migrates into a capability when a task touches its feature
  (first: `gamedata/augmentation-catalog`, from `030-gamedata-sync/augmentation-contract.md`).
- `docs/public/{en,ru}/` — source of the l2nx.dev «Adapter» section (except `changelog.mdx`, owned by the portal),
  published by `publish.yml` on every module release. Public content: no internal hosts, topics or tenant names.
  English source + full Russian translation in the same commit. `DocsCoverageTest` (core) keeps the
  `configuration.md` tables in sync with the `l2nx.*` keys read in code.
- `nx-gs-adapter-api/CLAUDE.md` — the wire-contract map (packages, families, contracts worth calling
  out). Anything about DTO shape belongs there or in a spec, not in this file.
- **No tenant names in docs or Javadoc.** Never name a concrete tenant / server or link its files (repo paths, its classes, its tickets) — in specs, guides, READMEs or public Javadoc. Describe the host generically; this repo is a tenant-agnostic product and a named competitor scares off potential clients.
