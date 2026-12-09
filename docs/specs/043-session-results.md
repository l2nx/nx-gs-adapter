# Session results

> Owner: @n1rmata
> Status: the result on the session end released 2026-11-06 (api 0.124.0, core 0.53.0, runtime-sync 0.6.0,
> db-migrations 0.6.0); checkpoints while a session runs (R13-R23) approved 2026-12-09, not released.
> Counterparts: `nx-gameservers/docs/specs/043-sessions/results.md` (storage and reads); the host counterpart holds the
> recorder and its write points.

A session's result travels in numbered blocks: a host cuts its recorder every
`l2nx.session.result.checkpoint-interval-seconds` (300) and on every change of the character's primary activity, and sends what
accrued since the previous block as a `SessionResultCheckpointEvent`; the end of the session carries the last block.
The result of a session is the sum of its blocks, and a missing number tells the platform the sum is partial.

## Problem

The platform knows when a game session started and ended, not what happened in it: what the character gained, spent
and lost, whom it killed, who killed it. The player wants the "current session" view of the game client, for a session
played in the client as well as for one the app ran, while the session runs and after it. Separate statistics streams
would multiply events on the hottest paths of a server, and their sum would never match the inventory.

The session end already reaches the platform once per session, so it carried the whole result. That left two gaps: a
session that runs for hours (an app fishing session, an offline auto hunt) shows nothing until it ends, and statistics
bucketed by the end time put a whole night of hunting into the minute of the logout. The host alone knows where every
change came from, so it keeps recording, and sends what accrued in blocks while the session runs. Statistics are
derived from that data on the platform.

## Requirements

> Siblings: [`013-character-core-extension`](013-character-core-extension.md) (the presence event),
> [`038-app-offline-sessions`](038-app-offline-sessions.md) (engine, table, republish),
> [`042-item-snapshot`](042-item-snapshot.md) (`ItemSnapshot`),
> [`037-schema-migrations`](037-schema-migrations.md) (the column).

**Must:**

- [done] R1. `CharacterPresenceEvent` MUST gain a nullable `result` (`SessionResult`), allowed only with
  `online = false`, on `CLIENT` and `APP` sessions alike. It is the last block of the session (R13), not the
  whole session.
