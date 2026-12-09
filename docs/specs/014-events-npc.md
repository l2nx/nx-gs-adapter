# Events — NPC death and respawn (family `npc`)

> Owner: @n1rmata
> Status: api and core implemented (R1-R5), not released; platform side (R6-R9) open. Replaces the `raid` family (`RaidKillEvent`, `BossRespawnSnapshotEvent`) in one
> breaking api release. Epic [l2nx/nx-platform#119](https://github.com/l2nx/nx-platform/issues/119), delivery
> [l2nx/nx-platform#120](https://github.com/l2nx/nx-platform/issues/120).
> Counterparts: `nx-gameservers/docs/specs/042-npc-deaths.md` (ingest, `gs.npc_*` tables, the legacy reader of the
> `raid` topic), `nx-l2/docs/public/en/glossary.md` (`npc`, `npc-template`, `npc-death`, `drop-protection`,
> `respawn`, `party-snapshot`, `command-channel-snapshot`).

## Summary

The `npc` family carries facts about NPCs on topic `<tenant>.gs.events.npc`. `NpcDeathEvent` is the death of an NPC
the source chose to report: who killed it, which characters took part and how much of their damage the game counted
toward drop-protection, who got drop-protection and what fell (§2). `NpcRespawnSnapshotEvent` is the full respawn
state of the NPCs the source tracks: status, the respawn rule (`NpcRespawnRule`: a delay after death or a recurring
schedule, plus an optional random window) and the moments it gives (§3). People in both events are
`CharacterSnapshot`s ([`045`](045-character-snapshot.md)), so the clan, party and command channel at the moment of
death travel with each of them.

Two kinds of source fill the same contract (§4). A game-server host knows everything: aggro list, drop-protection,
rolled drops. A headless source (nx-pulse) sees only client packets and sends `null` for what it cannot see; `null`
in this family always means "the source does not know", an empty list means "none". Which NPCs a source reports is its
own choice; the NPC kind (raid boss, epic boss, ...) is never on the wire: the platform takes it from
`NpcTemplate.type` of `npcTemplateId`.

The family replaces `raid` in one breaking api release (§5). Hosts switch at once; the platform reads the old `raid`
topic with its own legacy mapping until every game server of the tenant has restarted on the new host, then the
`raid` topic and its `/connect` entry go away.

```mermaid
flowchart TB
    H[game-server host: drop-protection, aggro list, rolled drops] -->|NpcDeathEvent key=npcTemplateId| T[(tenant.gs.events.npc)]
    H -->|NpcRespawnSnapshotEvent unkeyed| T
    P[nx-pulse: client packets only, unknown fields null] -->|NpcDeathEvent| T
    T --> G[nx-gameservers: gs.npc_deaths, gs.npc_respawns]
    G --> C[cube, admin-web, nx-ai, nx-wiki, nx-social]
```

```mermaid
flowchart TB
    O[old host, not restarted] -->|RaidKillEvent, BossRespawnSnapshotEvent| R[(tenant.gs.events.raid)]
    N[new host] -->|NpcDeathEvent, NpcRespawnSnapshotEvent| T[(tenant.gs.events.npc)]
    R -->|platform-private legacy mapping until the gate| G[nx-gameservers]
    T --> G
```

## Problem

The platform needs a durable record of how a boss fight ended: who killed the NPC, who took part, who got the drop
and what fell, plus when each tracked NPC comes back. The record has to match what the game actually did. The `raid`
family it replaces failed that in several ways: the damage it carried was the full damage while the game assigns
drop-protection by damage counted under its own rules, so the event named another drop owner than the game did; its
actor type `RaidActor` repeated a part of `CharacterSnapshot`; it carried the NPC name and level the catalog already
has; and the respawn snapshot used lowercase open-string statuses and a home-grown weekly schedule instead of the
platform's enum and RRULE canon. "Raid" is also not an entity: the thing that dies and respawns is an `npc`.

## Requirements

**Must:**

- [done] R1. The api MUST ship the family in `kafka.events.npc` (events in the root, supporting types in
  `kafka.events.npc.model`, rule of [`034`](034-api-package-layout.md)): `NpcDeathEvent`,
  `NpcRespawnSnapshotEvent`; `model.NpcDeathParticipant`, `model.NpcDeathDrop`, `model.NpcRespawnEntry`,
  `model.NpcRespawnStatus`; and the shared `domain.npc.NpcRespawnRule` (§3.1), a property of an NPC spawn rather than of
  this event, so later carriers (mobs, a spawn sync) reuse it. Immutable POJOs, Java 8, builder, `equals` /
  `hashCode` / `toString`, Gson `-parameters` names.
- [done] R2. The package `kafka.events.raid` (`kill.RaidKillEvent`, `kill.RaidActor`, `kill.RaidDropItem`,
  `respawn.BossRespawnSnapshotEvent`, `respawn.BossRespawnEntry`, `respawn.WellKnownBossStatuses`) MUST be removed in
  the same release. `kafka.events.schedule.RecurringSchedule` stays only for `GameEventEntry`; its move to RRULE is
  [l2nx/nx-gs-adapter#40](https://github.com/l2nx/nx-gs-adapter/issues/40).
- [done] R3. `KillerType` MUST move from `kafka.events.character.model` to `domain.world`, shared by
  `CharacterDeathEvent` and `NpcDeathEvent`; its constants and wire values do not change. Its Javadoc speaks of a
  victim, not a character (`SELF`: the victim itself).
- [done] R4. `NpcDeathEvent` MUST carry the fields of §2 and `NpcRespawnSnapshotEvent` those of §3.
- [done] R5. `EventTypeRegistry` (core) MUST register both events under family `npc`: `NpcDeathEvent` keyed by
  `npcTemplateId` (8-byte big-endian), `NpcRespawnSnapshotEvent` unkeyed (`null`, like the residence snapshots).
  Both go through the generic `NxEvents.publish(Object)`; its game-loop contract is unchanged.
- [todo] R6. nx-tenants `/connect` MUST return `MessagingTopics.events["npc"]` = `<slug>.gs.events.npc`, and keep
  `events["raid"]` until the gate of §5. nx-infra MUST declare the topic `<tenant>.gs.events.npc` with the same
  settings as `raid` today: 2 partitions, replication 1, retention 3 h (`10800000` ms). The topic is a replay buffer;
  persistence is the consumer's.
- [todo] R7. A host MUST publish `NpcDeathEvent` from the same drop-protection result the game used to hand out the
  drop, in the same death call: `participants[].damage` and `dropOwner` are what the game counted, never a second
  calculation (§4.1).
- [todo] R8. A host MUST publish `NpcRespawnSnapshotEvent` as a full snapshot on its own cadence; statuses from
  `NpcRespawnStatus`, the rule as `NpcRespawnRule` (§3.1), `nextRespawnAt` the moment the game actually rolled.

**Should:**

- [todo] R9. A headless source (nx-pulse) MAY publish `NpcDeathEvent` for deaths it observes, with the fields it
  cannot see set to `null` (§4.2). It never publishes `NpcRespawnSnapshotEvent`: it has no respawn state.

## 1. Family and topic

| Family | Topic                    | Message types                              | Partition key                                 |
| ------ | ------------------------ | ------------------------------------------ | --------------------------------------------- |
| `npc`  | `<tenant>.gs.events.npc` | `NpcDeathEvent`, `NpcRespawnSnapshotEvent` | `npcTemplateId` (8-byte BE); snapshot: `null` |

Dispatch is by the `Message-Type` header ([`008`](008-messaging.md)). Deaths of one NPC template land on one
partition, so a template's death history is consumed in order. `eventId` of both events is a UUIDv7: its time prefix
is the moment of the fact, consumers dedupe on it (at-least-once delivery).

## 2. `NpcDeathEvent`

```
NpcDeathEvent
  UUID                        eventId               UUIDv7, the moment of death; idempotency key
  int                         npcTemplateId         template of the NPC that died; partition key
  Long?                       reflectionId          null = open world (or unknown to the source)
  Integer?                    x, y, z               position of the NPC at death
  KillerType?                 killerType            CHARACTER / NPC / SELF; null = cannot be attributed
  CharacterSnapshot?          killer                only with killerType = CHARACTER
  Integer?                    killerNpcTemplateId   only with killerType = NPC; int like npcTemplateId
  List<NpcDeathParticipant>?  participants          null = unknown to the source; empty = none
  CharacterSnapshot?          dropOwner             who got drop-protection; null = nobody or unknown
  List<NpcDeathDrop>?         drops                 null = unknown to the source; empty = nothing fell

NpcDeathParticipant
  CharacterSnapshot           character             required
  long                        damage                >= 0, damage counted toward drop-protection

NpcDeathDrop
  long                        itemTemplateId        > 0, a template: a roll has no item instance yet (042 R7)
  long                        itemTemplateCount     >= 1
  Integer?                    enchantLevel          null when the item has no enchant level
```

- **Killer.** The same scheme as `CharacterDeathEvent` ([`019`](019-death-status-ratings-events.md) R1): `killer` is
  set exactly with `CHARACTER` (a kill by a pet or summon carries the owner), `killerNpcTemplateId` exactly with
  `NPC`, `SELF` is the NPC's own effect (a self-destruct skill). The last hit confers nothing; it is a narrative fact.
- **Participants.** Who counts as taking part is the source's rule; the reference host takes characters on the aggro
  list with damage or hate, plus party and command channel members of those characters. One entry per character
  (damage of its summons is summed into the owner); a character in the list with `damage = 0` took part but had no
  counted damage (a healer, a buffer, a fighter outside the counting radius). Order carries no meaning.
- **Damage** is only the damage the game counted toward drop-protection. Other damage affects nothing in the game, so
  the event does not carry it.
- **Drop owner** is the character the game gave drop-protection to. When the game grants protection to a group, the
  group is the one in `dropOwner.party` / `dropOwner.commandChannel`, and `dropOwner` is its representative by the
  game's rules: consumers aggregate a group's kills by the group id, not by `dropOwner.characterId`.
- **Snapshots** are built at the moment of death; `null` inside a snapshot means unknown, as in
  [`045`](045-character-snapshot.md) R3.
- **Constructor checks** (Gson bypasses them, so a consumer re-checks what it depends on): `eventId` required;
  `npcTemplateId`, `killerNpcTemplateId` and `itemTemplateId` positive; `itemTemplateCount >= 1`; `damage >= 0`; participant
  `character` required; a `null` element in `participants` / `drops` is rejected. The killer pairing is checked by the constructor, as on `CharacterDeathEvent`.
- **Not on the wire:** the NPC name and level (the `npctemplate` catalog has them), the NPC kind (`NpcTemplate.type`),
  a free `metadata` map.

## 3. `NpcRespawnSnapshotEvent`

```
NpcRespawnSnapshotEvent
  UUID                    eventId         UUIDv7
  List<NpcRespawnEntry>   npcs            required, every NPC the source tracks; empty = it tracks none

NpcRespawnEntry
  int                     npcTemplateId   > 0, upsert key
  NpcRespawnStatus        status          required
  NpcRespawnRule?         respawn         the NPC's respawn rule; null = the source does not know it
  Instant?                nextRespawnAt   only with DEAD: the moment the game rolled; null = unknown
  Instant?                windowStartAt   only with DEAD and respawn.window: start of the current window

enum NpcRespawnStatus { ALIVE, IN_COMBAT, DEAD }
```

- **Full snapshot, not a delta:** a consumer drops NPCs absent from a newer snapshot. Order between snapshots is by
  `eventId`.
- **Statuses.** `ALIVE`: up and idle. `IN_COMBAT`: up and being fought (a consumer that does not model combat treats
  it as alive). `DEAD`: counting toward respawn. Closed enum, constant name on the wire; a new value follows the
  closed-vocabulary order of the root `CLAUDE.md` (adapter, then platform, then host).
- **`nextRespawnAt`** is the exact moment, a random point inside the window when the rule has one. It is meant for
  internal surfaces; which surfaces may show it is the platform's rule over the model, not part of this contract.
- **`windowStartAt`** is the base of the current respawn (§3.1): death + `delay`, or the schedule occurrence the rolled
  moment belongs to. `nextRespawnAt` lies in `[windowStartAt, windowStartAt + window]`. `null` when the rule has no
  window, when the NPC is not `DEAD`, or when the source does not know the base (it lost the death moment).
- **Constructor checks:** `npcTemplateId` positive, `status` required, no `null` element in `npcs`;
  `nextRespawnAt` / `windowStartAt` only with `DEAD`; `windowStartAt` only with `respawn.window`.
  Gson bypasses constructors, so consumers re-check what they depend on.
- **Not on the wire:** level (the catalog has it), a free `metadata` map on the entry or the event.

### 3.1 `NpcRespawnRule` (`domain.npc`)

One model for every NPC that respawns: epic boss, raid boss, mob.

```
NpcRespawnRule
  Duration?   delay      after death; > 0
  String?     schedule   RFC 5545 in UTC: "DTSTART:<UTC>Z" + one or more "RRULE:..." lines
  Duration?   window     respawn at a random moment in [base, base + window]; null = exactly at base; > 0
```

- **Exactly one of `delay` / `schedule`** (constructor check). `base` = death + `delay`, or an occurrence of
  `schedule`.
- **`schedule`** follows the RRULE canon of `ResidenceSiege.schedule` ([`018`](018-residence-sync.md)): `DTSTART` in
  UTC with `Z`, no `TZID`, lines separated by `
`; the host converts its local clock and republishes when the offset
  changes. Several `RRULE` lines are allowed: slots with different times on different days (Monday 18:00 and Wednesday
  20:00) are not one rule, and their union is the schedule. RFC 5545 permits several `RRULE` properties (marked SHOULD
  NOT); the parsers in use read them as a union (ical4j, lib-recur, the `rrule` npm package). A blank value becomes
  `null` before the one-of check.
- **`window`** is the same for every line of the schedule. A zero `window` becomes `null`, and the entry then carries no `windowStartAt` (an engine
  random part of 0 maps to no window). A host whose slots carry
  different windows cannot express the rule and sends `respawn = null`.
- **Wire form:** `Duration` as an ISO-8601 string (`PT6H`, `PT30M`), the adapter's Gson adapter (`NxGsonAdapters`).
- `RecurringSchedule` / `RecurringSlot` (`OffsetTime` slots with `jitterMinutes`) are not used: they stay only for
  `GameEventEntry` (R2).

## 4. Sources

### 4.1 Game-server host

The host owns the fight state, so it fills every field. Which NPCs it reports is its choice (the reference host:
raid and epic bosses, never their minions); it does not classify them on the wire.

- One drop-protection calculation per death, shared by the drop, any reward or penalty logic hanging on the same
  death, and the event (R7). The event is published after the drop is rolled, from the same death call.
- `drops` are the rolled rewards of that death.
- Party and command channel ids are the host's stable group UUIDs ([`045`](045-character-snapshot.md) R8, R10).
- Any failure inside the publishing path is logged and swallowed: the game thread never fails because of the event.

How a host computes drop-protection and hooks its death path is described in the host's own spec, not here.

### 4.2 Headless source (nx-pulse)

nx-pulse sees only the packets of its own sessions: the NPC's death, its template id and position, and a killer when
its client saw the blow. It cannot see the aggro list of another character's fight, drop-protection or the roll, so
it sends `participants`, `dropOwner` and `drops` as `null` (unknown), not empty.

## 5. Rollout

One breaking release, by the rule of the root `CLAUDE.md` → "Breaking wire changes":

1. **Adapter** (api breaking release + core re-release): `npc` family and the `CharacterSnapshot` change of
   [`045`](045-character-snapshot.md) R10 in, `raid` package out, `KillerType` moved (R2, R3). No deprecated copies.
2. **Platform first** (deployed before any host runs the new api):
   - nx-tenants returns both `events["npc"]` and `events["raid"]`; nx-infra has both topics.
   - nx-gameservers consumes `npc` and, with its own private legacy DTOs (`TODO: drop once all GS restarted`), the
     old `raid` topic; both forms land in the same `gs.npc_*` tables. Its PvP-kill reader reads both forms of
     `CharacterSnapshot` the same way.
3. **Hosts** switch in one release: only `npc` and the new snapshot from then on. nx-pulse moves in the same release.
4. **Gate:** every game server of the tenant restarted on the new host. Then nx-gameservers drops its legacy
   mapping, nx-tenants drops `events["raid"]` and nx-infra deletes `<tenant>.gs.events.raid` (item in
   `nx-gameservers/docs/TODO.md`).

Migration note for host authors: `RaidKillEvent` → `NpcDeathEvent` (`bossNpcId` → `npcTemplateId`, `instanceId` →
`reflectionId`, `lastHit` → `killerType` + `killer` / `killerNpcTemplateId`, `RaidActor` → `CharacterSnapshot` in
`NpcDeathParticipant` / `dropOwner`, `damageDealt` → `damage` with the counted meaning, `RaidDropItem` →
`NpcDeathDrop`; `bossName`, `bossLevel`, `metadata` removed); `BossRespawnSnapshotEvent` → `NpcRespawnSnapshotEvent`
(`bosses` → `npcs`, `npcId` → `npcTemplateId`, lowercase status strings → `NpcRespawnStatus`, `schedule`
(`RecurringSchedule`) → `respawn` (`NpcRespawnRule`: slots → `schedule` RRULE lines, `jitterMinutes` → `window`, a
delay respawn → `delay`), `windowStartAt` new; `level`, `metadata` removed).

## Decisions

1. **Family `npc`, one topic per entity** (owner, 2026-12-09): the thing that dies and respawns is an NPC; there is no
   parent entity "raid". Topics are per entity, as `character` and `clan`. Rejected: keeping `raid` (names no entity);
   a `boss` family (a boss is one kind of NPC, and the kind is the template's, not the wire's).
2. **Respawn moves with death** (owner, 2026-12-09): otherwise `raid` would live on with one event. Rejected: moving
   only the death.
3. **Damage is the counted damage only** (owner, 2026-12-09): the event reflects what the game did, and no other
   damage affects the game. Rejected: full damage next to counted damage (stored, never used); full damage alone (the
   old shape, which named another owner than the game).
4. **`dropOwner` is the real drop-protection owner** from the same calculation as the drop (owner, 2026-12-09).
   Rejected: a separate calculation for the event (the source of the drop owner mismatch the `raid` family had).
5. **People are `CharacterSnapshot`s, the participant adds only `damage`** (owner, 2026-12-09): the snapshot already
   has clan, alliance, party and command channel, and names that survive renames. Rejected: `RaidActor` (a partial
   copy of the snapshot without name, level or position).
6. **Killer as on `CharacterDeathEvent`** (owner, 2026-12-09): `killerType` + `killer` / `killerNpcTemplateId`, so a
   consumer reads deaths of characters and of NPCs one way. Rejected: `lastHit` as a character only (an NPC killer
   could not be expressed).
7. **`null` = unknown, empty = none** (owner, 2026-12-09): a headless source can send the contract without inventing
   empty lists. Rejected: required lists (an empty list from nx-pulse would read as "nobody took part").
8. **Canon names** (owner, 2026-12-09): `npcTemplateId` and `killerNpcTemplateId` (the id is a template's,
   `npc-template` in the glossary), `reflectionId` (an instanced zone is a `reflection`). `CharacterDeathEvent.killerNpcId`
   keeps its divergent name until that contract is touched; this release only moves `KillerType`.
9. **No name, level, kind or `metadata` on the wire** (owner, 2026-12-09): the catalog owns name and level, the
   template owns the kind; a free map has no reader and no contract.
10. **Closed `NpcRespawnStatus`** (owner, 2026-12-09): the platform canon for vocabularies. Rejected: open lowercase
    strings with `WellKnownBossStatuses`.
11. **One respawn model for every NPC: `NpcRespawnRule {delay | schedule, window}`** (owner, 2026-12-09). An NPC
    respawns either a delay after death or on a recurring schedule, in both cases exactly at the base or at a random
    moment of a window after it; the engine's centred random (`respawn_delay ± respawn_random`) and the cron `~N`
    modifier are both a base plus a window. The type lives in `domain.npc`, so mobs reuse it when they join the
    snapshot. Rejected: `RecurringSchedule` with `OffsetTime` slots and `jitterMinutes` (the one exception to the
    UTC-only wire rule, and no delay respawn); a window only for schedules (a delay respawn has one too); a centred
    window `delay ± random` (two models of one window); an iCalendar `DURATION` component per slot (a component
    grammar no consumer parses, for what one field says).
12. **Several `RRULE` lines in one `schedule`** (owner, 2026-12-09): slots with different times per day are a union of
    rules; RFC 5545 allows several `RRULE` and the parsers in use read them. Rejected: a list of rule strings (a second
    schedule form next to `ResidenceSiege.schedule`); `null` for multi-slot patterns (loses real schedules).
13. **`nextRespawnAt` exact, `windowStartAt` separate** (owner, 2026-12-09): the rolled moment is a fact internal
    surfaces need, the window start is what a player-facing surface may show; both come from the host, which alone
    knows the rolled moment. Privacy (which surface shows what) is a platform rule over this model, not part of the
    contract. Rejected: the host sending only the window (internal surfaces lose the exact moment); the platform
    deriving the window start from the schedule (repeats the host's resolution of the rule).
14. **`KillerType` in `domain.world`**: two families use it, so it leaves the `character` event slice for the shared
    vocabulary next to `ActorKind` (owner, 2026-12-09: a shared domain package; the package is the main session's
    call by the layout rule of [`034`](034-api-package-layout.md)). Rejected: `domain.character` (an NPC is not a
    character), a new `domain.death` (one enum, the `world` slice already holds actor kinds).

## Out of scope

- **NPC kind or division on the wire** — removed in `api/v0.93.1` (`RaidBossKind`, `WellKnownBossDivisions`); the
  platform groups by `NpcTemplate.type` and its own division settings.
- **Drop claims** (who picked an item up), fight duration, healing done, raid points — no consumer; a new message type
  on this family when one appears.
- **Spawn and engage events** — the respawn snapshot carries `IN_COMBAT`; no separate event.
- **Per-tenant boss notifications and nx-printer `epic*` templates** — separate issues under the epic, platform side.
- **`CharacterDeathEvent.killerNpcId` rename** — its own change (Decision 8).

## Open questions

None.

## Links

- [`008-messaging`](008-messaging.md) — topics, `Message-Type`, UUIDv7 idempotency.
- [`019-death-status-ratings-events`](019-death-status-ratings-events.md) — `CharacterDeathEvent`, the killer scheme.
- [`045-character-snapshot`](045-character-snapshot.md) — `CharacterSnapshot`, `PartySnapshot`,
  `CommandChannelSnapshot`.
- [`042-item-snapshot`](042-item-snapshot.md) R7 — why a drop is a template reference.
- [`018-residence-sync`](018-residence-sync.md) — the RRULE canon.
- [l2nx/nx-gs-adapter#40](https://github.com/l2nx/nx-gs-adapter/issues/40) — `GameEventEntry` off `RecurringSchedule`.
