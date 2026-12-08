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
partial clan and repair it with the same command. It publishes on change, after a platform command and after an in-game edit alike, plus a heartbeat. The
platform changes membership with one command, `ChangeClanDivisionsCommand`: codes to add and codes to remove for one
clan, applied all or nothing.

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
ClanDivisionPart          { type ClanDivisionPartType, npcId Integer? }
ClanDivisionClan          { clanId long, missing List<ClanDivisionPart> }
enum ClanDivisionPartType { SIEGE, EPIC_BOSS, RAID_BOSS }
```

| part type   | glossary    | what the clan holds                                    | `npcId`                                                   |
| ----------- | ----------- | ------------------------------------------------------ | --------------------------------------------------------- |
| `SIEGE`     | `siege`     | the right to register for the sieges of the division   | always `null`                                             |
| `EPIC_BOSS` | `epic-boss` | access to epic bosses of the division                  | the boss, or `null` when one list covers all of them      |
| `RAID_BOSS` | `raid-boss` | access to raid bosses of the division                  | the boss, or `null` when one list covers all of them      |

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
- R4b. Repair is the change command (009 `clan-divisions.md` R2): adding a partial clan to its division writes the
  missing parts, removing it clears the parts it holds.
- R5. `complete = true`: the snapshot lists every division of the server; the consumer removes divisions missing
  from it. `complete = false`: a source that sees only part of them (a client-side source) lists those it sees; the
  consumer updates them and removes none. Same rule as residences (spec 018) and `ClanDbDto.membersComplete`
  (spec 047).
- R6. The host publishes on change and on a heartbeat; a successful `ChangeClanDivisionsCommand` publishes at once.
  The consumer applies a snapshot only if its `eventId` (UUIDv7) is newer than the last applied one for the server.
- R7. The constructor rejects a `code` that is not UPPER_SNAKE (R2; blank included), a duplicate `code`, a `null`
  `name`, a `null` entry, empty or repeated `parts`, a `SIEGE` part with an `npcId`, a non-positive `npcId`, a
  repeated or non-positive `clanId` within one entry and a `missing` part that is not one of the entry's `parts`.

**Non-goals:**

- Block lists (a clan or a player denied one zone or castle) and the division of a castle: no consumer.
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

## 5. Open questions

None.
