# Commands — Inbound RPC Surface

> Owner: @n1rmata

Formal infra contract for the inbound command-RPC surface. Companions:
[`guide.md`](./guide.md) — handler-author walkthrough (threading, registration, what to return);
[`catalog.md`](./catalog.md) — per-command business contract (inputs, result fields, error
statuses). Neither is duplicated here.

## Summary

The platform sends commands to a game server over Kafka; the adapter core consumes them on one thread, routes each by
its `Message-Type` header to the handler the host registered, and publishes one reply (typed payload or structured
problem) correlated by `Correlation-Id`. Before a handler runs, the core rejects what it can judge alone: an unknown
type (`UNSUPPORTED_COMMAND`), a payload that does not parse, and an invalid initiator (R30), each with a reply and no
handler call. Handlers run off the consumer thread and hop to the game thread through the host executor.

```mermaid
flowchart TB
    P[Platform service] -->|command + headers| K[(Kafka commands topic)]
    K --> C[Commands consumer]
    C -->|unknown type| U[UNSUPPORTED_COMMAND reply]
    C -->|bad payload or initiator| V[VALIDATION_FAILED reply]
    C -->|valid| H[Host handler]
    H --> R[Reply to the platform]
```

Detail: requirements in §Requirements (R28 owner verification, R30 initiator), dispatch in §Technical design;
per-command contracts in [`catalog.md`](./catalog.md).

## Problem

The L2 game-server core needs a structured way to receive operational commands from the
platform's web side — kicks, mail sends, item operations, account punishments,
character ↔ telegram pairings — and reply with a typed success payload or a structured
problem.

Legacy host used a hand-rolled RabbitMQ surface
(a host-specific RabbitMQ package) that:

1. Auto-acks messages BEFORE the handler runs (drops on handler failure)
2. Runs handlers on the RabbitMQ consumer thread (races against game-state mutations)
3. Routes by "who sent it" (admin queue vs telegram queue) instead of "what to do"
   (same DTO duplicated across queues)
4. Couples handlers directly to game-server internals (`GameObjectsStorage`, `MailManager`,
   `CharacterDAO`)
5. Carries no tenant / server identity in the envelope
6. Replies with a free-form `message` field (no structured status)
7. Embeds correlation id in the message body instead of headers

Sibling [`messaging`](../008-messaging.md) shipped the **outbound** events surface and left the
inbound wire-shape as a Javadoc placeholder. This feature owns the runtime: Kafka consumer +
dispatch + handler SPI + reply publishing, plus the command catalog that grew on top of it.

Audience: host (and future per-tenant) command-handler authors; platform-side operators
who consume reply events.

## Requirements

> Sibling features carry the SPI plumbing and topic delivery contract:
>
> - Tier-1 SPI (`AdapterModule` + ServiceLoader) lives in [`adapter-modules`](../002-adapter-modules/spec.md).
>   Commands runtime is **not** a discovered Tier-1 module — it lives inside `nx-gs-adapter-core`
>   as a built-in capability surfaced through `ConnectContext`, symmetric to the
>   [`messaging`](../008-messaging.md) `events` surface.
> - `Message-Type` / `Correlation-Id` header contracts from [`messaging`](../008-messaging.md)
>   are reused unchanged. Commands reuse the `Server-Id` name of
>   [`per-server-sync`](../007-per-server-sync.md) as the **target** server (R22): on the commands
>   topic it names the addressee, on every other topic (events, settings, gd-sync, replies) the
>   source (008 R5). Consumers never derive a source server from a command record.

**Must:**

- [done] R1. `nx-gs-adapter-api.rest.MessagingTopics` MUST carry two single-topic fields
  alongside the unchanged `events: Map<String,String>`:
  - `@Nullable String commandsTopic` — fully-qualified inbound topic
    (e.g. `<tenant>.gs.commands`). `null` / blank → commands surface disabled: no consumer
    thread is spawned, `ctx.commands().on(...)` still accepts registrations that are never
    invoked.
  - `@Nullable String commandsRepliesTopic` — fully-qualified outbound replies topic
    (e.g. `<tenant>.gs.commands.replies`). `null` / blank → handlers run but replies are
    dropped.
  - The Phase-1 `Map<String,String> commands` placeholder is gone; a platform still emitting
    `"commands": {}` is harmless under Gson's ignore-unknown-fields default.
  - Both names are issued per host type, and the adapter takes them as issued, never building a topic name: a game
    server gets `<tenant>.gs.commands` with replies on `<tenant>.gs.commands.replies`, a login server
    `<tenant>.ls.commands` (one partition) with replies on `<tenant>.ls.commands.replies`. The platform issues the
    login-server topics only to an adapter that derives its consumer group from the topic (R16, `core/v0.57.0`).

- [done] R2. One inbound Kafka topic carries every command type; routing inside the topic is by
  `Message-Type` header, never by topic name. The adapter does not read the record key —
  partition-key choice is the platform producer's contract, and the adapter neither enforces nor
  depends on it. What the producer actually does (`nx-gameservers` `CommandsSender.publish`): a
  nullable `Long` key, `characterId` for character-scoped commands so cross-domain ordering per character
  is preserved, `null` for commands with no natural character. Ordering guarantees therefore hold
  only as far as the producer's keying does.

- [done] R3. `nx-gs-adapter-api.kafka.commands.NxCommand<R>` MUST be a type-parameterized marker
  interface for inbound command DTOs. The type parameter `R` declares the command's
  success-payload type — fixed at the command class declaration, not at handler-registration
  time. This makes the wire reply contract **statically typed**: platform-web and the host-side
  handler read the same `NxCommand<R>` binding and cannot disagree about reply shape.

  Concrete DTOs live under `app.l2nx.gs.adapter.api.kafka.commands.<group>.*` (group = code-org
  bucket: `announcement`, `ban`, `character`, `gd`, `item`, `mail`, `privatestore`, `sync`,
  `telegram`). The topic stays single; the package split exists for Javadoc / discovery.

  Every command declares a dedicated `{X}Result` payload class so even a "void-success" command
  echoes confirmation data. The per-command contracts live in [`catalog.md`](./catalog.md) — this
  spec does not enumerate them.

- [done] R4. `nx-gs-adapter-api.kafka.commands.CommandResult<R>` MUST be the single reply
  envelope, Gson-friendly, with three fields:
  - `CommandStatus status` — REQUIRED (R23).
  - `@Nullable R payload` — non-null iff `status == OK`.
  - `@Nullable CommandProblem problem` — non-null iff `status != OK` (R24).

  The constructor enforces that invariant for programmatic construction; wire-path Gson bypasses
  it, so consumers assume rather than re-derive it. Static factories: `ok()`, `ok(R)`,
  `error(status, problem)`, `error(status, title)`, `error(status, title, extKey, extValue)`,
  plus per-status sugar (`notFound`, `invalidState`, `forbidden`, `validationFailed`,
  `rateLimited`, `unavailable`, `internalError`). Domain success data belongs in `R`, never in
  `problem.extensions`.

- [dropped] R5. The original `ErrorCode` enum + `boolean success` + `Map<String,String>
errorDetails` triple. Dropped before first release in favour of R23 + R24: three fields whose
  legal combinations were expressed only in prose ("`errorCode` REQUIRED iff `success=false`")
  collapse into one enum plus one problem body, and the free-form string map could not carry
  numeric or list context (required-vs-available adena, rejected item ids) without stringifying
  it. No `ErrorCode` type exists in the api.

