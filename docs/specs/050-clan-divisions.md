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

The host publishes `ClanDivisionSnapshotEvent` on the `clan` family: every division of the server with its full clan
list. It publishes on change, after a platform command and after an in-game edit alike, plus a heartbeat. The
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
ClanDivisionSnapshotEntry { code String, name LocalizedText, sortOrder int, clanIds List<Long> }
```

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
- R4. `clanIds` is the full membership of that division, no duplicates; an empty list is valid (a division with no
  clans yet). A clan id is a clan the host knows: a deleted clan is removed from every division with the clan.
- R5. `complete = true`: the snapshot lists every division of the server; the consumer removes divisions missing
  from it. `complete = false`: a source that sees only part of them (a client-side source) lists those it sees; the
  consumer updates them and removes none. Same rule as residences (spec 018) and `ClanDbDto.membersComplete`
  (spec 047).
- R6. The host publishes on change and on a heartbeat; a successful `ChangeClanDivisionsCommand` publishes at once.
  The consumer applies a snapshot only if its `eventId` (UUIDv7) is newer than the last applied one for the server.
- R7. The constructor rejects a `code` that is not UPPER_SNAKE (R2; blank included), a duplicate `code`, a `null`
  `name`, a `null` entry and a `null` or duplicate clan id within one entry.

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
- **Full membership per entry, no member delta.** A division holds tens of clans; the whole list is cheaper than
  ordering deltas.
- **Change command with `add` and `remove`, not a full set** (owner, 2026-12-08): a move is one atomic command, and a
  command never overwrites an in-game edit the admin has not seen yet. Rejected: a full set per clan (overwrites
  concurrent edits), separate add and remove commands (a move would not be atomic).

## 5. Open questions

None.
