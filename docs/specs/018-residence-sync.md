# Residence sync: castles, fortresses, clan halls

> Owner: @n1rmata
>
> Counterparts: `nx-gameservers/docs/specs/045-world-state-snapshots/spec.md` (ingest),
> `nx-gameservers/docs/specs/081-internal-event-schedule.md` (siege entries),
> `nx-pulse/docs/specs/005-clan-and-residence-observation.md` (client-side source). Epic:
> [nx-platform#114](https://github.com/l2nx/nx-platform/issues/114), part 3:
> [nx-gameservers#274](https://github.com/l2nx/nx-gameservers/issues/274).

## Summary

Three kinds of residence, each its own event family and topic: `castle`, `fortress`, `clanhall`. Each family
carries a periodic full snapshot of every residence of that kind on the server: id, name, owning clan, since when it
owns it, and the next siege. The siege is one value type for all three, `ResidenceSiege`: a recurring schedule as an
RRULE when the residence has one, plus the concrete moments of the next or current siege. The `castle` family also
carries `SiegeFinishedEvent`, one per ended castle siege.

A snapshot replaces the consumer's view of that kind of residence, gated by the UUIDv7 of `eventId`. A client-side
source that cannot resolve an owner to a clan id sends a partial snapshot (`complete = false`): the consumer
updates the listed residences and deletes none.

```mermaid
flowchart TB
    H[host or client-side source] -->|CastleSnapshotEvent<br/>SiegeFinishedEvent| C[(gs.events.castle)]
    H -->|FortressSnapshotEvent| F[(gs.events.fortress)]
    H -->|ClanHallSnapshotEvent| L[(gs.events.clanhall)]
    C --> P[platform: residences + siege schedule]
    F --> P
    L --> P
```

Ownership history is not here: the clan log carries `RESIDENCE_ACQUIRED` / `RESIDENCE_LOST` (spec 048). Wire shape
in §2.

## 1. Problem

The platform wants every residence of a server, who owns it and when its next siege is, so it can show them and
notify players before a siege. Until now only castles crossed the adapter, with siege fields of their own and the
legacy weekly `RecurringSchedule`; fortresses and clan halls did not cross at all. Every L2 build has castles; High
Five builds also have fortresses and clan halls with sieges, Essence builds have clan halls sold at auction and few
fortresses, so a field a build lacks is `null`.

## 2. Wire contract

```text
ResidenceSiege {
  schedule            String?    RFC 5545: "DTSTART:<UTC>Z" + "RRULE:..."; recurring sieges only
  startsAt            Instant?   the next or the current siege
  registrationEndsAt  Instant?
  endsAt              Instant?
}

CastleSnapshotEvent   { eventId UUID, complete boolean, castles List<CastleSnapshotEntry>, metadata? }
CastleSnapshotEntry   { castleId int, name String?, ownerClanId Long?, ownedSince Instant?,
                        siege ResidenceSiege?, metadata? }

FortressSnapshotEvent { eventId UUID, complete boolean, fortresses List<FortressSnapshotEntry>, metadata? }
FortressSnapshotEntry { fortressId int, name String?, ownerClanId Long?, ownedSince Instant?, siege ResidenceSiege? }

ClanHallSnapshotEvent { eventId UUID, complete boolean, clanHalls List<ClanHallSnapshotEntry>, metadata? }
ClanHallSnapshotEntry { clanHallId int, name String?, ownerClanId Long?, ownedSince Instant?, siege ResidenceSiege? }

SiegeFinishedEvent    { eventId UUID, castleId int, castleName String?, siegeStartedAt Instant?,
                        outcome String (SiegeOutcome token), winnerClanId Long?, attackerClanIds List<Long>,
                        defenderClanIds List<Long>, metadata? }
```

| family     | topic                         | types                                       | partition key                  |
| ---------- | ----------------------------- | ------------------------------------------- | ------------------------------ |
| `castle`   | `<tenant>.gs.events.castle`   | `CastleSnapshotEvent`, `SiegeFinishedEvent` | `null`; `castleId` (8-byte BE) |
| `fortress` | `<tenant>.gs.events.fortress` | `FortressSnapshotEvent`                     | `null`                         |
| `clanhall` | `<tenant>.gs.events.clanhall` | `ClanHallSnapshotEvent`                     | `null`                         |

## 3. Requirements

**Must:**

- [done] R1. Family `castle` with `CastleSnapshotEvent` and `SiegeFinishedEvent`; `Message-Type` = simple class name.
- [done] R2. `ResidenceSiege` ships in `domain.residence` with the shape of §2. `schedule` is set only for a
  residence whose sieges recur by rule (castles, siegeable clan halls); a siege set by an in-game action (a
  fortress siege starts after a clan registers) has `startsAt` and no `schedule`. `startsAt` is the siege the game
  has already fixed, which may differ from the rule (an owner picked another hour). Times are UTC; the host
  converts its local clock (RRULE canon: `DTSTART` with `Z`, no `TZID`).
- [done] R3. `CastleSnapshotEntry` carries the shape of §2. Moved against the old shape: `nextSiegeAt` →
  `siege.startsAt`, `registrationEndsAt` → `siege.registrationEndsAt`, `siegeEndsAt` → `siege.endsAt`, `schedule`
  (`RecurringSchedule`) → `siege.schedule` (RRULE). New: `ownedSince`.
- [done] R4. Family `fortress` with `FortressSnapshotEvent` / `FortressSnapshotEntry`, family `clanhall` with
  `ClanHallSnapshotEvent` / `ClanHallSnapshotEntry`, shapes of §2, registered in `EventTypeRegistry` with a `null`
  key. A clan hall that is not taken by siege (sold at auction, granted) has `siege = null`.
- [done] R5. `complete = true`: the snapshot lists every residence of its kind on the server; a consumer removes
  those missing from a newer snapshot. `complete = false`: the source lists only residences whose owner it could
  resolve to a clan id; a consumer updates them and removes none.
- [done] R6. `ownerClanId` is `null` for an unowned residence (a host maps its engine's "no owner" sentinel).
  `ownedSince` is the moment the current owner took it, `null` when the host does not know it.
- [done] R7. `name` is the residence's English name: the platform has no residence catalog and shows it as the
  `en` translation. A blank name becomes `null`.
- [done] R8. `SiegeFinishedEvent`: one per ended castle siege. `outcome` is a token of the open vocabulary enum
  `SiegeOutcome` (`captured`, `defended`, `draw`; `fromToken` reads an unknown one as `null`); `winnerClanId` is the
  post-siege holder, `null` on `draw`, and always appears in its side's list.

**Non-goals:**

- Ownership history: the clan log (spec 048).
- Fortress and clan hall siege results, clan hall auctions (bids, end time), clan hall grade and lease, fortress
  size and castle contract, residence functions, castle tax and treasury: no consumer yet.
- Siege notifications themselves: [nx-social#76](https://github.com/l2nx/nx-social/issues/76).

## 4. Decisions

- **Snapshot on the events channel, not db-sync.** A siege time is computed in memory by the siege scheduler and
  ownership often lives on the clan row; a read of the in-memory residence managers is simpler and fresher, and a
  server has a few dozen residences at most.
- **One family per kind, not one `residence` family.** The kinds share only owner and siege; each snapshot replaces
  one kind at a time. One topic per event domain (spec 048 §5) holds: each kind is a domain.
- **One siege value type for all kinds** (owner, 2026-12-07): consumers (siege notifications) read every kind the
  same way.
- **`schedule` and `startsAt` side by side.** They are different facts: the rule and the siege the game already
  fixed. A fortress has only the second. Rejected: a one-occurrence RRULE for a fortress (the RRULE canon keeps
  one-off moments as `Instant`).
- **`complete` flag for client-side sources.** A game client sees only the owning clan's name; a name is never an
  identifier, so a source that cannot map it to a clan id leaves the residence out and says the snapshot is
  partial. Same rule as `ClanDbDto.membersComplete` (spec 047).
- **No `previousOwnerClanId` on `SiegeFinishedEvent`.** At siege end the engine has already moved ownership.

## 5. Delivery

R3 is a breaking change: one api release moves the castle fields into `siege` and removes the old ones, no
`@Deprecated`. Hosts switch in their next release. The platform reads the old castle shape with its own legacy
mapping until every game server of the tenant has restarted on the new host. This closes the castle part of
[#40](https://github.com/l2nx/nx-gs-adapter/issues/40) (`RecurringSchedule` to RRULE); boss respawns and game
events keep the old shape until that issue.

nx-tenants returns the `fortress` and `clanhall` families in `/connect`; the topics are created with them.

## 6. Open questions

None.