- [done] R6. `nx-gs-adapter-api.spi.capability.CommandHandler<C extends NxCommand<R>, R>` MUST ship as a SAM
  returning `CommandResult<R>` from `handle(C command, CommandContext ctx)`. The bound
  `C extends NxCommand<R>` forces the handler's reply payload type to match the command class's
  declared type at compile time. The handler runs synchronously on the adapter's commands
  consumer thread (an outcome that exists only later goes through the deferred reply, R27); game-state mutations require an explicit `ctx.host().sync(...)` hop and
  blocking IO requires an explicit `ctx.io()` hop.

- [done] R7. `nx-gs-adapter-api.spi.CommandContext` MUST expose:
  - `UUID correlationId()` — inbound `Correlation-Id`, never null (fallback UUIDv7 when the
    header is absent or malformed).
  - `HostExecutor host()` — game-thread hop (R8).
  - `NxEvents events()` — handlers MAY publish side-effect events.
  - `Executor io()` — adapter-owned IO pool for blocking JDBC / HTTP, backed by `nx-io-N`
    daemon threads sized by `l2nx.io.workers` (default `max(2, cores/2)`). Handlers MUST use it
    instead of blocking the consumer thread or burning game-thread capacity on IO.
  - `NxSync sync()` — out-of-band sync trigger (R25).

  `host()`, `events()`, `io()` and `sync()` are session-scoped; only `correlationId()` is
  per-record.

- [done] R8. `nx-gs-adapter-api.spi.capability.HostExecutor` MUST expose `void sync(Runnable)`,
  `<T> T sync(Supplier<T>)` and `void async(Runnable)`.

  `sync` blocks the caller on a latch until the host executor finishes the task OR
  `l2nx.commands.host-sync-timeout-ms` elapses (default 30s). On timeout it throws
  `HostExecutorTimeoutException`; the dispatcher maps that to a `UNAVAILABLE` reply carrying
  `error.cause = "host-executor-timeout"` + `timeout.ms`. The bound is load-bearing — an
  unbounded await would let a saturated host pool wedge the consumer thread indefinitely.
  Exceptions thrown by the task propagate to the handler unchanged (sneaky-throw, so checked
  exceptions are not in scope); a rejected submission propagates too. Caller interrupt restores
  the flag and throws `RuntimeException` while the submitted task keeps running unobserved.
  `async` is fire-and-forget, wrapped in `SafeRunnable` so any `Throwable` is logged via `NxLog`
  rather than reaching the host thread's UEH. Every method throws `IllegalStateException` when no
  host executor is registered (R12).

- [done; a taken type is refused since `core/v0.57.0`] R9. `nx-gs-adapter-api.spi.capability.NxCommands` MUST
  expose `<R, C extends NxCommand<R>> void on(Class<C> type, CommandHandler<C, R> handler)`, acquired via
  `ConnectContext.commands()`. The bound makes handler/command reply types agree at registration
  time. The registration window opens at `onConnect(ctx)`; late registration after the consumer
  thread has started is permitted (`ConcurrentHashMap.putIfAbsent`). Routing key is `Class.getSimpleName()`, the
  `Message-Type`, so simple names MUST be unique across the catalog. `on(...)` never blocks longer than a map put;
  `null` type or handler is ignored with a WARN.

  **Registration of a taken `Message-Type` is refused.** A type binds once per handshake (R10): registering it again,
  with the same class or another class of the same simple name, throws `IllegalStateException` naming the type and
  both classes, and the first binding stays. The exception reaches the registering module's `onConnect`, which the
  module registry turns into `FAILED` for that module (002) unless the module catches it. Before `core/v0.57.0` the
  last registration silently replaced the first, so a host command could shadow a platform one unnoticed. The no-op
  facade of a context without a commands runtime refuses a taken type the same way (one set of taken types per
  `ConnectContext`), so a clash surfaces whether or not commands are wired.

  **A module's bindings stand or fall with the module.** The module registry hands each module a view of the facade
  that tags its registrations with the module name; when the module goes `FAILED` (its `onConnect` or `start` threw)
  every binding it registered is dropped, so a module that failed halfway through registering leaves nothing behind
  and no command reaches it. Both phases end before the consumer starts (R17), so no record is dispatched to a binding
  that is about to be dropped. A registration through the facade itself, outside any module, has no owner and stays.

  **A host's own command classes carry a host-specific prefix in their simple name.** A host may implement
  `NxCommand` for commands the platform catalog does not carry (an internal extension its own platform code sends).
  The `Message-Type` namespace is shared with the platform catalog, present and future, so such a class names itself
  with a prefix specific to the host (`<HostPrefix>ResetPinCommand`), never a bare domain name a platform command
  could take later. The prefix is the host's choice; this repository names no host.

- [done] R10. `nx-gs-adapter-api.spi.ConnectContext` MUST expose `NxCommands commands()`,
  `Executor io()` and `NxSync sync()` accessors alongside `events()`. The `commands()` facade is
  non-null even when `commandsTopic` is unconfigured or the commands bootstrap failed, so host
  code can register unconditionally.

  Facade identity is **stable across reconnect cycles**: `NxAdapter` caches one `NxCommandsImpl`
  per JVM and `CommandsBootstrap.swap(...)` rebuilds the consumer behind it — closing the race where a host that
  cached the facade after the first `onConnect` would keep calling a dead consumer. The registry is **per
  handshake**: `swap(...)` retargets the facade to an empty `CommandTypeRegistry`, because every handshake reruns
  module discovery and `onConnect` (002), and the new module instances register their handlers again. Keeping the
  old registry would leave the types bound to the previous instances and, under R9, refuse the new registrations.
  The `NxSync` and `NxGameData` triggers reset per handshake the same way.

- [done] R11. `nx-gs-adapter-core` MUST implement an internal `CommandsConsumer` with
  **at-most-once** delivery:
  - One `KafkaConsumer<byte[], byte[]>` polling `commandsTopic` from a single daemon thread
    `nx-commands-consumer`, whose body is wrapped in `SafeRunnable` so no `Throwable` escapes
    into the host JVM.
  - Loop: `poll(pollTimeoutMs)` → skip empty batches → `commitSync()` **before** any record is
    dispatched → dispatch each record sequentially. A failed commit increments
    `commit-failures-total`, logs WARN and **drops the batch undispatched** rather than risking
    a redelivery loop against a broken broker. `enable.auto.commit=false` is pinned so the
    manual-commit point is the only one.
  - Consequences, which the handler contract depends on: a crash or graceful stop mid-batch
    loses the in-flight records — they never redeliver, the caller times out, and a human
    re-issues the command with a fresh correlation id. **Handlers therefore do NOT need to be
    idempotent**, and the adapter keeps no dedup cache.
  - Per-record dispatch: filter by `Server-Id` (R22) → read `Message-Type` and
    `Correlation-Id` → look up the binding in `CommandTypeRegistry` → Gson-deserialize the
    value into the binding's class → build `CommandContext` → invoke the handler → publish the
    reply fire-and-forget (R13).
  - Error boundaries (all of them reply and move on; none of them re-dispatch):
    - missing / empty `Message-Type` → `UNSUPPORTED_COMMAND`,
      `error.cause = "missing-message-type-header"`, reply type header falls back to the
      literal `CommandResult`
    - header value with no registered handler → `UNSUPPORTED_COMMAND` with the `messageType`
      extension
    - Gson `JsonSyntaxException` (or a `null` object from a non-null body) →
      `VALIDATION_FAILED` with the parse message as `detail` + `error.class`
    - missing or invalid `initiator`, or an owner-scoped command without a user (R30) → `VALIDATION_FAILED`,
      `error.cause = "invalid-initiator"`
    - any other deserialization `Throwable` → `INTERNAL_ERROR`
    - `HostExecutorTimeoutException` → `UNAVAILABLE` (`error.cause = "host-executor-timeout"`,
      `timeout.ms`)
    - handler `RuntimeException` → `INTERNAL_ERROR` with `error.class` + message
    - handler returns `null` → `INTERNAL_ERROR`, `error.cause = "handler-returned-null"`
    - `Error` (OOM, StackOverflow) is deliberately NOT caught: no reply, the consumer thread
      unwinds into `SafeRunnable`, which logs it and lets the thread die. Offsets are already
      committed, so nothing replays.

  The at-least-once design this requirement originally carried (commit after the batch, plus a
  per-batch reply-flush gate that skipped the commit on interrupt) was dropped: these are
  operator-issued RPCs with a human on the other end, and silent double-execution of "delete
  item" / "send mail" is strictly worse than a visible timeout the operator retries. Deleting the
  gate also removed the idempotency burden from every host handler.