- [done] R2. `CharacterPresenceEvent.charId` MUST become `characterId` in the same release, partition key included.
- [done] R3. The block MUST carry the sections `items`, `uniques`, `experience`, `kills`, `deaths`, `untracked` and the
  fields `partial`, `overflow` ([Shapes](#shapes)).
- [done] R4. The api MUST ship the closed enums `domain.item.ItemSource` and `domain.character.ExperienceSource`.
- [done] R5. A host change that no source maps to MUST reach `untracked` with the raw token in `process`.
- [done] R6. Serialized, `result` MUST fit `SessionResult.MAX_JSON_BYTES` (800,000 UTF-8 bytes). Past it a host folds
  `uniques` into `items` and counts them in `overflow`. A `result` still over it MUST be dropped, not the end: the end of
  a session never depends on its result ([Byte budget](#byte-budget)).
- [done] R7. `OfflineSessionHost` MUST gain `takeSessionResult`, called by the engine once after every `removeFromWorld`
  and once per session left open by a graceful stop ([SPI](#spi)). An end that races a graceful stop whose block the stop
  already kept skips the call and uses the kept block. Its answer is what accrued since the last
  `cutSessionResult` (R18), the whole session when there was none.
- [done] R8. An `APP` end MUST be identical on its first send and on every republish, `result` included, so the
  result is stored in the JSON column `result` of `l2nx_offline_sessions`, written by the close. `resultSequence`
  too: the close writes it into `result_sequence` (R17); `resultActivity` is the session's `activity`, so the row
  already holds it.
- [done] R9. `result` MUST survive a graceful restart of an `APP` session. The graceful stop takes the running block of every
  session left open and writes it into the same column `result`. A restore reads and clears the column and hands the
  block to the host as `OfflineSession.getCarriedResult()`; the host seeds the session's recorder with it, so the next
  block carries it: the next checkpoint, or the end. No block is written to the row while a session runs: blocks go to
  Kafka (R13), the row gets only the next block number (R17). A stop whose host has nothing to give writes an empty
  block, so a restore that finds the column empty means the stop was not graceful: what ran since the last block is
  lost and the end carries `partial = true`, which later restores keep.
- [done] R10. A close of a session whose character was not placed in this JVM MUST carry the block the last graceful stop
  stored, and `result = null` when nothing was carried: a stop or a login before the restore, an `TIME_UP` without
  placement, a refused placement. The host's answer is dropped there. The reason does not decide it: a
  restore that placed the character and failed in `startAction` ends with `RESTORE_FAILED` and has a block.
- [done] R11. The `CharacterPresenceEvent` constructor MUST allow `activity` with `source = CLIENT`, for the native
  offline store ([Native offline store](#native-offline-store)). `activity` stays required with `APP`.
- [done] R12. `LogoutReason` MUST carry `SOLD_OUT`, the end of an offline store that sold or bought everything, native
  or app alike (the former `APP_SOLD_OUT` merged into it,
  [`044`](044-chronicle-agnostic-contract-delivery.md)).
- [done] R13. The api MUST ship `kafka.events.character.SessionResultCheckpointEvent`: one block of a running session,
  what accrued since the previous block, on the `character` family keyed by `characterId`, so a session's start, its
  checkpoints and its end stay in one partition and in order ([Shapes](#shapes)). A block with no rows is never sent.
- [done] R14. A host MUST cut a running session's recorder every `l2nx.session.result.checkpoint-interval-seconds`
  (default `300`, at least `60`, read by `nx-gs-adapter-core`) and send the block. The interval counts
  from the previous cut of either kind (R15), so no block spans more than one interval.
- [todo] R15. A host MUST also cut on every change of the character's primary activity, so one block covers one
  activity. The primary activity is `ActivityType.primaryOf` of the set of activities the character runs at that
  moment, by one precedence for every host: `OFFLINE_TRADE` > `OFFLINE_FISHING` > `OFFLINE_AUTO_HUNT` > `AUTO_HUNT` >
  `FISHING` > `TRADE` > `AUTO_MACRO`. A change inside the set that keeps the primary one is no cut. The checkpoint
  carries it as `activity`, the end as `resultActivity`; `null` means no activity.
- [done] R16. The blocks of a session MUST be numbered from 1 without reuse: a checkpoint carries `sequence`, the end
  `resultSequence`, the number of its own block: the numbers occupied so far + 1, where a block dropped or never sent still occupies its
  number. `resultSequence` is required exactly when the
  end carries `result`. A missing number makes the platform mark the session's result `partial`.
- [done] R17. On an `APP` session the `result` column MUST hold only what accrued since the last checkpoint, and the
  number of the next block MUST outlive a restart, graceful or not: the engine writes it into `result_sequence` before
  it sends a checkpoint, the graceful stop writes it again with the block, and the close writes the end's own number
  there. A restore that cannot read the number re-reads it before the next cut or close; while it stays unknown the
  engine cuts nothing and the end goes out with `result = null`, since a guessed number could repeat one already sent.
- [done] R18. `OfflineSessionHost` MUST gain `cutSessionResult`, called by the engine for a running `APP` session on the
  interval: what accrued since the previous cut or the session start, the recorder starting again from empty
  ([SPI](#spi)). A host that does not override it sends no checkpoints, and its end carries the whole session as
  block 1.
- [todo] R19. On a `CLIENT` session the host owns the cut: its presence publisher side arms the interval, cuts on an
  change of the primary activity, publishes the checkpoint through `NxEvents` and puts `resultSequence` and `resultActivity` on the
  end. It reads the interval from `NxAdapter.sessionResultCheckpointInterval()`.
- [done] R20. A checkpoint is sent once. One the producer could not deliver (a full queue, a failed send, a crash
  before the send) is a gap: no host keeps or retries it, and the platform marks the result `partial`.
- [done] R21. Every block, each checkpoint and the end's, MUST fit `SessionResult.MAX_JSON_BYTES` on its own (R6). A
  checkpoint still over it is dropped whole, which is a gap (R20); an end still over it goes out without `result`,
  `resultSequence` and `resultActivity` ([Byte budget](#byte-budget)).
- [done] R22. `SessionResultExperience` MUST gain a nullable `process` (the raw token, blank becomes `null`): experience
  or SP that no `ExperienceSource` explains travels with `source = null` and a non-blank `process`, the mirror of
  `untracked` for items. `source` is `null` only then.
- [done] R23. The end MUST carry a block whenever the host recorded the session, its sections empty when nothing
  accrued since the last cut, so `result = null` keeps meaning "result unknown".

**Non-goals:**

- Statistics events or counters on the wire: the platform derives statistics from results.
- A result after an abnormal end (the server crashed): `result` is absent; the platform closes the session itself and
  keeps the checkpoints it already has.
- Changes outside a session (a platform command on an offline character): their command results report them.
- A cumulative snapshot of the running result: blocks are deltas (S1).
- Results derived on the platform from runtime or item sync: only the host knows where a change came from (S1).
- A store that keeps a checkpoint for a later retry (R20).
- The recorder itself (hooks, aggregation, reconciliation, row ceiling): a host concern, see the host counterpart.
  This spec is what any host must fill.
- Storage, the `partial` rule on gaps, the open session in the app: `nx-gameservers/docs/specs/043-sessions/results.md`.

### Edge cases

- **Host without a recorder:** `takeSessionResult` answers `null` and its client ends carry no `result`.
- **Host without checkpoints** (an older host, or one that does not override `cutSessionResult`): no checkpoint, the
  end carries the whole session with `resultSequence = 1`.
- **Nothing accrued since the previous cut:** no event and no number used; the timer runs on.
- **`cutSessionResult` throws:** logged, no event, but the number is occupied: the engine writes `n + 1` and sends
  nothing. The host may already have taken its tables, so the loss must show as a gap (S4); whatever it still holds
  goes out with a later block.
- **Several activities at once** (auto hunt with a private store, fishing under an offline store): the block carries
  only `ActivityType.primaryOf` of them, and a change of a secondary one is no cut. One precedence in the api keeps two
  hosts and nx-pulse from attributing the same state differently.
- **An activity that flips back and forth:** each change of the primary one is a cut; a block with no rows is not sent, so short flips
  cost only the blocks that hold something.
- **The write of the next number fails:** logged and counted, the checkpoint still goes out and the engine counts on in
  memory. A graceful stop writes the number again with the block, so a restart after it reuses nothing; only a crash
  before a later write lands leaves the old number in the row, and the platform then reads the reused number as a gap.
- **A restore cannot read `result_sequence`:** logged and counted; the engine reads it again before the next cut or the
  close. While it stays unknown no cut runs and the end goes out with `result = null` (the platform marks the result
  `partial`): a guessed number could repeat one already sent, and the platform would drop that block as a duplicate.
- **A crash of an `APP` session's server:** the checkpoints sent stay; the block since the last of them is lost, the
  row's number is already past the last block sent, so the end after the restore carries the next number and
  `partial = true` (R9).
- **A checkpoint and a graceful stop race:** both run on the session's serial executor; a cut queued after the stop
  took the block does nothing.
- **An end with `result = null` after checkpoints** (a thrown `takeSessionResult`, an unreadable stored block): the
  end says nothing about the number of blocks, so the platform marks the session's result `partial = true`; the blocks
  it holds stay.
- **The same item both gained and lost under one key:** `delta` is the net, `events` the operations. A net of `0` is a
  valid row: it records that the operations happened.
- **`takeSessionResult` throws:** logged, `result = null` or the carried block, the end continues.
- **A restore that placed and failed in `startAction`, with a host that seeds there:** the carried block stands in for the
  host's empty answer.
- **A failed read or clear of the column:** logged and counted, the session goes on. A failed read means `partial`; a
  failed clear only risks a stale block. `RESTORE_FAILED` never depends on the column.
- **A graceful stop:** the seconds between the take and the exit of the JVM are not in the block.
- **A stored `result` a later version cannot parse:** one ERROR, the end goes out with `result = null`, on every
  republish alike.
- **A close the table refused:** the retry queue keeps the same `result` text, so the retry writes what the event
  carried.
- **The JVM stops before such a retry lands:** the row stays open and is restored
  ([`038`](038-app-offline-sessions.md) Engine); the end already published keeps its `result`.

## Technical design

### Overview

A host records what a session changes. While the session runs it cuts the recorder on a timer and on every change of
the character's activity, and sends each non-empty block as a numbered `SessionResultCheckpointEvent`; the end carries
the last block with its number. On a client session the host does all of it and its presence publisher puts the last
block on the end event. On an app session the engine owns the timer: it cuts through the SPI, sends the checkpoint
through its `PresencePublisher`, and at the end fetches the tail, writes it into the closing row and builds the end
from that row, so a republish reproduces the same event.

```mermaid
sequenceDiagram
    participant H as Host recorder
    participant E as Engine or host publisher
    participant K as Kafka, character family
    E->>K: presence online = true
    E->>H: cut, every interval or on an activity change
    H-->>E: block since the previous cut
    E->>K: SessionResultCheckpointEvent sequence 1
    E->>H: cut
    H-->>E: block
    E->>K: SessionResultCheckpointEvent sequence 2
    E->>H: take at the end
    H-->>E: tail since the last cut
    E->>K: presence online = false, result = tail, resultSequence 3
```

### Structure

- `nx-gs-adapter-api` `kafka.events.character.result`: `SessionResult` (+ `recordsNothing()`), `SessionResultItem`,
  `SessionResultUnique`, `SessionResultExperience`, `SessionResultKill`, `SessionResultDeath`,
  `SessionResultUntracked`.
- `nx-gs-adapter-api` `kafka.events.character`: `SessionResultCheckpointEvent`; `CharacterPresenceEvent` gains
  `resultSequence` and `resultActivity`.
- `nx-gs-adapter-api` `domain.item.ItemSource`, `domain.character.ExperienceSource`; `domain.character.ActivityType`
  gains `static @Nullable ActivityType primaryOf(Collection<ActivityType>)` (`null` for an empty set).
- `nx-gs-adapter-api` `spi.provider.OfflineSessionHost.takeSessionResult`, `cutSessionResult`.
- `nx-gs-adapter-core` `NxAdapter.sessionResultCheckpointInterval()`; `core.config`: the key
  `l2nx.session.result.checkpoint-interval-seconds`.
- `nx-gs-adapter-core` `core.appsessions`: the checkpoint timer, the close, the store and `PresencePublisher`;
  `core.events`: `EventTypeRegistry` binds the checkpoint, and the size backstop.
- `nx-gs-db-migrations`: changesets `0014-offline-sessions-result` and `0023-offline-sessions-result-sequence`.

### Shapes

Wire POJOs in the repository's form: final class, final fields, a public constructor with the checks below, builder,
`toBuilder`, value `equals` / `hashCode` / `toString`. List getters never return `null`, and a section absent on the
wire reads as empty. Gson bypasses the constructor, so a consumer re-checks what it depends on.

```java
/**
 * One block of a running session: what accrued since the previous block of the same session. Topic
 * <tenant>.gs.events.character, key characterId, Message-Type SessionResultCheckpointEvent.
 */
public final class SessionResultCheckpointEvent {
    private final UUID eventId;                           // required, UUIDv7: its time is the time of the cut
    private final UUID sessionId;                         // required, the sessionId of the presence events
    private final long characterId;
    private final int sequence;                           // >= 1, the block's number in its session
    private final SessionSource source;                   // required, as on the presence events of the session
    private final @Nullable ActivityType activity;        // the activity the whole block accrued in; null = none
    private final SessionResult result;                   // required, not empty, partial = false
}

public final class CharacterPresenceEvent {
    // ... the fields of 013 and result, unchanged
    private final @Nullable SessionResult result;         // only with online = false: the last block
    private final @Nullable Integer resultSequence;       // required exactly with result, >= 1
    private final @Nullable ActivityType resultActivity;  // only with result: the activity of the last block
}

public final class SessionResult {
    public static final int MAX_JSON_BYTES = 800_000;

    private final boolean partial;
    private final long overflow;                          // >= 0
    private final List<SessionResultItem> items;
    private final List<SessionResultUnique> uniques;
    private final List<SessionResultExperience> experience;
    private final List<SessionResultKill> kills;
    private final List<SessionResultDeath> deaths;
    private final List<SessionResultUntracked> untracked;

    /**
     * No row in any section and overflow = 0: a block that records nothing. Not named isEmpty: bean mappers such as
     * Jackson would emit it as a wire field.
     */
    public boolean recordsNothing();
}

public final class SessionResultItem {
    private final long itemTemplateId;                    // positive
    private final ItemSource source;                      // required
    private final @Nullable Long sourceNpcId;
    private final @Nullable Long sourceCharacterId;
    private final @Nullable String sourceRefId;           // blank becomes null
    private final long delta;                             // signed net
    private final long events;                            // positive
}

public final class SessionResultUnique {
    private final ItemSnapshot item;                      // required
    private final ItemSource source;                      // required
    private final long delta;                             // moved count with its sign, never 0
    private final @Nullable Long sourceNpcId;
    private final @Nullable Long sourceCharacterId;
    private final @Nullable String sourceRefId;           // blank becomes null
}

public final class SessionResultExperience {
    private final @Nullable ExperienceSource source;      // null only with a process
    private final @Nullable Long sourceNpcId;
    private final long exp;                               // signed
    private final long sp;                                // signed
    private final @Nullable String process;               // raw token; blank becomes null; required when source is null
}

public final class SessionResultKill {
    private final @Nullable Long sourceNpcId;             // exactly one of the two
    private final @Nullable Long sourceCharacterId;
    private final long count;                             // positive
}

public final class SessionResultDeath {
    private final @Nullable Long sourceNpcId;             // both null: no known killer
    private final @Nullable Long sourceCharacterId;
    private final long count;                             // positive
}

public final class SessionResultUntracked {
    private final long itemTemplateId;                    // positive
    private final long delta;                             // signed net
    private final @Nullable String process;               // raw token; blank becomes null
}
```

| Field               | Meaning                                                                                                                                                                                                                           |
| ------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `items`             | Stackable items by `(itemTemplateId, source, sourceNpcId, sourceCharacterId, sourceRefId)`, `sourceRefId` is part of the key                                                                                                      |
| `uniques`           | Non-stackable items, one row per item, with their state in the snapshot                                                                                                                                                           |
| `experience`        | Experience and SP by `(source, sourceNpcId)`; what no source explains by `process`, with `source = null` (R22)                                                                                                                    |
| `kills`             | Kills by victim: an NPC template or a character                                                                                                                                                                                   |
| `deaths`            | Deaths by killer                                                                                                                                                                                                                  |
| `untracked`         | What the host saw but no source explains: a change whose `process` token maps to no source, or a difference the reconciliation found                                                                                              |
| `partial`           | On the end only: `true` when a block of the session was lost in a crash of the host (R9). Set by the engine; always `false` on `CLIENT` and on a checkpoint                                                                       |
| `overflow`          | Rows folded away: past the host's row ceiling, or past the byte budget. `0` means nothing was folded                                                                                                                              |
| `process`           | The engine's own token, verbatim, for the platform to see what to map next. On `untracked`: `null` on a row the reconciliation found, which has no operation. On `experience`: set on a row with no `source`, optional beside one |
| `sourceNpcId`       | NPC template id                                                                                                                                                                                                                   |
| `sourceCharacterId` | The other character of the operation                                                                                                                                                                                              |

There is no `kind` or `type` field: `source`, the sign of `delta` and `sourceCharacterId` give the meaning. Location
never appears here: only inventory and equipment count as the character's items, so a change is a change of those.

A folded row loses `sourceRefId` and `sourceCharacterId` and joins the row of the remaining key.

Constructor checks of the checkpoint: `eventId`, `sessionId`, `source` and `result` are required, `sequence` is at
least 1, `result` records something (`recordsNothing()` is false) and not `partial`. `activity` is allowed with every `source`: it is the
activity of the block, not of the session, so a client or headless block of an auto hunt carries `AUTO_HUNT`. The
presence constructor adds: `resultSequence` is required when `result` is set and forbidden without it, at least 1;
`resultActivity` is forbidden without `result`. Builder, `toBuilder` and the value methods carry the new fields.

| Field                         | Meaning                                                                                                                                                           |
| ----------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `sequence` / `resultSequence` | The block's number in its session: 1, 2, ... without reuse; the end's number is the numbers occupied so far + 1 (a dropped or unsent block occupies one). The platform dedups a block by `(sessionId, sequence)`      |
| `activity` / `resultActivity` | The character's primary activity (`ActivityType.primaryOf`) during the whole block (R15). On an `APP` session it is the session's `activity`, which never changes |
| time of a block               | The time of the checkpoint's `eventId`, and of the end's `eventId` for the last block                                                                             |
| sum                           | The session's result is the sum of its blocks; each block keeps its own rows, so a key may appear in several blocks                                               |

### `sourceRefId`

An opaque string that links a row to the event already describing the operation, so the operation is not repeated
here. A consumer joins on it and never parses it. `null` when no such event exists; never empty.

| `source`   | `sourceRefId`                                                                                                  |
| ---------- | -------------------------------------------------------------------------------------------------------------- |
| `EXCHANGE` | `PrivateTradeFinishedEvent.tradeId`                                                                            |
| `TRADE`    | `PrivateStorePurchaseEvent.eventId`                                                                            |
| `MAIL`     | `mailId` of the mail lifecycle event; a host may reuse mail ids, so a join also needs the session's time range |
| any other  | `null`, unless a build has a matching event to name                                                            |

### `ItemSource`

A closed enum, constant name on the wire, read leniently with `fromToken`. Sign of `delta` as the character sees it:
`+` gained, `-` lost.

| Value              | Meaning                                                                               | `delta` | Context fields                                                   |
| ------------------ | ------------------------------------------------------------------------------------- | ------- | ---------------------------------------------------------------- |
| `DROP`             | Picked up from the ground or looted from a kill; thrown on the ground                 | `+` `-` | `sourceNpcId` on loot                                            |
| `SWEEP`            | Sweeper spoil                                                                         | `+`     | `sourceNpcId`                                                    |
| `FISHING`          | Catch                                                                                 | `+`     |                                                                  |
| `QUEST`            | Given or taken by a quest                                                             | `+` `-` | `sourceNpcId` when known                                         |
| `REWARD`           | Reward of a game system with no other source: an event, an online or a daily reward   | `+`     |                                                                  |
| `CRAFT`            | Product made; materials used                                                          | `+` `-` |                                                                  |
| `CONSUME`          | Used up: potions, shots, arrows, bait                                                 | `-`     |                                                                  |
| `ENCHANT`          | Scrolls and stones spent, an item lost to a failed enchant; what the attempt returned | `+` `-` |                                                                  |
| `CRYSTALLIZE`      | Item crystallized; crystals received                                                  | `+` `-` |                                                                  |
| `DEATH_DROP`       | Dropped on death                                                                      | `-`     | killer's `sourceNpcId` or `sourceCharacterId`                    |
| `FEE`              | A fee the game charged: teleport, service, tax                                        | `+` `-` |                                                                  |
| `NPC_BUY`          | The character bought from an NPC: goods gained, payment lost                          | `+` `-` | `sourceNpcId`                                                    |
| `NPC_SELL`         | The character sold to an NPC: goods lost, payment gained                              | `+` `-` | `sourceNpcId`                                                    |
| `MULTISELL`        | Exchange by an NPC list: product gained, ingredients lost                             | `+` `-` | `sourceNpcId` when known                                         |
| `EXCHANGE`         | Direct exchange with a character (the trade window)                                   | `+` `-` | `sourceCharacterId`, `sourceRefId`                               |
| `TRADE`            | Deal in a character's store, on either side                                           | `+` `-` | `sourceCharacterId`, `sourceRefId`                               |
| `MAIL`             | Attachment received, sent, returned or paid for                                       | `+` `-` | `sourceCharacterId`, `sourceRefId`                               |
| `PARTY_DISTRIBUTE` | Loot handed out by the party rule                                                     | `+`     | `sourceCharacterId` when another member's kill or pickup gave it |
| `WAREHOUSE`        | Put into or taken from a warehouse                                                    | `+` `-` |                                                                  |
| `PET`              | Moved between the character and its pet                                               | `+` `-` |                                                                  |
| `FREIGHT`          | Freight sent or received                                                              | `+` `-` |                                                                  |
| `ADMIN`            | Changed by staff in the game                                                          | `+` `-` |                                                                  |
| `DONATE`           | Granted by a paid purchase                                                            | `+`     |                                                                  |
| `PLATFORM`         | Changed by a platform command while the session ran                                   | `+` `-` |                                                                  |

Trade canon: `EXCHANGE` is the direct exchange between two characters, `TRADE` a deal in a character's store. The
store deal travelled as `PRIVATE_STORE` until every game server of the tenant restarted on the host that sends
`EXCHANGE`; only the api release after that gate named it `TRADE`, so `TRADE` never carries two meanings on the wire at
once ([`044`](044-chronicle-agnostic-contract-delivery.md) §4). The stored session results of the host table are
rewritten from `PRIVATE_STORE` to `TRADE` by changeset `0019`.

### `ExperienceSource`

A closed enum in the same form. `exp` and `sp` are signed; the sign below applies to both.

| Value           | Meaning                                                              | Sign    | Context fields |
| --------------- | -------------------------------------------------------------------- | ------- | -------------- |
| `KILL`          | Kill of an NPC                                                       | `+`     | `sourceNpcId`  |
| `QUEST`         | Quest reward                                                         | `+`     |                |
| `REWARD`        | Reward of a game system with no other source                         | `+`     |                |
| `DEATH_PENALTY` | Lost on death                                                        | `-`     |                |
| `SPEND`         | Spent: skill learning or enchanting, a clan spend, a multisell price | `-`     |                |
| `RESURRECT`     | Returned by a resurrection                                           | `+`     |                |
| `ADMIN`         | Changed by staff in the game                                         | `+` `-` |                |
| `PLATFORM`      | Changed by a platform command during the session                     | `+` `-` |                |

Both enums are closed vocabularies: a host cannot invent a token, a new value is an api release first, then the platform,
then the host. Their consumers still tolerate an unknown token: `fromToken` gives `null`, the platform logs it and keeps
the event. An item `source` is never `null` on the wire: what no source explains travels in `untracked`. An experience
`source` is `null` only beside a non-blank `process` (R22), which the platform stores as the unattributed group.

### Example

A checkpoint of an app fishing session, the second block:

```json
{
  "eventId": "01973b5a-1f30-7c02-8a44-6d1e0b9c3f27",
  "sessionId": "01973a10-5e21-7c44-8f02-3b9d4e6a2c55",
  "characterId": 268481234,
  "sequence": 2,
  "source": "APP",
  "activity": "OFFLINE_FISHING",
  "result": {
    "partial": false,
    "overflow": 0,
    "items": [
      { "itemTemplateId": 6411, "source": "FISHING", "delta": 9, "events": 9 },
      {
        "itemTemplateId": 6520,
        "source": "CONSUME",
        "delta": -10,
        "events": 10
      }
    ]
  }
}
```

The end of the same session, its fourth block, after a crash lost what ran before a restore:

```json
{
  "eventId": "01973b6e-8c4a-7a10-9d3e-2f6a1c0b7e11",
  "characterId": 268481234,
  "online": false,
  "source": "APP",
  "activity": "OFFLINE_FISHING",
  "resumed": false,
  "logoutReason": "OVERWEIGHT",
  "sessionId": "01973a10-5e21-7c44-8f02-3b9d4e6a2c55",
  "accountName": "player1",
  "ip": "203.0.113.7",
  "resultSequence": 4,
  "resultActivity": "OFFLINE_FISHING",
  "result": {
    "partial": true,
    "overflow": 0,
    "items": [
      {
        "itemTemplateId": 6411,
        "source": "FISHING",
        "delta": 37,
        "events": 37
      },
      {
        "itemTemplateId": 6520,
        "source": "CONSUME",
        "delta": -41,
        "events": 41
      },
      {
        "itemTemplateId": 57,
        "source": "MAIL",
        "sourceCharacterId": 268470001,
        "sourceRefId": "90817",
        "delta": 150000,
        "events": 1
      }
    ],
    "uniques": [
      {
        "item": {
          "itemId": 1073812,
          "itemTemplateId": 6579,
          "count": 1,
          "enchantLevel": 4,
          "attributes": { "FIRE": 120 },
          "augmentation": { "option1Id": 14561, "option2Id": 16112 }
        },
        "source": "EXCHANGE",
        "delta": 1,
        "sourceCharacterId": 268470002,
        "sourceRefId": "01973b1f-6d02-7b8e-a4c1-77e0d2f4a903"
      }
    ],
    "experience": [
      { "source": "KILL", "sourceNpcId": 20432, "exp": 18230, "sp": 910 }
    ],
    "kills": [{ "sourceNpcId": 20432, "count": 12 }],
    "deaths": [{ "sourceCharacterId": 268470003, "count": 1 }],
    "untracked": [
      { "itemTemplateId": 1864, "delta": -5, "process": "SomeEngineProcess" }
    ]
  }
}
```

### Byte budget

The producer keeps the Kafka default `max.request.size` of 1 MiB, and the adapter sets no override. A larger record
fails with an error a later send cannot fix, and an `APP` end would loop through the republish. `MAX_JSON_BYTES` leaves
room for the rest of the event and the headers. The budget is per block: a checkpoint and the end each carry one
block, so a block of five minutes is typically a few KB and the budget binds only on a burst (a warehouse emptied in
one block).

- **A host folds first.** Past the budget `uniques` become `items` rows and `overflow` counts them, so the numbers
  survive and only the instances are lost. Unattributed `experience` rows add one row per distinct `process` token
  of the block, bounded by the engine's set of operations, so they need no folding of their own.
- **The adapter is the backstop.** On the end, a `result` still over the budget is replaced by `null` with one ERROR,
  `resultSequence` and `resultActivity` with it, so the end goes out. A checkpoint still over the budget has nothing
  to send without its block: it is dropped whole with one ERROR and counted, which the platform sees as a gap (R21).
  On `APP` the engine measures the block before the row closes or before it takes the checkpoint's number, so the
  stored `result` and every send agree and a dropped checkpoint still uses its number; its checkpoints skip the send
  guard, which would only measure them twice. A checkpoint a host sends itself (`CLIENT`) passes the send guard of
  the event type, on the events publisher thread, not in the wire normalizer: that one runs on the caller's game
  thread.
- The size counts the JSON the producer sends, before compression, which is what the producer's limit checks.

### Checkpoints

Who cuts, and when:

| Session  | Recorder | Timer and cut                                                                                    | Sends the checkpoint                    | Activity of a block                                                            |
| -------- | -------- | ------------------------------------------------------------------------------------------------ | --------------------------------------- | ------------------------------------------------------------------------------ |
| `APP`    | host     | engine, per session, through `OfflineSessionHost.cutSessionResult`                               | engine, through its `PresencePublisher` | the session's `activity`; it never changes, so no activity cut                 |
| `CLIENT` | host     | host, beside its presence publisher; interval from `NxAdapter.sessionResultCheckpointInterval()` | host, through `NxEvents.publish`        | `ActivityType.primaryOf` of the host's running activities, cut when it changes |

- **The interval.** `l2nx.session.result.checkpoint-interval-seconds`, read by `nx-gs-adapter-core` at start like
  every `l2nx.*` key; below `60` or not a number is a config error that fails the core. It counts in wall
  time from the previous cut of either kind, or from the session's start or restore.
- **The engine's timer** is armed per session when it starts running (a start or a restore), on
  `nx-app-sessions-scheduler`, and re-armed after each cut; the cut itself runs on the session's serial executor like
  the end timer's check, so it never overlaps the close, the graceful stop's take or another cut, and it does nothing
  unless the session is running and its block was not kept by a stop. Sessions start at different times, so their
  cuts spread out rather than land in one burst. The close and the graceful stop cancel it with the end timer.
- **A cut on `APP`.** `cutSessionResult` → an empty or `null` answer ends the cut; a throw occupies the number and
  sends nothing (the write below runs, the send does not). Otherwise the engine serializes the
  block with the budget, writes the next number (`n + 1`) into the row's `result_sequence`, then sends block `n` with a
  fresh UUIDv7 `eventId` and the session's `activity`. Writing ahead means a crash after the send never reuses `n`; a
  crash between the write and the send leaves a gap, which is what happened.
- **The activity cut on `CLIENT`.** The host computes the set of activities the character runs from its own state,
  from the same signals its runtime-state provider maps into running `ActivityUsage` rows (`activeSince`,
  [`017`](017-character-runtime-activity.md)) of `characteractivityusage`, at the transition itself or on a short tick
  of its own (about a second), and cuts when `ActivityType.primaryOf` of that set changes. runtime-sync is no hook for
  it: it diffs generic rows on its 10-second tick and knows no activity (`CharacterRuntimeDto` has no activity field),
  so a cut there would land up to a tick late and move rows into the wrong activity. The adapter sees no client
  session, so this cut is the host's alone.
- **Delivery.** A checkpoint goes through the events queue once, with the queue's drop policy; it is never republished
  (R20). Before the platform connection exists, `PresencePublisher` buffers it with the presence events, and the
  buffer's overflow drops it like any of them. The end stays acknowledged and republished (`038` R24).
- **The end.** Its `result` is what the take returns, the tail since the last cut; `resultSequence` is the next number,
  `resultActivity` the activity of that tail. It is sent with `result` even when the tail is empty (R23), so the
  platform always learns the number of the last block and `result = null` means only "unknown".

### SPI

```java
/**
 * What accrued since the last cutSessionResult (the whole session when there was none), or null when there is
 * nothing. Called after removeFromWorld of a closing session placed in this JVM, and on a graceful stop for a session
 * left open. The answer is the host's to give up: the engine owns it from here.
 */
default @Nullable SessionResult takeSessionResult(OfflineSession session) {
    return null;
}

/**
 * What accrued since the previous cut or the session start, the carried block included, or null when nothing did;
 * recording goes on from empty. Called on the checkpoint interval while the character runs in the world; calls for one
 * session never overlap each other or takeSessionResult.
 */
default @Nullable SessionResult cutSessionResult(OfflineSession session) {
    return null;
}
```

- `default` so a host without a recorder writes nothing; a host with one overrides it.
- **Why a second method, not a periodic `takeSessionResult`.** The take gives the recorder up: a host that implements
  it today frees the recorder by `sessionId`, so calling it on a running session would silently end the recording for
  the rest of the session. The cut keeps the recorder and resets its content. A host that overrides only the take
  keeps working as before, with no checkpoints (R18).
- **The cut runs while the character is in the world** and the game thread keeps recording into the same recorder. It
  neither hops to the game thread nor waits: the host swaps the session's recorder for an empty one atomically and
  hands over the old one, so a change lands in exactly one block.
- A cut that throws is logged and sends no checkpoint, but on `APP` the engine still occupies its number (writes
  `n + 1`): the host may have taken its tables already, so the loss shows as a gap (S4).
- It reads what `removeFromWorld` left: the character is out of the world by then, so the host takes the recorder of the
  session when it settles the character and keeps it by `sessionId` for this call. No world state is needed here, and the
  method neither hops to the game thread nor waits.
- The engine calls it after every `removeFromWorld`, so a host never leaks a parked recorder, and drops the answer when
  `placeInWorld` did not place the character in this JVM (R10) and on a start that rolls back, which has no end to carry
  it. The phase cannot tell, because a restore that fails after its placement closes from the same path, so the slot
  keeps a "placed" mark.
- A throw is logged and gives `result = null`; the end continues.

### Close and republish

Order of the close ([`038`](038-app-offline-sessions.md) Lifecycle):

1. `stopAction`, `removeFromWorld(returnToOrigin)`.
2. `takeSessionResult`, the tail since the last cut; the engine sets `partial = true` on a session whose restore found
   no carried block, since only it knows. The carried block stands in for an empty answer only while no checkpoint went
   out since the restore: once one did, the host had seeded its recorder and the carried rows are already on the
   platform.
3. The engine serializes the block once and applies the budget.
4. `store.close(id, activeMs, endedAt, reason, resultJson, resultSequence)` writes the text into `result` and the end's
   number into `result_sequence` with the rest of the close; `resultSequence` is `null` exactly when the text is.
5. The end event is built from that text, that number and the row's `activity` as `resultActivity`.

The first send and every republish build `result` and `resultSequence` from the same stored values, with the same
`eventId` as before, so identical means identical (R8). The retry queue carries both too.

Only the republish and a restore read the two columns, in one read. `JdbcOfflineSessionStore.COLUMNS` stays without
them, so reads of open rows and the `038` R21 reads never load a `result`, and `OfflineSession` carries only
`getCarriedResult()`, set on the views a restore hands over: the host has no use for a closed session's block or the
engine's numbering. A restore reads the columns before the placement, keeps the next number in the session's slot
(re-read before the next cut or close when that read failed) and clears `result` once the character is placed, so a stop between two attempts loses nothing. A republish page reads each `result` when its end is sent, not with the page, so a page of 500 ends holds one
block at a time. Queues stay bounded by event count, not bytes: a typical block is a few KB.

### Data model

`l2nx_offline_sessions` carries two columns for the result, `result` from changeset `0014-offline-sessions-result` and
`result_sequence` from `0023-offline-sessions-result-sequence` of `nx-gs-db-migrations` (a formatted SQL file the XML
root includes, one statement for every engine family):

| Column            | Type        | Purpose                                                                                                                                                                                                                                                                                                                   |
| ----------------- | ----------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `result`          | `clob` NULL | The last block of a closed session as JSON, written by the close; `NULL` when there is none. On an open row: the block since the last checkpoint, from a graceful stop until a restore placed the character (R9). Never written while the session runs                                                                    |
| `result_sequence` | `int` NULL  | On an open row: the number of the next block, written before each checkpoint is sent and again by a graceful stop with the block (R17); `NULL` reads as `1`. On a closed row: the number of the end's block, written with `result`; a row closed before this changeset has `NULL` beside its `result`, which the republish reads as `1`. CHECK `result_sequence >= 1` |

Nullable, no backfill: an older row has none, its end was published long ago or, when open across the upgrade, it sent
no checkpoint yet, which is what `NULL` means. An older adapter names its columns and ignores these. The row leaves with
the retention, as every closed row does.

### Native offline store

The client command that leaves a character as an offline trader is two sessions, both with `source = CLIENT`, neither a
row of `l2nx_offline_sessions`. Source says who started a session, activity what it does, so no new `SessionSource`
exists.

1. The game session ends: `online = false`, `logoutReason = OFFLINE`, with its `result`.
2. A new session opens at once, with its own `sessionId`: `online = true`, `source = CLIENT`,
   `activity = OFFLINE_TRADE`.
3. That session ends when the trader leaves the world, with `activity = OFFLINE_TRADE` and a `result` carrying
   the sales.

| The trader leaves because                     | `logoutReason` |
| --------------------------------------------- | -------------- |
| The player logs in with that character        | `LOGOUT`       |
| Everything is sold or bought                  | `SOLD_OUT`     |
| The paid time ran out, or a stop from the app | `KICKED`       |
| Banned                                        | `BANNED`       |
| The server stops                              | `SERVER_STOP`  |

- Every exit goes through one host method that publishes the end, so no path leaves a trader with an open session.
- A restart ends the session: the server stop reports `SERVER_STOP` with its result and the host restores the trader
  under a new `sessionId`. Those starts go out once the host has sent its `ServerStartedEvent`, so they belong to the new
  generation. After that event has gone (a runtime reload of traders) a start publishes at once. `resumed` stays
  `APP`-only.
- Both sessions send checkpoints like any `CLIENT` session; the trader's blocks carry `activity = OFFLINE_TRADE`.
- A crash leaves no end: `result` is absent, the checkpoints sent stay, and the platform's generation close remains the
  fallback.
- The offline fee a restore charges is a `FEE` row of the new session.
- The fee of a sale is not a `FEE` row: a consumer reads it from `PrivateStorePurchaseEvent`.
- The end of a sold-out store can reach the platform before the `PrivateStorePurchaseEvent` with the same `sourceRefId`:
  the two travel on different paths. A consumer tolerates a `sourceRefId` it cannot join yet.

### Integration points

- **The host's presence publisher** sets `result`, `resultSequence` and `resultActivity` on a client end and publishes
  the client checkpoints; the adapter's `core.events` path carries them.
- **`EventTypeRegistry`** takes the partition key of both types from `getCharacterId()` on family `character`; the key
  bytes do not change, so a session's events share a partition. `normalizePresence` rebuilds the event when it
  normalizes `ip` or `hwid`: the rebuild MUST keep `result`, `resultSequence`, `resultActivity`, and `activity` on
  `CLIENT`. The checkpoint gets a send guard (the budget), no normalizer: it carries no client identifier.
- **`NxAdapter.sessionResultCheckpointInterval()`** returns the interval `nx-gs-adapter-core` resolved at start, as a
  `Duration` built from `l2nx.session.result.checkpoint-interval-seconds`, for a host that cuts its client sessions.
- **runtime-sync** is untouched: it neither cuts nor learns about blocks ([Checkpoints](#checkpoints)).
- **Platform and nx-social** read `characterId` and `charId`, stop dropping `activity` on a non-`APP` event, and treat a
  `CLIENT` row with an `activity` as a store row, not as "the player is in game"
  (`nx-gameservers/docs/specs/043-sessions/results.md`).

### Decisions

- **S1. Delta checkpoints, the end carries the last delta** (owner, 2026-12-09). The host cuts its recorder and sends
  what accrued since the previous block; the session's result is the sum of its blocks. Each block is small, written
  once, and dated by its own time, so the platform spreads a session over the real time it ran. Rejected: a cumulative
  snapshot every N minutes (up to 800 KB each, rows rewritten every time, and the statistics still dated by the
  logout); results derived on the platform from runtime or item sync (only the host knows the source of an item, so
  it would be a second, inexact accounting).
- **S2. Every 5 minutes, a host config key** (owner, 2026-12-09). Fresh enough for a running session in the app.
  Rejected: 1 minute, five times the raw rows for little gain. The key is the server operator's, not a platform
  policy: the cost lands on the server's own Kafka traffic. It is `...-interval-seconds`, a number of seconds, as the
  repository's keys carry their unit in the name (owner, 2026-12-09). Rejected: an ISO-8601 duration value.
- **S3. An extra cut on every activity change** (owner, 2026-12-09). One block = one activity, so the rows of a block
  carry it and "gained during auto hunt" is exact rather than a split by time. The cut sits where the host changes
  the activity, not on runtime-sync: that one ticks every 10 s over generic rows and would misplace the rows of the
  tick around the change.
- **One precedence for concurrent activities, in the api** (owner, 2026-12-09). A character can run several
  activities at once; `ActivityType.primaryOf` picks the one a block carries, `OFFLINE_TRADE` > `OFFLINE_FISHING` >
  `OFFLINE_AUTO_HUNT` > `AUTO_HUNT` > `FISHING` > `TRADE` > `AUTO_MACRO`: an offline session's own activity first, then
  what produces most of the gains. In the api, every host and nx-pulse attribute the same state alike. Rejected: a
  list of activities per block (rows would count once per activity), a per-host choice.
- **Experience with no known source is kept, not dropped** (owner, 2026-12-09): `source = null` with the raw
  `process`, as `untracked` does for items, so the sum of a session's experience matches the character and the
  platform sees what to map next. Rejected: forcing an unknown gain into a near `ExperienceSource`.
- **S4. Gaps found by sequence** (owner, 2026-12-09). Blocks are numbered from 1 and the end carries its own number,
  so a lost checkpoint, the last one included, shows as a missing number and the platform marks the result
  `partial`. Hence no retry store on the host (R20): a lost block is reported, not hidden, and a crash would lose an
  in-memory retry anyway. Rejected: acknowledged and republished checkpoints like the end, a per-session queue of
  blocks in the row, written on the hot path for a rare loss the sequence already reports.
- **A new event type in the `character` family, the end stays the session event.** A checkpoint is a fact of a
  running session, so it cannot ride the presence events, which are its start and end. Keyed by `characterId` like
  presence, it shares the partition and the order with them; the end still carries a block, so a session with no
  checkpoint (a short one, an older host) needs no second event.
- **Stored in the row.** R24 of `038` republishes an end from the row until Kafka acknowledges it, with a fixed
  `eventId`. A `result` held only in memory would make the republished end differ from the first send, or lose it.
- **The block goes to the row only at the graceful stop; while running it goes to Kafka.** Each of the take and the
  write at a stop waits 5 s plus `app.session.shutdown.result-millis-per-session` per open session, then the
  `active_ms` flush waits 5 s more, in turn: the stop takes at most 15 s plus twice that per-session time per open
  session. A slot stuck in the host costs only its own block. A periodic write of a hot structure would cost every
  session for the rare crash; the checkpoints already put the running result outside the JVM every interval. The
  stop is the only moment the tail must leave memory; a crash loses the tail since the last checkpoint, as it does for
  `CLIENT`, and `partial` says so.
- **The number is written ahead, every cut.** One integer by primary key per session per interval is what it costs to
  keep numbers unique across a crash; written only at the graceful stop, a restore after a crash would reuse numbers
  already sent, and the platform would read real blocks as duplicates. Written before the send, a crash between the
  two leaves a gap, which is the truth. The graceful stop writes the number again with the block
  (`result_sequence = COALESCE(?, result_sequence)`: a session without a known number keeps the stored one), so a
  failed write-ahead followed by a graceful restart cannot reuse numbers either.
- **A separate SPI method for the cut** ([SPI](#spi)): the take gives the recorder up, the cut keeps it, and a host
  that knows only the take stays correct.
- **The same column.** An open row holds the carried block, a closed row the final one; a restore clears it, so a crash
  after a restore reads as a lost block.
- **The host seeds, the engine does not merge.** The recorder already folds lines, keeps the budget and the caps; a merge
  in the engine would repeat it.
- **`partial` is set by the engine.** The engine knows what a restore found; a host would have to track the same fact.
- **Closed enums, not `WellKnown*`.** The set is a contract of the platform's storage. The raw token stays available
  in `untracked.process`, so a build-specific operation is not lost, per the rule that the wire carries the canonical
  vocabulary with the raw token alongside.
- **`TRADE` became `EXCHANGE`; the store deal became `TRADE` only after the gate** (owner, 2026-12-02,
  [l2nx/nx-gs-adapter#77](https://github.com/l2nx/nx-gs-adapter/issues/77)): the platform trade canon names a store deal
  `trade` and the window exchange `exchange`. `ItemSource.TRADE` first meant the window exchange; renaming both in one
  release would give `TRADE` two meanings while old hosts still send it. Rejected: one release for both renames.
- **The size is checked in the adapter as well.** A host's folding is one implementation among many; the end of a session
  cannot depend on each of them being right.

## Rollout

### The result on the end

Shipped in the single adapter release of [`042`](042-item-snapshot.md), with `db-migrations` and `core`.

1. **Adapter:** the event field, the enums, the SPI method, changeset `0014`, `SOLD_OUT`, the constructor change.
2. **Platform and nx-social:** the `close_reason` CHECKs and `SessionCloseReason` learn `SOLD_OUT` and `OVERWEIGHT`,
   the result tables, the reader for both `charId` and `characterId`, the store-row conditions on `activity`. This step
   lands before the host: a new value and the `CLIENT` + `activity` pair must be accepted before they are sent.
3. **Host:** the recorder, `takeSessionResult`, the native store sessions.
4. **Gate:** every game server of the tenant restarted on the new host; the platform and nx-social drop `charId`.

`result` itself is additive. An old host sends none and the platform reads that as no result.

### Checkpoints

One adapter release of `api`, `core` and `db-migrations`, then the wire-new-value order of the repository: the
platform accepts before a host sends. The meaning of the end's `result` changes from the whole session to the last
block, so the platform must store checkpoints before any host sends them; an older platform would count a session
only by its last block.

1. **Adapter:** `SessionResultCheckpointEvent`, `resultSequence` and `resultActivity` with their constructor checks,
   `SessionResult.recordsNothing()`, `ActivityType.primaryOf`, `SessionResultExperience.process` with the nullable `source`,
   `cutSessionResult`, the key and `NxAdapter.sessionResultCheckpointInterval()`, the
   engine's timer and write-ahead number, changeset `0023`. The presence constructor now requires `resultSequence` with
   `result`, so a host that builds an end with a `result` sets it from the release it takes on.
2. **Platform:** ingest of the checkpoint on the `character` consumer, the sequence and its `partial` rule, the block
   time on the result rows, experience rows with `source = null` and their `process`, the open session in the reads
   (counterpart spec; its aggregate migration has a deadline of about 2026-12-11, stated there). Its reader takes an end with `result` and
   no `resultSequence` from a host on an older api as the whole session, block 1, until the gate below: that mapping
   is the platform's, marked `TODO: drop once ...`.
3. **Host:** `cutSessionResult`, the client timer and activity cut, the end's new fields, all in one release.
4. **Gate:** every game server of the tenant restarted on the new host; the platform drops the reading of an end
   without `resultSequence`.

## Open questions

None.

## Links

- Presence event: [`013-character-core-extension`](013-character-core-extension.md)
- Engine: [`038-app-offline-sessions`](038-app-offline-sessions.md)
- Activity and `ActivityType.primaryOf`: [`017-character-runtime-activity`](017-character-runtime-activity.md)
- Snapshot: [`042-item-snapshot`](042-item-snapshot.md)
- Platform: `nx-gameservers/docs/specs/043-sessions/results.md`, `nx-gameservers/docs/archive/093-item-snapshot-migration.md`
- Host counterpart: not linked here, this repository does not name tenant hosts.
- Epics: [l2nx/nx-platform#23](https://github.com/l2nx/nx-platform/issues/23) (the result on the end),
  [l2nx/nx-platform#121](https://github.com/l2nx/nx-platform/issues/121) (checkpoints)
- Issue: [l2nx/nx-gs-adapter#85](https://github.com/l2nx/nx-gs-adapter/issues/85)
