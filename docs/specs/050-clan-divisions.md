# Clan divisions: snapshot and change command

> Owner: @n1rmata
>
> Counterparts: `nx-gameservers/docs/specs/099-clan-divisions.md` (mirror, admin API); the host's own spec is
> local to its repo. Command contract: [009-commands/clan-divisions.md](009-commands/clan-divisions.md).
> Epic: [nx-platform#114](https://github.com/l2nx/nx-platform/issues/114), part
> [nx-gameservers#37](https://github.com/l2nx/nx-gameservers/issues/37).

## Summary

A clan division (`clan-division`) is a named group of clans on a game server that grants access to sieges, zones or
boss rewards. The host owns the set: which divisions exist, their codes, names and order, and which clans are in
each. The platform keeps a mirror per server and changes it only from the host's snapshot.

A division is made of parts the host stores apart: access to its sieges, an access list for its epic bosses, an
access list per raid boss. A clan is a member when it holds every part; a clan holding only some is partial, which a
GM edit of one part leaves behind. The host publishes `ClanDivisionSnapshotEvent` on the `clan` family: every division
of the server with its parts and every clan holding at least one part, each with the parts it misses, so staff see a
partial clan and repair it with the same command. A part also names what it opens: the castles of a siege part, the
bosses a shared boss list covers. It publishes on change, after a platform command and after an in-game edit alike,
plus a heartbeat. The platform changes membership with one command, `ChangeClanDivisionsCommand`: the parts to add and
the parts to remove for one clan, applied all or nothing. The host only executes it; which combinations are allowed is
the platform's policy, checked before the command is sent.

```mermaid
flowchart TB
    A[admin] -->|ChangeClanDivisionsCommand| H[host]
    G[GM in game] --> H
    H -->|ClanDivisionSnapshotEvent| T[(gs.events.clan)]
    T --> P[platform mirror]
```

Wire shape in §2, rules in §3.

## 1. Problem

Builds keep clan access groups in their own mechanics (siege divisions, per-zone or per-boss clan lists), edited
only by GM commands. The platform had no notion of them, so staff could not move clans from the admin panel and the platform
could not show which clan is in which division.

## 2. Wire contract

```text
ClanDivisionSnapshotEvent { eventId UUID, complete boolean, divisions List<ClanDivisionSnapshotEntry>, metadata? }
ClanDivisionSnapshotEntry { code String, name LocalizedText, sortOrder int, parts List<ClanDivisionPart>,
                            clans List<ClanDivisionClan> }
ClanDivisionPart          { type ClanDivisionPartType, npcId Integer?, castleIds List<Integer>, npcIds List<Integer> }
ClanDivisionClan          { clanId long, missing List<ClanDivisionPartKey> }
ClanDivisionPartKey       { type ClanDivisionPartType, npcId Integer? }
enum ClanDivisionPartType { SIEGE, EPIC_BOSS, RAID_BOSS }
```

`ClanDivisionPartKey`, `ClanDivisionPartType` and the code validator `ClanDivisionCode` live in
`domain.clan.division`: the snapshot and the change command (009 `clan-divisions.md`) share them. A part is identified by its key (`type`, `npcId`) within its division; the JSON of
a key is the part's JSON without the lists.

| part type   | glossary    | what the clan holds                                  | `npcId`                                              | lists                                                   |
| ----------- | ----------- | ---------------------------------------------------- | ---------------------------------------------------- | ------------------------------------------------------- |
| `SIEGE`     | `siege`     | the right to register for the sieges of the division | always `null`                                        | `castleIds`: castles whose sieges belong to the division |
| `EPIC_BOSS` | `epic-boss` | access to epic bosses of the division                | the boss, or `null` when one list covers all of them | `npcIds`: the bosses a shared list (`npcId = null`) covers |
| `RAID_BOSS` | `raid-boss` | access to raid bosses of the division                | the boss, or `null` when one list covers all of them | `npcIds`: the bosses a shared list (`npcId = null`) covers |

| family | topic                     | type                        | partition key |
| ------ | ------------------------- | --------------------------- | ------------- |
| `clan` | `<tenant>.gs.events.clan` | `ClanDivisionSnapshotEvent` | `null`        |

## 3. Requirements

**Must:**

- R1. `ClanDivisionSnapshotEvent` joins the `clan` family; `Message-Type` is the simple class name, registered in
  `EventTypeRegistry` with a `null` key.
- R2. `code` is UPPER_SNAKE (`[A-Z][A-Z0-9_]*`), unique within the snapshot, chosen by the host. It is the identifier on
  the wire and in commands; a name is never an identifier.
- R3. `name` is the adapter's `LocalizedText` (`ru`, `en`, `uk`, `es` where the host has them); the platform shows
  it as is. `sortOrder` orders divisions in every platform list.
- R4. `parts` lists what the division is made of, at least one, no repeated (`type`, `npcId`) pair; the host lists
  only divisions that have a part on this server. `clans` lists every clan holding at least one part, no repeated
  `clanId`; an empty list is valid. `missing` names the parts the clan does not hold, each one of `parts`: empty means
  a member, non-empty a partial clan. A clan id is a clan the host knows: a deleted clan is removed from every
  division with the clan.
- R4a. `npcId` is the NPC template id of the boss and is `null` for `SIEGE`. A boss part is per boss when the host
  keeps an access list per boss, `null` when one list covers every boss of that type in the division.
- R4b. Repair is the change command (009 `clan-divisions.md` R2): adding the parts a partial clan misses makes it a
  member; adding or removing any subset of parts is also how staff assign a clan partially.
- R4c. `castleIds` and `npcIds` are never `null` (empty when there is nothing to name) and hold no repeats.
  `castleIds` is filled only on a `SIEGE` part: the castles the host assigns to the division now, empty when none is.
  `npcIds` is filled only on a boss part with `npcId = null`: the NPC template ids of the bosses its list covers, empty
  when the host does not know them. A per-boss part names its boss in `npcId` and has an empty `npcIds`. A castle moved
  to another division reaches the platform with the next snapshot.
- R5. `complete = true`: the snapshot lists every division of the server; the consumer removes divisions missing
  from it. `complete = false`: a source that sees only part of them (a client-side source) lists those it sees; the
  consumer updates them and removes none. Same rule as residences (spec 018) and `ClanDbDto.membersComplete`
  (spec 047).
- R6. The host publishes on change and on a heartbeat; a successful `ChangeClanDivisionsCommand` publishes at once.
  The consumer applies a snapshot only if its `eventId` (UUIDv7) is newer than the last applied one for the server.
- R7. The constructor rejects a `code` that is not UPPER_SNAKE (R2; blank included), a duplicate `code`, a `null`
  `name`, a `null` entry, empty `parts` or two parts with one key, a `SIEGE` part with an `npcId`, a non-positive
  `npcId`, `castleIds` on a part that is not `SIEGE`, `npcIds` on a `SIEGE` part or on a per-boss part, a non-positive
  or repeated id in either list, a repeated or non-positive `clanId` within one entry and a `missing` key that is not
  the key of one of the entry's `parts`.

**Non-goals:**

- Block lists (a clan or a player denied one zone or castle): no consumer.
- Assigning a castle to a division: stays a GM command in the game; the platform only sees the result in
  `castleIds`.
- What a division grants in the game: the platform derives nothing from membership.

## 4. Decisions

- **The host owns the set, not the platform.** A division exists only where game code or game data supports it, so
  a division created on the platform could not be applied. Codes, names and order come from the host and reach the
  platform with no manual step. Rejected: a platform dictionary the host reconciles against (a second copy of the
  same list).
- **Names travel on the wire** as `LocalizedText`, like `Location.name` of gd-sync: the platform has nothing to add.
- **Snapshot on the events channel, not db-sync.** Membership spans several engine tables and code-defined groups;
  a read of the host's managers is simpler, and a server has a handful of divisions.
- **Partial clans travel with the parts they miss** (owner, 2026-12-08): staff must see the real state, not only
  full members, so a clan a GM half-moved is visible and repairable from the admin panel. Rejected: `metadata` (an
  untyped string map the platform would parse by convention) and a per-axis `FULL` / `PARTIAL` flag (does not say
  which boss is missing). A boss part is keyed by the NPC template id, not by the host's list name: the platform
  shows the boss by its catalog id, and a list name is a host token.
- **Full membership per entry, no member delta.** A division holds tens of clans; the whole list is cheaper than
  ordering deltas.
- **Change command with `add` and `remove`, not a full set** (owner, 2026-12-08): a move is one atomic command, and a
  command never overwrites an in-game edit the admin has not seen yet. Rejected: a full set per clan (overwrites
  concurrent edits), separate add and remove commands (a move would not be atomic).
- **The command addresses parts, not whole divisions** (owner, 2026-12-08): staff need a partial assign as well as a
  whole one, and a whole division is just every part the snapshot lists. Was: codes of whole divisions, the host
  writing every part (no partial assign from the admin panel).
- **Allowed combinations are platform policy, not a host rule** (owner, 2026-12-08): which divisions a clan may hold
  together differs per tenant and changes without a host release; the adapter carries no game rules. The host checks
  only that a division and a part exist. Was: the host refused a conflicting set (`DIVISION_CONFLICT`). The platform
  checks against its mirror, so an in-game edit inside one snapshot tick is not seen; GM commands in the game never
  went through the rule anyway.
- **What a part opens travels with it** (`castleIds`, `npcIds`): a part named only "sieges" or "epic bosses" tells
  staff nothing about which castles or bosses it covers, and the platform cannot read the host's tables. Rejected: the
  lists on the division entry (a division may have two shared boss lists, the mapping to parts would be lost), the
  castle snapshot carrying the division (the division owns the assignment it grants).
- **`missing` and command parts are keys** (`ClanDivisionPartKey`): repeating the lists in every clan's `missing` adds
  bytes and nothing else.

## 5. Open questions

None.