- [done] R12. `nx-gs-adapter-core` MUST expose `NxAdapter.hostExecutor(Executor)`, called by the
  host during bootstrap **before** `start()`, symmetric to `NxAdapter.onStateChange(...)`. Without
  it every `ctx.host()` call throws
  `IllegalStateException("HostExecutor not registered — call NxAdapter.hostExecutor(...) before start()")`,
  so the misconfiguration surfaces at the first hop instead of dropping work silently.

- [done] R13. The reply path MUST publish directly through the existing
  `NxKafka.sendBytesKeyRecord(record, callback)` producer, not through the events publisher's
  bounded queue — the events queue's drop policy is right for stale snapshots and wrong for
  replies (a dropped reply is an unrecoverable web-side timeout), while the producer's internal
  record accumulator absorbs back-pressure. Reply construction:
  - `key = bigEndian(correlationId.getMostSignificantBits())`, so replies for one correlation
    co-locate on a partition (tooling aid only)
  - headers: `Correlation-Id` (echoed, or the generated fallback), `Message-Type` (R26),
    and `Server-Id` stamped by the Kafka facade's static headers
  - value = the `CommandResult` object, serialized by the facade's `GsonSerializer`
  - target topic = `commandsRepliesTopic`; when it is unconfigured the reply is dropped with a
    DEBUG log and `replies-failed-total` is incremented, so `{consumed > 0,
replies-published == 0}` is visible as a failure rather than as silence
  - the send callback bumps `replies-published-total` or `replies-failed-total`; a synchronous
    throw from `send(...)` is treated as a failed reply

- [done] R14. Adapter-core MUST surface a built-in `commands` heartbeat module slot in
  `HeartbeatEvent.enabledModules`, carrying a `CommandsStats` POJO (parallel to `EventsStats`)
  with `consumed-total`, `other-server-skipped-total`, `handled-total`, `unsupported-total`,
  `validation-failed-total`, `internal-errors-total`, `replies-published-total`,
  `replies-failed-total`, `commit-failures-total` and `registered-types`.

  `state` is `DISABLED` before start, `DEGRADED` while running without a replies topic, and
  `ACTIVE` otherwise; the slot is omitted entirely when commands are disabled or the bootstrap
  failed. `DEGRADED` is deliberately structural rather than an error-ratio threshold: commands
  still execute with no replies topic, but every reply is dropped, so each caller waits out its
  timeout and may re-issue a command that already ran. A ratio over a window cannot be derived
  from the monotonic counters the slot ships — `replies-failed-total` rising tells an operator
  nothing about whether the loss is total or a one-off — so ratio alerting stays operator-side.

- [done] R15. Engine config under `l2nx.commands.*` (file-first source chain, parallel to
  `l2nx.events.*`):
  - `l2nx.commands.poll-timeout-ms` (default `100`)
  - `l2nx.commands.shutdown-timeout-ms` (default `5000`)
  - `l2nx.commands.host-sync-timeout-ms` (default `30000`) — the R8 bound
  - `l2nx.commands.kafka.<property>` — proxied to `KafkaConsumer` properties
    (e.g. `l2nx.commands.kafka.max.poll.records=50`)
    `l2nx.commands.reply-flush-timeout-ms` was removed together with the reply-drain gate it fed
    (see R11): under at-most-once it gated nothing, and `KafkaProducer.close(timeout)` on adapter
    shutdown already waits out in-flight reply sends. An operator who still has the key in
    `l2nx.properties` is harmless — unknown keys are ignored.

- [done] R16. Kafka consumer config, composed from the platform-issued `KafkaCredentials` plus
  `l2nx.commands.kafka.*` overrides, in that layering order — internal defaults first, operator
  overrides second, identity / security / commit semantics pinned last so they cannot be
  overridden:
  - defaults: `auto.offset.reset=earliest`, `max.poll.records=50`
  - pinned: `bootstrap.servers` from the connect response;
    `client.id = <clientIdBase>-commands` (broker logs only, not ACL-checked);
    `group.id = <commandsTopic>.<serverSlug>` (`CommandsBootstrap.groupId`, since `core/v0.57.0`): one rule for
    every host type, no branch by host type. A game server keeps `<tenant>.gs.commands.<server>`, the name it had
    before; a login server gets `<tenant>.ls.commands.<login server>`. The topic's per-tenant `<tenant>.` prefix keeps
    the group under the `User:<tenant>` SCRAM principal's group ACL, and the slug suffix isolates each server's
    offsets. A topic outside the `<tenant>.` prefix of the connect response, or a missing server slug, fails the
    commands bootstrap with an ERROR naming the topic, and the commands surface stays disabled (R17): such a group
    would sit outside the tenant's ACL or be shared by every server of the tenant. Before `core/v0.57.0` every host
    built `<tenant>.gs.commands.<server>`, so a login server would have shared a group with a game server of the same
    slug;
    `enable.auto.commit=false`; `security.protocol` / `sasl.mechanism` /
    `sasl.jaas.config` from the connect response
  - key/value deserializers are `ByteArrayDeserializer` (passed at construction, not via props)

- [done] R17. Lifecycle integration with `NxAdapter`:
  - The host executor registered via R12 is held statically and read at each connect.
  - After Kafka init, `CommandsBootstrap.start(...)` builds registry + facade + an **unstarted** consumer and
    returns a `Started` bundle (parallel to `EventsBootstrap.Started`); later connects go
    through `CommandsBootstrap.swap(...)`, which reuses the facade and gives it an empty registry (R10). The
    caller stops the previous consumer first.
  - `NxAdapter` starts the consumer only after `ModuleRegistry.connect(ctx)` has returned, on the first handshake and
    on every later one (since `core/v0.57.0`). Offsets are committed before dispatch (R11), so a record polled while
    the modules were still registering would have been answered `UNSUPPORTED_COMMAND` and lost; held back, it waits
    in the topic until the handlers are bound.
  - Commands bootstrap is isolated from events bootstrap and from module discovery: a failure in
    either (e.g. `NoClassDefFoundError` from an api/core version skew on the host classpath) is
    logged and leaves that surface disabled instead of aborting sync, which is the adapter's
    primary job. `ConnectContext` null-coalesces the missing facade to a no-op.
  - The `ConnectContext` handed to `ModuleRegistry.connect(ctx)` carries `commands()`, so host
    modules register handlers from their `onConnect` callback.
  - `NxAdapter.shutdown()` stops the commands consumer **before** the IO pool and the events
    publisher, so in-flight handlers finish and their replies reach the producer before it is
    torn down. `CommandsConsumer.stop()` wakes the poll, joins the daemon within
    `shutdown-timeout-ms` (+1s grace) and closes the consumer.

- [dropped] R18. The original pinned module versions (`api = 0.14.0`, `core = 0.7.0`). Dropped as
  a standing requirement: a version pin in a living spec is stale one release later, and the
  authority is the per-module literal in `build.gradle.kts` plus the `api/vX.Y.Z` / `core/vX.Y.Z`
  tags. The evolution rule it encoded stands and lives in the root `CLAUDE.md`: additive wire
  changes are forward+backward compatible, removals and retypes ship in one api release that
  removes the old member (the platform keeps its own legacy mapping until the gate). `nx-gs-kafka` is untouched by this feature — adapter-core builds its own
  `KafkaConsumer` and reuses the existing producer for replies.

**Should:**

- [done] R19. Adapter-core SHOULD log a WARN at bootstrap when `commandsTopic` is configured but no
  host executor is registered, and another when `commandsTopic` is configured without
  `commandsRepliesTopic`. Both are operator misconfigurations that otherwise only surface as
  handler exceptions or web-side timeouts.

**Could:**

- [done] R20. Multi-thread consumer pool — one thread per assigned partition, scaling parallelism
  while preserving the producer's per-key ordering. Still single-threaded; upgrade if cadence
  becomes a bottleneck.

- [dropped] R21. Adapter-side idempotency cache (bounded LRU of handled `correlationId`s that
  re-publishes the cached reply for a duplicate). Moot under R11: at-most-once means a record is
  dispatched at most once, and an operator re-issue carries a fresh correlation id, so there is
  nothing to deduplicate.

**Must (added after the initial slice):**

- [done] R22. The commands topic is per-tenant and shared by every game-server under that tenant,
  so each record MUST carry `Server-Id` — the 16-byte encoded server UUID issued in the
  `/connect` response. The adapter drops any record whose header is missing, malformed, or does
  not match its own server id, counting it in `other-server-skipped-total` and emitting **no
  reply**. The contract is strict on purpose: an unheadered record has no addressee, and replying
  would mean every adapter in the tenant answers it. Missing / malformed headers log WARN;
  wrong-target logs DEBUG (it is the normal case on a shared topic).

- [done] R23. `nx-gs-adapter-api.kafka.commands.CommandStatus` MUST be the single outcome enum,
  each constant carrying a nested `Tier` (`OK` / `CLIENT_ERROR` / `SERVER_ERROR`) for coarse
  HTTP-aligned caller routing, with `tier()` and `isOk()` accessors. Wire form is the constant
  name. Constants: `OK`; `NOT_FOUND`, `INVALID_STATE`, `FORBIDDEN`, `VALIDATION_FAILED`,
  `RATE_LIMITED`, `UNSUPPORTED_COMMAND`, `COMMAND_EXPIRED` (all `CLIENT_ERROR`); `UNAVAILABLE`,
  `INTERNAL_ERROR` (both `SERVER_ERROR`). `UNSUPPORTED_COMMAND` is adapter-emitted only.

  `COMMAND_EXPIRED` means the command carried an execution deadline that had already passed when
  the host picked it up, so it was refused without running — nothing read, charged or moved. It is
  deliberately distinct from `INVALID_STATE`: the world was never consulted, so retrying with a
  fresh deadline is meaningful whereas re-sending the same command never is. First user is
  `BuyFromPrivateStoreCommand.getDeadline()` (REQUIRED field; `SendPlayerMailCommand` and the store commands use it the same way; guards a command that sat in the
  ~3h Kafka backlog while the game-server was down). No host emits it yet — no host reads
  `getDeadline()` today. Rollout ordering is below.

- [done] R24. `nx-gs-adapter-api.kafka.commands.CommandProblem` MUST carry the failure context of
  a non-OK reply as a transport-neutral RFC 9457 subset: `title` (required, stable per problem
  kind), `@Nullable detail` (per-instance), and an `extensions` map of Gson-serializable values,
  frozen unmodifiable and normalized from `null` to empty. HTTP-specific fields (status, type URI,
  instance URI) live elsewhere — `CommandStatus` and `Correlation-Id`. Object-valued extensions
  are what let a problem carry numeric or list context (required vs available adena, rejected item
  ids) that the dropped string map (R5) could not.

- [done] R25. `CommandContext` MUST expose `NxSync sync()` so a handler can trigger an immediate
  sync pass for the entities it just mutated instead of waiting for the next scheduled CDC tick.
  `requestNow(...)` is fire-and-forget and never throws; an entity with no registered trigger is a
  silent no-op. The capability itself, `requestResync(...)` and trigger registration are specified
  in [`force-resync`](../021-force-resync.md); the per-command trigger mapping is in
  [`catalog.md`](./catalog.md).

- [done] R26. The reply's `Message-Type` MUST be derived from the **command class simple name**:
  strip a trailing `Command`, append `Result` (`TransferItemToCharacterCommand` →
  `TransferItemToCharacterResult`). It is derived, not read off the `R` type, so a routable reply
  type exists even when the command has no registered binding (unknown-type replies derive from
  the header value) and when sibling commands share one `R` class. The bytes are encoded once at
  registration and cached on the binding, keeping the dispatch hot path allocation-free.

- [done] R27. **Deferred reply.** A handler whose outcome exists only later (a player's answer, a
  long host-side process) MUST be able to reply after `handle(...)` returns, without holding the
  consumer thread:
  - `CommandContext` exposes `<R> DeferredReply<R> deferReply()`;
    `nx-gs-adapter-api.spi.capability.DeferredReply<R>` exposes `boolean complete(CommandResult<R>)`
    and `CommandResult<R> pending()`. The handler returns `pending()` — a marker the dispatcher
    recognises by identity and never serializes.
  - `complete(...)` hands the reply to the adapter, which publishes it exactly as R13 would have
    (same correlation id, R26 type header, replies topic) from its own `nx-commands-deferred`
    thread — handles are completed from game threads, and `KafkaProducer.send` may block for
    `max.block.ms`. It is thread-safe and first-wins: `true` for the winning call, `false` (WARN)
    for every later one. A `null` result, or the handle's own marker, is published as
    `INTERNAL_ERROR`, `error.cause = "deferred-null-result"`.
  - The context is sealed once the handler returns: `deferReply()` called later (from a task the
    handler leaked the context to) throws `IllegalStateException` instead of opening a second reply.
  - Bound: a handle not completed within `l2nx.commands.deferred-reply-max-ms` (default `300000`)
    is completed by the adapter with `INTERNAL_ERROR`, `error.cause = "deferred-reply-expired"`,
    `timeout.ms`. The host's late `complete(...)` then returns `false`.
  - Handler returns `pending()` of a handle it did not take from this `ctx` → `INTERNAL_ERROR`,
    `error.cause = "foreign-deferred-marker"`. Handler takes a handle but returns a regular result →
    that result is published immediately and the handle is closed (later `complete` → `false`).
  - Adapter stop completes every open handle with `UNAVAILABLE`, `error.cause = "host-shutdown"`,
    and flushes queued replies before the producer closes (R17). A handle taken after stop (a
    handler that outlived the consumer join) is answered the same way at once. A handshake re-roll (R10) keeps open handles:
    they publish through the live producer behind the facade.
  - Heartbeat `CommandsStats` gains `deferred-open` (gauge) and `deferred-expired-total`.

  The platform sees an ordinary reply that simply arrives late; correlation is unchanged. Open
  handles live in memory only — a host restart loses them and the caller gets no reply.

- [done, `api/v0.92.0`; legacy constructors removed in `api/v0.93.1`] R28. **Owner verification.** `nx-gs-adapter-api.kafka.commands.OwnerVerified`
  is an interface with `boolean isOwnerVerified()` and the default `ownerScoped()` (R30). Every command the platform issues on
  behalf of a player acting with their own character MUST implement it. Today:
  `BuyFromPrivateStoreCommand`, `SellToPrivateStoreCommand`, `StartPrivateStoreSellCommand`, `StartPrivateStorePackageSellCommand`,
  `StopPrivateStoreCommand`, `SendChatMessageCommand`, `SendPlayerMailCommand` (produced only for the owner of the sender; the host still validates the wire),
  `AcceptMailCommand`, `ReturnMailCommand`, `CancelMailCommand`, `DeleteMailCommand`, `ReadMailCommand` (the last two carry no
  `ownerVerified` field: `isOwnerVerified()` is always `false`), `ReviveCharacterCommand`, `ChangeCharacterClassCommand`, `StartOfflineFishingCommand`,
  `StopOfflineFishingCommand`, `CheckOfflineFishingCommand`, `TeleportCharacterCommand`, `CancelTeleportCommand`. A new command of that kind implements it from
  its first release; the catalog marks each one (see `catalog.md` › Owner verification).
  - `true` — the platform verified, against fresh user-portal data, that the acting user owns the
    character. "Fresh" is the platform's bounded-staleness guarantee, not a replica it happened to have.
    `false` — no such attestation: staff acting on any character, a character the user only linked
    socially, the platform speaking for itself (`SendChatMessageCommand` without `senderCharacterId`),
    a command the platform did not need to verify freshly, a failed fresh verification, or a producer
    that predates the field.
  - It is **not authorization**. The platform authorizes every command before sending it, and a host
    MUST NOT allow on `true` anything it refuses on `false` other than the checks below.
  - A host MAY use `true` only to relax checks bound to the player's own device or game session —
    checks a platform-issued command can never satisfy because it carries no device, such as a
    device-bound item lock. The user-portal verification stands in for the device. Which checks a
    host relaxes is the host's decision and belongs in its own command documentation.
  - Wire: a plain `boolean ownerVerified` field. Absent in JSON (old producer) deserializes to
    `false`; an old host ignores it. Additive both ways, no ordering constraint.
  - Java: each implementing command takes `boolean ownerVerified` as the trailing constructor argument;
    its builder defaults it to `false`. The pre-R28 constructors without it were removed in
    `api/v0.93.1` (breaking for Java callers only; the wire is unchanged).

- [host rule] R29. **Character-acting commands MUST NOT bypass in-game bans.** A host handler of any command that
  acts on a character (spends from it, moves its items, opens its store, sends mail as it) MUST refuse when the
  character has an active in-game BAN by account, character, HWID or IP (plus a combined "hard" key where the engine has
  one). The reply is `FORBIDDEN` with reason `CHARACTER_BANNED` in `problem.extensions.reason`.
  - A JAIL is refused (`CHARACTER_JAILED`, after the BAN) by a command that runs the host's own code. A command played
    through the client's packets leaves it to the game's handlers: where the client is not refused, the command is not
    either.
  - For an offline character (no network client) the host takes HWID / IP from the last persisted character values:
    the engine's client-based check sees nothing there.
  - The rail does not enforce this and the platform does not duplicate it; it only maps the two reason codes. A new
    character-acting command applies the host's shared ban lookup from its first release, and the catalog lists the
    two codes among its reasons.

- [done, `api/v0.120.0`, `core/v0.51.0`; owner scope in `api/v0.128.0`, `core/v0.56.0`] R30. **Command initiator.** Every
  command carries who triggered it.
  `nx-gs-adapter-api.kafka.commands.CommandInitiator` is a value object, and `NxCommand<R>` gains
  `CommandInitiator getInitiator()`: every command DTO has a required `initiator` field.

  | Field    | Type      | Required            | Rule                                                                                                              |
  | -------- | --------- | ------------------- | ----------------------------------------------------------------------------------------------------------------- |
  | `source` | `String`  | yes                 | `user` for a platform user, otherwise the name of the sending platform service; trimmed, lowercase, ≤ 32          |
  | `userId` | `UUID`    | iff `source = user` | the platform user; `null` for a service source                                                                    |
  | `label`  | `String?` | no                  | human-readable attribution of a service source (a job name, a messenger handle); trimmed to `null`, ≤ 255         |
  | `email`  | `String?` | no                  | the user's email at dispatch time, trimmed and lowercased, ≤ 254; `null` when the user has none                   |
  | `ip`     | `String?` | no                  | the IP of the request that triggered the command, normalized by `ClientIdentifiers.ip`, ≤ 45; `null` when unknown |
  - No value is `null`, never an empty string. The value object rejects a blank `source`, a `user` source without
    `userId` and a service source with one.
  - Gson bypasses the constructor, so the commands consumer validates the deserialized initiator once, before the
    handler runs: a missing or invalid initiator is `VALIDATION_FAILED` with `error.cause = "invalid-initiator"`
    (R11). Handlers read a valid initiator and never re-check its shape.
  - An owner-scoped command (`OwnerVerified.ownerScoped()`, `true` unless the command overrides it) requires
    `source = user`; anything else is refused the same way. Its owner is `initiator.userId`, which the host records
    and limits by, so the guarantee holds for every command acting for a player's character whatever its
    `ownerVerified`. `SendChatMessageCommand` is owner-scoped only with a `senderCharacterId`: without one the platform
    speaks for itself (a scheduled announcement) and any valid source passes. `ownerScoped()` is deliberately not a
    bean getter, so Jackson producers do not put the derived value on the wire. Up to `core/v0.55.1` the rule took
    every `OwnerVerified` type as owner-scoped and refused every service-sent announcement
    ([#61](https://github.com/l2nx/nx-gs-adapter/issues/61)). The player acting on their own character is `initiator.userId`: owner-scoped commands carry no separate
    user field.
  - The initiator is context for host rules and audit (per-IP limits, per-user cooldowns, the host's command
    log), never authorization: the platform authorizes before sending, as with R28.
  - Replaces the per-command `masterAccountId` and `initiatorIp` fields (`StartOfflineFishingCommand`,
    `StopOfflineFishingCommand`, `ReviveCharacterCommand`, `StartPrivateStoreCommand`); see Rollout.
  - `BanCommand.issuedBy` and `SendCaptchaCommand.issuedBy` stay: they are the in-game display name the host writes
    into its own record (the ban row, the captcha check) and shows to staff, not the attribution of the command. The
    initiator says who sent the command; `issuedBy` says what the record shows.
  - Touching every command to add `initiator` is mechanical and does not convert the `WellKnown*` constant holders
    of those commands' families to enums: that conversion stays a change of its own
    ([#33](https://github.com/l2nx/nx-gs-adapter/issues/33)).

- [done] R31. **Check commands of app sessions.** Every app-session type
  a player opens with a start command
  ([`038`](../038-app-offline-sessions.md))
  ships three commands: `Start<Type>Command`, `Stop<Type>Command` and `Check<Type>Command`. A new session type without
  its check command is incomplete.
  - The check takes the start's payload minus the dedup fields (no `idempotencyKey`), with every player choice
    optional: a choice that is absent is not checked, so the platform can check before the player has chosen.
  - Its result is the shared `AppSessionCheckResult {allowed, reason, scope, blockedByCharacterId, retryAt, effectiveDurationMs}`, plus
    `requiredSlots`, `freeSlots`, `requiredWeight`, `freeWeight` (`scope` and the optional `blockedByCharacterId` only with `ALREADY_ACTIVE`, the numbers only
    with `INVENTORY_FULL` and `OVERWEIGHT`) and a nullable `usage` (the activity's current usage
    row, on both answers; offline-fishing.md R16): `reason` is
    the first refusal in the order the start would hit it, `retryAt` is set where the start would set it, and
    `effectiveDurationMs` is what a start with these inputs would run now (`null` when no duration was given or
    `allowed = false`).
  - A refusal is a successful check: `CommandStatus.OK` with `allowed = false`. A `CommandProblem` means the check
    itself failed (expired, invalid input shape, host timeout).
  - The host runs the same step path for check and start and stops before the first side effect: no character
    lock, no spot reservation, no world entry, no session row. One path keeps the two answers from drifting.
  - Read-only: not idempotent by key, never stored, never audited as a start.
  - Offline fishing ships first (`CheckOfflineFishingCommand`); the app private store, which predates the standard,
    gets its check in [#48](https://github.com/l2nx/nx-gs-adapter/issues/48).

**Non-goals:**

- **Per-domain Kafka topics** — single topic; cross-domain ordering per character is the more
  useful invariant than per-domain isolation.
- **Synchronous RPC mode** — replies always go through the replies topic; the web side correlates
  by `Correlation-Id`.
- **Per-handler threading flags** — the SPI is sync plus explicit `ctx.host().sync(...)` /
  `ctx.io()` hops. No `@OnGameThread` annotations or registration-time threading hints.
- **Idempotency / dedup / retry on the adapter side** — at-most-once (R11) makes dedup moot, and a
  failed command is re-issued by the operator, not by the adapter.
- **DLQ for poison records** — a record that fails to deserialize becomes a `VALIDATION_FAILED`
  reply and is left behind. A DLQ becomes a Could when ops shows a real need.
- **Per-handler rate limiting** — `RATE_LIMITED` exists so a handler can self-limit and say so;
  the adapter enforces nothing.
- **Schema registry / wire versioning beyond additive evolution** — same rule as events: adding a
  nullable field is compatible both ways, removing or retyping is one api release that removes the old member, with the straddle on the platform.

### Edge cases

- **`Server-Id` missing / malformed / other server** — record dropped, no reply,
  `other-server-skipped-total`++ (R22). A missing header is a producer bug and logs WARN; a
  wrong-target record is routine on a shared topic and logs DEBUG.
- **`Message-Type` missing** — the adapter cannot route and cannot derive a reply type; it
  replies `UNSUPPORTED_COMMAND` under the literal `CommandResult` type header.
- **`Correlation-Id` missing or malformed** — the handler still runs (correlation is opaque to
  the adapter) and gets a generated UUIDv7 so log tagging works; the reply carries that fallback,
  so the platform cannot correlate it and the caller times out. WARN logged.
- **Handler returns `null`** — wrapped as `INTERNAL_ERROR` with
  `error.cause = "handler-returned-null"`; the SAM contract says non-null.
- **Handler throws `RuntimeException`** — replied as `INTERNAL_ERROR`, stack logged at WARN. There
  is no redelivery to retry into, which is the point: the same input would hit the same bug.
- **Reply producer back-pressure** — replies go into the producer's record accumulator (R13). A
  saturated accumulator blocks `send(...)` up to `delivery.timeout.ms` on the consumer thread,
  which slows the topic but cannot lose the offset position, since the offset was already
  committed.
- **`commandsRepliesTopic` unconfigured** — handlers run to completion, every reply is dropped and
  counted as failed; the web side times out and republishes. Operator misconfiguration, loud in
  the heartbeat.
- **Commit failure** — the whole batch is dropped undispatched (R11). Callers time out and
  `commit-failures-total` is the page-worthy signal; it usually means a broker or ACL problem.
- **Adapter shutdown with in-flight handlers** — `stop()` wakes the poll and joins within
  `shutdown-timeout-ms`; the current record finishes and its reply is handed to the producer
  before the IO pool and the events publisher go down (R17). Records already committed but not yet
  dispatched are lost by design.
- **Deferred handle never completed** — closed by the adapter at `deferred-reply-max-ms` with
  `INTERNAL_ERROR` (R27); a host bug, visible as `deferred-expired-total` rising.
- **Deferred reply after the platform gave up waiting** — published anyway; the platform's durable
  reply reconciler is what records it (nx-gameservers `docs/specs/075-command-reply.md`).
- **`NxAdapter.hostExecutor(...)` never called** — read-only handlers keep working; anything
  hopping to `ctx.host()` throws `IllegalStateException`. WARN at bootstrap (R19).
- **Handshake re-roll mid-life** — the previous consumer is stopped and a new one built behind the
  same facade and registry (R10/R17); registered handlers are untouched. In-flight commands either
  finish or are lost with the dropped batch.

## Technical design

### Overview

Two artifacts. `nx-gs-adapter-api` owns the wire and SPI types — `NxCommand<R>`, `CommandResult`,
`CommandStatus`, `CommandProblem`, the per-group command/result DTOs, and the `NxCommands` /
`CommandHandler` / `CommandContext` / `HostExecutor` / `NxSync` interfaces — with zero runtime
dependencies so hosts and the platform can both compile against it. `nx-gs-adapter-core` owns the
runtime: one Kafka consumer thread, a registry keyed by `Message-Type`, and a reply publisher
riding the existing producer.

### Structure

`nx-gs-adapter-core/.../core/commands/`:

| file                  | role                                                                               |
| --------------------- | ---------------------------------------------------------------------------------- |
| `CommandsBootstrap`   | public factory: `start(...)` / `swap(...)`, consumer property composition          |
| `CommandsConsumer`    | poll loop, commit-before-dispatch, per-record dispatch, reply publish, stats       |
| `CommandTypeRegistry` | `ConcurrentHashMap<simpleName, CommandTypeBinding>`, populated by `NxCommands.on`  |
| `CommandTypeBinding`  | command class + handler + pre-encoded reply-type bytes (R26)                       |
| `NxCommandsImpl`      | the `NxCommands` facade, `AtomicReference<CommandTypeRegistry>` for reconnect swap |
| `CommandContextImpl`  | per-record context (correlation id + session-scoped capabilities)                  |
| `HostExecutorImpl`    | latch-based bounded hop onto the host executor                                     |
| `CommandsConfig`      | resolved `l2nx.commands.*` knobs                                                   |

Everything except `CommandsBootstrap`, `CommandsConsumer` and `CommandsConfig` is
package-private — callers see only the api-side interfaces.

`nx-gs-adapter-api/.../kafka/commands/` holds the envelope trio in the package root and the
command/result DTOs in per-group subpackages; `.../spi/` holds the capability interfaces.

### Key components

- **`CommandsConsumer`** (R11, R13, R22) — the whole dispatch story: one daemon thread, one
  `commitSync` per non-empty batch before any handler runs, one reply per record. Holds all
  counters as `AtomicLong` and renders them into `CommandsStats` on the heartbeat thread.
- **`CommandTypeRegistry` + `CommandTypeBinding`** (R9, R26) — the routing table. The binding
  pre-computes the reply-type bytes at registration so the hot path neither re-derives the name
  nor re-encodes UTF-8.
- **`NxCommandsImpl`** (R10) — the indirection that makes the facade outlive the consumer: hosts
  cache `ctx.commands()` once, the reference behind it is swapped on every reconnect.
- **`HostExecutorImpl`** (R8) — `CountDownLatch` + `AtomicReference` result/error holders, bounded
  `await`. On timeout it abandons the task (which keeps running on the host pool, unobserved) and
  throws rather than waiting forever.

### Dispatch flow

```
poll(pollTimeoutMs)
  └─ empty? → continue
  └─ commitSync()                              ← at-most-once gate
       └─ failed → commit-failures-total++, WARN, drop the whole batch
  └─ per record:
       1. Server-Id != own → other-server-skipped-total++, drop, no reply
       2. Message-Type → CommandTypeRegistry.lookup  → miss: UNSUPPORTED_COMMAND
       3. Correlation-Id → UUID (fallback UUIDv7 on missing/malformed)
       4. gson.fromJson(value, binding.commandClass) → JsonSyntaxException: VALIDATION_FAILED
          initiator missing / invalid, or owner-scoped without a user (R30) → VALIDATION_FAILED
       5. handler.handle(cmd, new CommandContextImpl(...))
            HostExecutorTimeoutException → UNAVAILABLE
            RuntimeException             → INTERNAL_ERROR
            null return                  → INTERNAL_ERROR
            Error                        → no reply; thread unwinds into SafeRunnable
       6. sendReply(corrId, replyTypeBytes, result)   ← fire-and-forget
```

### Decisions

- **At-most-once over at-least-once.** Commands are operator-issued RPCs with a human watching the
  result, not a data stream. Double-executing "delete item" or "send mail" is worse than a visible
  timeout, and pushing idempotency onto every host handler was a permanent tax to buy a guarantee
  nobody wanted. Committing before dispatch also removes the poison-record replay loop for free.
  Cost: a crash mid-handler silently loses the record, which is why `commit-failures-total` and
  the caller-side timeout are the operational signals.
- **Commit failure drops the batch.** The alternative — leave the offsets and retry — turns a
  broker or ACL problem into an infinite redelivery loop that re-runs handlers each time. Dropping
  keeps the failure mode aligned with the at-most-once contract.
- **One status enum with a tier, not a boolean plus an error code.** Callers need two granularities
  — "retry / surface / page" and "exactly what went wrong" — and a tier on each constant gives both
  from one field, with no illegal combinations to validate.
- **A problem body, not a string map.** Failures carry numbers and lists (required vs available
  adena, rejected item ids); `Map<String,String>` forced stringification at the producer and
  re-parsing at the consumer. `CommandProblem` also keeps failure context out of the success
  payload type, so `R` stays a clean success contract.
- **A dedicated `{X}Result` per command.** Even for a "void success" the platform wants
  confirmation data (what was actually deleted, whether the character was logged out), and a
  shared payload type would have made every command's reply shape a runtime question instead of a
  compile-time one.
- **Reply type derived from the command name, not the `R` class.** The adapter must name a reply
  type even for commands it cannot bind (unknown `Message-Type`), and sibling commands
  legitimately share one `R`. Deriving from the command name keeps the header 1:1 with the request
  in both cases.
- **Target-server filtering in the adapter, not per-server topics.** One topic per tenant keeps
  ACLs, topic count and platform-side producer wiring flat; the cost is that every adapter reads
  every tenant record and drops most of them, which is cheap at command volumes.
- **Replies bypass the events queue.** The events publisher's bounded queue drops on overflow,
  which is correct for a stale snapshot and wrong for a reply — a dropped reply has no semantic
  recovery, only a timeout.
- **Owner verification is a typed field behind an interface, not a header (R28).** It is a business
  attestation the handler acts on, and handlers receive the payload, not the record headers. A field
  shows up in the command's contract and its catalog entry; the interface lets a host read it
  generically instead of per command. A header would have needed new plumbing into the handler
  context and left the contract silent about which commands carry it.
- **The initiator is a payload field on every command, not a Kafka header (R30).** It feeds host rules (per-IP
  limits, cooldowns) and audit, so it belongs to the validated contract the handler receives; a header would sit
  outside the DTO, outside validation and outside the catalog. One value object instead of loose per-command
  `masterAccountId` / `initiatorIp` fields gives every command the same shape and one validation point. Its
  vocabulary (`source` + `label`) is the platform's audit vocabulary, so the host sees which part of the platform
  sent a command, not only "user or not".
- **The consumer group is derived from the commands topic (R16).** The topic already carries the tenant and the host
  type, so `topic + "." + serverSlug` gives every host type its own group with one rule. A branch by host type in
  `NxAdapter` would put host-type knowledge where the topic is enough, and the next host type would need another
  branch.
- **A taken `Message-Type` is refused, not replaced (R9).** Hosts register their own command classes into the
  namespace of the platform catalog; a silent last-write-wins let a host class shadow a platform command (or the
  reverse) with only a WARN. Failing the registering module makes the clash visible at the first connect instead of
  as misrouted commands.
- **A failed module's bindings are dropped, not staged (R9).** Collecting a module's registrations and committing
  them after `onConnect` would also be atomic, but `on(...)` could then no longer refuse a clash at the call, and a
  `start` failure would still need a release. Tagging each binding with its module and releasing them on `FAILED`
  covers both phases with one mechanism; holding the consumer until the modules are done (R17) closes the window
  in which a binding about to be dropped could run.
- **A check is a command, not a platform computation (R31).** The start's rules (cooldowns, limits, gear, daily
  allowance) are host rules; a platform-side estimate would duplicate them and drift. Running the start's own steps
  in check mode gives one rule set and one answer. Caching and rate limits of checks are the platform's job.

## Rollout

`CommandInitiator` (R30) is a breaking change for platform-to-host commands and follows the repository's
breaking-change canon (root `CLAUDE.md` › Versioning): one api release adds `initiator` to every command and removes
`masterAccountId` / `initiatorIp` from the four commands that carry them, with no `@Deprecated` copy. Order:

1. The api release ships `CommandInitiator` and the new command shapes.
2. The platform switches to that api and sends `initiator` on every command. Until every game server of the tenant
   has restarted on a host that reads `initiator`, the platform also writes the removed `masterAccountId` /
   `initiatorIp` into the JSON of the four commands through its own legacy mapping (not adapter classes), marked
   `TODO: drop once ...` on the platform. An old host ignores `initiator` and keeps reading the legacy fields.
   Gate before step 3: every platform service that sends commands sends `initiator` before the first host upgrade. A
   host on the new release refuses a command without it (`VALIDATION_FAILED`, `invalid-initiator`), so one sender
   left on the old api breaks its commands on every upgraded server.
3. The host switches in one release: it reads only `initiator` and the core consumer requires it.
4. Gate "every game server of the tenant restarted on the new host" (checked per server by version): the platform
   drops its legacy mapping. Nothing is left in the adapter to remove.

The group from the topic and the refusal of a taken `Message-Type` (R16, R9) ship in `core/v0.57.0`. A game server's
group name does not change, so its committed offsets carry over. A login server's commands topics are issued only to
an adapter reporting `core/v0.57.0` or later at `/connect`: an older adapter would build
`<tenant>.gs.commands.<login server>` and could join the group of a game server with the same slug. A host whose
modules registered one `Message-Type` twice ran on the last registration before; on `core/v0.57.0` the second
registration throws, so such a host removes the duplicate in the release that takes the new core.

Check commands (R31) are additive: until a host registers one, the adapter replies `UNSUPPORTED_COMMAND` and the
platform reports the check as unsupported.

`OwnerVerified` (R28) ships additively in `api/v0.92.0`: an absent field reads as `false`, so a new
host with an old platform keeps its checks, and an old host ignores the field. Release order is free;
the relaxed check takes effect once both the platform sends `true` and the host honours it. The
`@Deprecated` constructors without the flag were the Java-side straddle; `api/v0.93.1` drops them after
the reference host with R28 went live (2026-10-05). The wire stays additive: an old producer still reads as `false`.

`COMMAND_EXPIRED` (R23) is an added enum constant, which is safe only in platform-first order:
release `api/vX.Y.Z`, deploy the platform consumer, and only then let a host start emitting it.

Ordering is enforced at compile time rather than by convention: nx-gameservers has three exhaustive
`switch` expressions over `CommandStatus` with no `default` branch
(`domain/commands/CommandFailures.java`, `domain/privatestore/PrivateStoreBuyService.java`,
`infra/rest/GlobalExceptionHandler.java`), so it will not build against the new api until each one
handles the constant. Picking the HTTP status it maps to is nx-gameservers' call, not this repo's —
but it is owed before the constant can be emitted.

The runtime hazard is the fallback case only: a platform pod still running an older api jar parses
replies with Jackson and fails on the unknown value. The blast radius is one reply —
`CommandReplyConsumer` catches `JacksonException` per record — so the caller times out rather than
the consumer dying.

Separately, dropping `l2nx.commands.reply-flush-timeout-ms` and the drain gate is a config-surface
change in `nx-gs-adapter-core` → `core/vX.Y.Z` minor bump. No coordination is needed: the knob was
inert, and a host that still sets it in `l2nx.properties` is unaffected because unknown keys are
ignored. `CommandsConfig`'s constructor loses a parameter, so any code constructing it directly
(tests, alternate wiring) must drop the argument.

## Open questions

- Reply `Message-Type` is derived from the command class name (R26), but `guide.md` states it
  "matches the R class name" and its lifecycle diagram shows `TransferItemToCharacterCommandResult`
  (keeping the `Command` infix). Both are wrong against the code, and the divergence is observable:
  `DeleteAutoAnnouncementCommand` (`R = Void`) replies as `DeleteAutoAnnouncementResult`, and
  `StartPrivateStorePackageSellCommand` (`R = StartPrivateStoreResult`) replies as
  `StartPrivateStorePackageSellResult`. [resolved: code wins; `guide.md` now states the derivation
  source and both divergent cases.]
- [resolved: `guide.md`'s "no `Void`" absolute softened — `DeleteAutoAnnouncementCommand implements
NxCommand<Void>` is the sanctioned exception, and payload-less `CommandResult.ok()` exists for it.]
- [resolved: `CommandHandler`'s Javadoc described the pre-R11 world ("at-least-once", "handlers MUST
  be idempotent", "the record is redelivered", `errorDetails`) and was rewritten to at-most-once. The
  same stale idempotency advice was removed from the five command DTOs that carried it —
  `TransferCharacterToAccountCommand`, `DeleteItemCommand`, `TransferItemToCharacterCommand`,
  `SendMailCommand`, `TelegramCharacterLinkCommand`. A correlation-id dedup cache was never useful anyway:
  the platform mints a fresh id per dispatch, so a re-issue after a reply timeout does not match it.]
- [resolved: the dead reply-drain machinery is gone — `awaitRepliesDrain()`, `replyFlushTimeoutsTotal`,
  the `pendingReplies` / `replyDrainLock` bookkeeping, and the `l2nx.commands.reply-flush-timeout-ms`
  knob with its parsing and validation. It gated nothing under at-most-once, and
  `KafkaProducer.close(timeout)` in `NxKafka.doShutdown` already waits out in-flight reply sends
  (the consumer stops before the producer closes). Config-surface change → core takes a minor bump.]
- [resolved: inbound partition key is the producer's call and both docs were half right —
  `nx-gameservers` `CommandsSender.publish` passes a nullable `Long`: `characterId` for character-scoped
  commands, `null` otherwise. `MessagingTopics` Javadoc and `guide.md` now both say that.]
- [resolved: single Kafka topic; cross-character cross-domain ordering beats per-domain isolation.]
- [resolved: sync handler + explicit `ctx.host().sync(...)` hop. Auto-hop was rejected because it
  bottlenecks read-only handlers through the game executor.]
- [resolved: DTOs live in `nx-gs-adapter-api` — the adapter owns the canonical catalog — split into
  per-group subpackages for discovery only.]
- [resolved: replies ride a separate topic (`<tenant>.gs.commands.replies`), not a family inside the
  events stream. Different retention SLA, semantically RPC not fact.]
- [resolved: migration off RabbitMQ is a per-command cutover; both consumers ran in parallel and
  RabbitMQ retired with the last migrated command.]
- [resolved: handler `RuntimeException` → `INTERNAL_ERROR` reply. There is no redelivery to retry
  into, and retrying would hit the same bug.]

## Links

- Companion: [`guide.md`](./guide.md) — handler-author walkthrough
- Companion: [`catalog.md`](./catalog.md) — per-command wire contract
- Sibling feature (outbound events, inbound placeholder):
  [`docs/specs/008-messaging.md`](../008-messaging.md)
- Sibling feature (Tier-1 SPI plumbing):
  [`docs/specs/002-adapter-modules/spec.md`](../002-adapter-modules/spec.md)
- Sibling feature (topic delivery contract):
  [`docs/specs/001-adapter-bootstrap.md`](../001-adapter-bootstrap.md)
- Sibling feature (`Server-Id` header stamping):
  [`docs/specs/007-per-server-sync.md`](../007-per-server-sync.md)
- Sibling feature (`NxSync` / force-resync): [`docs/specs/021-force-resync.md`](../021-force-resync.md)
- Follow-up command slice: [`docs/specs/009-commands/send-mail.md`](send-mail.md)
- Follow-up command slice: capability [`player-mail-commands`](../../../openspec/specs/player-mail-commands/spec.md)
- Follow-up command slice: [`docs/specs/009-commands/ban.md`](ban.md)
- Platform side of owner verification (R28): `nx-gameservers/docs/specs/053-character-ownership.md`
