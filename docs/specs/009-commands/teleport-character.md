# Commands - teleport character

> Owner: @n1rmataqq. Issue: [l2nx/nx-gameservers#287](https://github.com/l2nx/nx-gameservers/issues/287) (epic
> [l2nx/nx-pulse#1](https://github.com/l2nx/nx-pulse/issues/1)). Design approved 2026-12-08.
>
> Counterparts: `nx-gameservers/docs/specs/100-character-teleport/spec.md` (platform endpoints, permissions, audit, rate
> limit, `teleportBookmarks` on the character), `nx-pulse/docs/specs/001-headless-sessions/teleport.md` (the first executor: packets, refusal
> mapping, cast reporting).
>
> Related: [`051-teleport-bookmark-sync.md`](../051-teleport-bookmark-sync.md) (the point list the app teleports by),
> [`052-character-cast.md`](../052-character-cast.md) (cast progress on the runtime channel),
> [`spec.md`](spec.md) (rail: `OwnerVerified`, `initiator`, `COMMAND_EXPIRED`, `UNSUPPORTED_COMMAND`).

## Summary

`TeleportCharacterCommand` moves a character that is in the world to a destination the app names, the way the game
does it when the player uses the same action in the client; the reply is the outcome: where the character stands after
the teleport, or a refusal (R1-R5). The destination is typed (`TeleportDestination`): one command for every kind of
teleport, today one type, `BOOKMARK`, a point the player saved in the game (glossary `teleport-bookmark`, the game's
"My Teleports"). `CancelTeleportCommand` aborts a teleport still being cast; the pending teleport then answers
`CAST_CANCELLED` (R6, R7). Refusals carry a closed reason code (R8). There is no settings gate: a server offers the
feature when its points reach the platform ([`051`](../051-teleport-bookmark-sync.md)); a host without it refuses
(R10).

Main path: the app shows the character's points (synced by [`051`](../051-teleport-bookmark-sync.md)), the player picks
one, the platform sends the command; the host checks the game's conditions, the game spends the teleport item and
casts the teleport skill, the cast progress reaches the app through the runtime `cast` field
([`052`](../052-character-cast.md)), and the reply comes once the character has arrived. Failure path: a condition the
game refuses, a cast broken by the game or cancelled by the player, or the session ending during the cast answers a
refusal with its reason.

```mermaid
sequenceDiagram
    participant P as platform
    participant H as host
    P->>H: TeleportCharacterCommand (characterId, destination BOOKMARK id)
    H-->>P: runtime row with cast (skill, startedAt, endsAt)
    H-->>P: reply OK x y z (or refusal with reason)
```

```mermaid
sequenceDiagram
    participant P as platform
    participant H as host
    P->>H: TeleportCharacterCommand
    H-->>P: runtime row with cast
    P->>H: CancelTeleportCommand (characterId)
    H-->>P: teleport reply CAST_CANCELLED
    H-->>P: cancel reply cancelled true
```

## Problem

A player holds a character in the world from the app (a headless session, `session.md`) and wants to move it to a
hunting spot without the game client. In the game the player opens "My Teleports" and uses a point saved earlier; the
app needs the same action as a command. Points are saved, renamed and deleted in the game only; the app reads them and
teleports by them.

Teleport is one action of many kinds: by a saved point today, by a gatekeeper's list or a server's own board later.
Each kind differs only in where the character goes and what the game charges, so the command names the destination,
not the kind of action.

Terms follow the L2NX glossary (kinds from its «Kinds of entity»): `teleport-bookmark` (owned state, existing: a
player-saved teleport point, "My Teleports"), `teleport` (concept, new: moving a character to a destination), `cast`
(concept, new: a skill being cast, with a start and an end, interruptible), `teleport destination` / `destination type`
(concept, new: where a teleport goes and its kind). The new terms land in the nx-l2 public glossary (en + ru) in the
delivery.

## Requirements

**Must:**

- [planned] R1. `TeleportCharacterCommand` and `CancelTeleportCommand` MUST ship as `NxCommand`s in package
  `api.kafka.commands.character.teleport`, routed by their simple names, with result types `TeleportCharacterResult`
  and `CancelTeleportResult`. `TeleportRefusal` (the extension key) sits in the same package; `TeleportDestination`,
  `TeleportDestinationType` and `TeleportRefusalReason` in its `model/`.
- [planned] R2. `TeleportCharacterCommand` payload. The protection, dedup and idempotency fields are the canonical ones
  of every command that changes the game world ([`offline-fishing.md`](offline-fishing.md) R2):

  | Field            | Type                  | Required | Notes                                                                            |
  | ---------------- | --------------------- | -------- | -------------------------------------------------------------------------------- |
  | `characterId`    | `long`                | yes      | Character to teleport                                                            |
  | `destination`    | `TeleportDestination` | yes      | Where it goes (R3)                                                               |
  | `ownerVerified`  | `boolean`             | no       | See R28 in [`spec.md`](spec.md); absent reads as `false`                         |
  | `deadline`       | `Instant`             | yes      | Checked first; past it the host replies `COMMAND_EXPIRED` before any effect (R4) |
  | `idempotencyKey` | `UUID`                | yes      | Business identity of the teleport, stable across retries (R9)                    |

  The command is owner-scoped ([`spec.md`](spec.md) R30): the player is `initiator.userId`. The constructor rejects a
  `null` `destination`, `deadline` or `idempotencyKey`; Gson bypasses the constructor, so the host re-validates
  (`VALIDATION_FAILED` without a reason).

- [planned] R3. `TeleportDestination { type, bookmarkId }`:

  | Field        | Type      | Required       | Notes                                                                                             |
  | ------------ | --------- | -------------- | ------------------------------------------------------------------------------------------------- |
  | `type`       | `String`  | yes            | `TeleportDestinationType` token                                                                   |
  | `bookmarkId` | `Integer` | for `BOOKMARK` | Id of the character's `teleport-bookmark` (the `id` of [`051`](../051-teleport-bookmark-sync.md)) |

  `TeleportDestinationType` is an open vocabulary: an enum whose `name()` is the wire token, with a lenient
  `fromToken` (`null` for an unknown token). `type` stays a `String` on the wire, so a token added in a later api
  release reaches an older host as a string, and that host refuses it with `DESTINATION_UNSUPPORTED` instead of
  failing to deserialize. Today: `BOOKMARK`. The constructor rejects a blank `type` and, for `BOOKMARK`, a missing or
  non-positive `bookmarkId`; a field that does not belong to the type is rejected the same way, so one destination
  never reads two ways. A later type (a gatekeeper's list, a server board) adds its token and its own fields to
  `TeleportDestination`, additively.

- [planned] R4. `TeleportCharacterResult { x, y, z }` (`int`): where the character stands after the teleport. The
  reply comes once the character has arrived, never at the cast start: a cast the game breaks must reach the app as an
  outcome. The deadline is checked only before the host does anything: once the host has acted (for nx-pulse: sent
  the first packet), it replies the real outcome even past the deadline (a late reply), never
  `COMMAND_EXPIRED`: the game may already have spent the teleport item, so "expired" would invite a retry that spends a
  second one.
- [planned] R5. Execution follows the game. The host performs the teleport the way the game does it for the player's
  own request of that destination type: the game's conditions, its cost (for `BOOKMARK` the game's teleport item, or
  whatever the server charges), its cast and its move. The host adds no rules of its own beyond the refusals of R8.
  The cast is reported on the runtime channel as `CharacterRuntimeDto.cast` ([`052`](../052-character-cast.md)) while
  it runs.
- [planned] R6. `CancelTeleportCommand` payload:

  | Field            | Type      | Required | Notes                                                    |
  | ---------------- | --------- | -------- | -------------------------------------------------------- |
  | `characterId`    | `long`    | yes      | Character whose teleport is cancelled                    |
  | `ownerVerified`  | `boolean` | no       | See R28 in [`spec.md`](spec.md); absent reads as `false` |
  | `deadline`       | `Instant` | yes      | As in R2                                                 |
  | `idempotencyKey` | `UUID`    | yes      | As in R2                                                 |

  Owner-scoped like the teleport. The platform sends `ownerVerified = false` without a fresh ownership check: the
  cancel spends and unlocks nothing (the field stays on the wire per [`spec.md`](spec.md) R28). The host aborts the teleport cast the way the player's own cancel in the client does
  (the game's cast cancel); the game's cost already spent stays spent.

- [planned] R7. `CancelTeleportResult { cancelled }` (`boolean`). `true`: a teleport of this character was being cast
  and is aborted; the pending `TeleportCharacterCommand` answers `CAST_CANCELLED`. `false`: no teleport was in
  progress or its cast has not started yet (already arrived, already refused, not cast yet, the character is not in
  the world); nothing is sent to
  the game. `false` is a success, not an error: cancel is idempotent. The cancel has no refusal reasons of its own;
  only the rail statuses apply (`COMMAND_EXPIRED`, `VALIDATION_FAILED`, `UNSUPPORTED_COMMAND`, `UNAVAILABLE`).
- [planned] R8. Refusals of `TeleportCharacterCommand` carry a reason code under `TeleportRefusal.REASON` in
  `CommandProblem.extensions`, from the closed enum `TeleportRefusalReason` (table below). One enum for every
  destination type; a later type adds its own values (for example a price the character cannot pay) by the order of a
  new closed-enum value (`CLAUDE.md` › Breaking wire changes: api first, then the platform, then the host). It is a
  separate enum from `ReviveRefusalReason` and `AppSessionRefusalReason`: teleport shares only some codes with them.
- [planned] R9. Idempotency. A retry with the same `idempotencyKey` MUST NOT teleport twice or spend the teleport item
  twice. Who records the outcome depends on the host:
  - An embedded host records the outcome under `idempotencyKey` in the command receipts store
    ([`040`](../040-command-receipts.md)); a retry with the same key answers the recorded result. Without it a retry
    after success would teleport again and spend another item.
  - nx-pulse keeps no outcome store: it deduplicates a redelivered Kafka record by its `Correlation-Id`, and the
    platform never sends a command with the same `idempotencyKey` twice: it answers a player's retry with the outcome
    recorded in its own command audit (`nx-pulse/docs/specs/001-headless-sessions/session.md` §1 and its decision
    "Повторная доставка команд", `nx-gameservers/docs/specs/034-commands/spec.md` §2.5).
- [planned] R10. A host without teleport support. An embedded host with no handler: the adapter answers
  `UNSUPPORTED_COMMAND` (adapter-emitted, [`spec.md`](spec.md) R23), as for any unknown command; it publishes no
  `teleportbookmarks` rows, so the platform has no points to offer. A host that handles
  the command but not the destination type answers `DESTINATION_UNSUPPORTED`. `UNSUPPORTED_COMMAND` is the answer for
  "this host has no teleport at all"; `DESTINATION_UNSUPPORTED` for "this host teleports, but not there".
- [host rule] R11. Bans ([`spec.md`](spec.md) R29). A host refuses a character with an active in-game BAN or JAIL
  with `FORBIDDEN` and `CHARACTER_BANNED` / `CHARACTER_JAILED`, BAN checked before JAIL. Both codes are in
  `TeleportRefusalReason` from the first api release, so a host that implements the command later needs no new enum
  value. nx-pulse acts as the player's client and the game server applies its own rules: a banned account never enters
  the world (`NO_HEADLESS_SESSION`); a jailed character is `CHARACTER_JAILED` when the host can tell it from the game's
  refusal, otherwise the game's refusal maps as any other restricted place.

### Reason codes

| Reason                    | When                                                                                                                                   | Status                          |
| ------------------------- | -------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------- |
| `CHARACTER_BANNED`        | Active in-game ban ([`spec.md`](spec.md) R29)                                                                                          | `FORBIDDEN`                     |
| `CHARACTER_JAILED`        | Jailed ([`spec.md`](spec.md) R29)                                                                                                      | `FORBIDDEN`                     |
| `COMMAND_EXPIRED`         | `deadline` passed before the host acted (R4)                                                                                           | rail ([`spec.md`](spec.md) R23) |
| `NO_HEADLESS_SESSION`     | The character has no headless session (not in the world), or its session ended before the teleport finished (disconnect, drain, fence) | `INVALID_STATE`                 |
| `DESTINATION_UNSUPPORTED` | The host does not support `destination.type` (an unknown token included)                                                               | `VALIDATION_FAILED`             |
| `DESTINATION_NOT_FOUND`   | The character has no destination with that identity (a point deleted in the game, a stale list)                                        | `INVALID_STATE`                 |
| `NO_TELEPORT_ITEM`        | The character lacks the item the game spends on this teleport                                                                          | `INVALID_STATE`                 |
| `IN_COMBAT`               | The character is in combat                                                                                                             | `INVALID_STATE`                 |
| `CHARACTER_DEAD`          | The character is dead                                                                                                                  | `INVALID_STATE`                 |
| `RESTRICTED_STATE`        | A state of the character forbids it: siege, duel, olympiad, flying, paralysed, in water                                                | `INVALID_STATE`                 |
| `RESTRICTED_ZONE`         | The place forbids it: a zone without teleports, a timed hunting zone, a vehicle                                                        | `INVALID_STATE`                 |
| `TELEPORT_IN_PROGRESS`    | Another teleport of this character is still pending                                                                                    | `INVALID_STATE`                 |
| `CAST_CANCELLED`          | The cast was aborted by `CancelTeleportCommand`                                                                                        | `INVALID_STATE`                 |
| `CAST_INTERRUPTED`        | The cast broke without our cancel (the game interrupted it: an attack stun, death during the cast, the player's own action)            | `INVALID_STATE`                 |

The `rail` row is a `CommandStatus` the command rail answers with ([`spec.md`](spec.md) R23), not a constant of the
reason enum. A missing character is `NOT_FOUND` without a reason code, as for every command; a malformed payload is
`VALIDATION_FAILED` without one. Status mapping follows the revive precedent ([`revive-character.md`](revive-character.md)):
a token the host cannot serve is `VALIDATION_FAILED` (as `RESTART_POINT_UNSUPPORTED`), a ban or jail is `FORBIDDEN`
(R29), everything else the world decides is `INVALID_STATE`. `DESTINATION_NOT_FOUND` is `INVALID_STATE`, not `NOT_FOUND`: the destination is a state of the
character that changed (as `RESTART_POINT_UNAVAILABLE`), and `NOT_FOUND` stays reserved for the character itself, so a
consumer never has to read the reason to tell a missing character from a missing point.

`NO_HEADLESS_SESSION` was `NOT_IN_GAME` until the api release of [`enchant-item.md`](enchant-item.md) (owner,
2026-12-10): a breaking wire rename in `TeleportRefusalReason` and `AutoHuntRefusalReason` with no deprecated copy and no
straddle: the platform does not read `NOT_IN_GAME`, the headless host ships the rename in the platform's deploy window
([`enchant-item.md`](enchant-item.md) › Rollout).

### Edge-flow table

| Situation                                               | Outcome                                                                                                                        |
| ------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------ |
| Point exists, conditions met, item in the inventory     | Item spent, cast reported in `cast`, character moved; `OK` with `x`, `y`, `z`                                                  |
| Pending teleport, then `CancelTeleportCommand`          | Cast aborted; the teleport answers `CAST_CANCELLED`, the cancel answers `{cancelled: true}`; the item stays spent (game rule)  |
| `CancelTeleportCommand` with no teleport pending        | `{cancelled: false}`, nothing sent to the game                                                                                 |
| Second `TeleportCharacterCommand` while one is pending  | The second answers `TELEPORT_IN_PROGRESS`; the first goes on                                                                   |
| Session ends during the cast (disconnect, drain, fence) | The pending teleport answers `NO_HEADLESS_SESSION`; a later cancel answers `{cancelled: false}`                                |
| Cast broken by the game (stun, attack interrupt, death) | `CAST_INTERRUPTED`; the item stays spent                                                                                       |
| `destination.type` unknown to the host                  | `DESTINATION_UNSUPPORTED` (`VALIDATION_FAILED`), nothing read or spent                                                         |
| Point deleted in the game before the command            | `DESTINATION_NOT_FOUND`; the deletion reaches the platform as a new full point set ([`051`](../051-teleport-bookmark-sync.md)) |
| No teleport item                                        | `NO_TELEPORT_ITEM`, nothing cast                                                                                               |
| Retry with the same `idempotencyKey` after the outcome  | Embedded host: the recorded result; nx-pulse: never reaches it, the platform answers from its audit (R9)                       |
| `deadline` passed when the host picks the command up    | `COMMAND_EXPIRED`, nothing read or spent                                                                                       |
| `deadline` passes after the host acted                  | The real outcome, late; never `COMMAND_EXPIRED` (R4)                                                                           |

## Technical design

### Wire shape

Plain Java 8 command, result and value classes with builders, `equals`, `hashCode`, `toString`, as
`ReviveCharacterCommand`. `TeleportRefusal` holds the `REASON` extension key, as `ReviveRefusal`.
`TeleportDestinationType.fromToken` delegates to `Vocabularies.fromToken`. Both commands implement `OwnerVerified`
(default `ownerScoped() = true`) and join the owner-verification lists of [`spec.md`](spec.md) R28 and
[`catalog.md`](catalog.md) › Owner verification in the delivery.

```json
{
  "characterId": 268481234,
  "destination": { "type": "BOOKMARK", "bookmarkId": 3 },
  "ownerVerified": true,
  "deadline": "2026-12-08T12:00:30Z",
  "idempotencyKey": "6c1f3a0e-5d0b-5b8e-9a51-0e2f1c4d7a10",
  "initiator": { "source": "user", "userId": "…" }
}
```

A refusal reply: `status = INVALID_STATE`, `problem.extensions.reason = "NO_TELEPORT_ITEM"`.

### Host semantics (summary)

- The host keeps at most one pending teleport per character; the reply to the teleport waits for the arrival, the
  refusal or the session end, never longer than the game's own cast and move take.
- The host maps the game's own refusals (system messages, a failed action) to the reason codes; the mapping is the
  host's document (for nx-pulse its `teleport.md`). A game refusal the host cannot classify is `INVALID_STATE` without
  a reason, logged, never a guessed code.
- The cast field ([`052`](../052-character-cast.md)) is reported from the real cast the game starts, not computed from
  game data: the outcome and the progress both come from the game.

## Rollout

Order: api minor release (commands, results, refusal enum, the sync DTO of [`051`](../051-teleport-bookmark-sync.md),
`cast` of [`052`](../052-character-cast.md), and `AppSettings.appSession` turned nullable,
[`038`](../038-app-offline-sessions.md) R29); nx-gameservers (endpoints, ingest, `appSession` null-tolerant readers)
before the executor; nx-pulse (handler, sync, cast). An older host does not know the commands and answers
`UNSUPPORTED_COMMAND`. The app offers teleport where the character's `teleportBookmarks` is not `null`, and enables it
while the character is in the world. Delivery step outside the specs: the public settings page
(`docs/public/{en,ru}/configuration.md`) states that the `appSession` group may be absent.

## Decisions

- **One teleport command with a typed destination** (owner, 2026-12-08): one command, one endpoint, one permission,
  one refusal enum, one audit and limit; a later kind of teleport (gatekeeper list, server board) is a new
  `TeleportDestinationType` token, not a new command. Rejected: a command per teleport kind (duplicated rails; the
  app's favourites mix kinds). Revive is not part of this domain: death plus a restart point, its own refusals.
- **The reply is the outcome** (owner, 2026-12-08): one reply, after arrival or refusal. Rejected: a reply at cast
  start with the cast end time (a cast the game breaks would be invisible to the app).
- **Cast progress from the real cast** (owner, 2026-12-08): the generic runtime field `cast`
  ([`052`](../052-character-cast.md)). Rejected: the cast time from game data (no real start, depends on the
  completeness of the tenant's game data).
- **Cancel is a second command** (owner, 2026-12-08), idempotent: `{cancelled: false}` when nothing is pending, not an
  error.
- **App scope v1: list and teleport only** (owner, 2026-12-08): saving, renaming and deleting points stay in the game.
  Rejected for v1: managing points from the app.
- **No settings gate in v1** (owner, 2026-12-08, revision 2): availability is the presence of the character's points,
  which only a host that supports the feature syncs; no `FEATURE_DISABLED` code. Was: key
  `app.character.teleport.bookmark.enabled` with snapshot group `character.teleport.bookmark` and `FEATURE_DISABLED`;
  dropped because no server needs a switch yet. A per-server switch, with the key, the code and the `APP` snapshot of
  nx-pulse servers, comes back with [l2nx/nx-pulse#35](https://github.com/l2nx/nx-pulse/issues/35).
- **`DESTINATION_NOT_FOUND` is `INVALID_STATE`**: see Reason codes; `NOT_FOUND` stays the character's.
- **Ban and jail codes in v1** (owner, 2026-12-08, by R29): `CHARACTER_BANNED` / `CHARACTER_JAILED` ship in the first
  enum release. Rejected: adding them when an embedded host implements the command (a later closed-enum value with its
  api-platform-host order).
- **`ownerVerified` on the cancel** (owner, 2026-12-08, by R28): the cancel is owner-scoped like the teleport, and an
  owner-scoped command implements `OwnerVerified`.
- **The cancel aborts only a teleport** (this spec): `cancelled` reports a teleport in progress, so a later generic
  cast (auto-hunt) is never cancelled by `CancelTeleportCommand`.

## Out of scope

- Managing points from the app (save, rename, delete): a later delivery, if ever.
- Other destination types: gatekeeper lists, server boards, instance entrances; and platform-side favourites across
  kinds. Each comes as a new token of the same command.
- Embedded hosts implementing the command: the contract is tenant-agnostic, a host without support refuses (R10).

## Open questions

None.

## Links

- [`spec.md`](spec.md), [`catalog.md`](catalog.md), [`revive-character.md`](revive-character.md),
  [`session.md`](session.md)
- [`040-command-receipts.md`](../040-command-receipts.md),
  [`051-teleport-bookmark-sync.md`](../051-teleport-bookmark-sync.md), [`052-character-cast.md`](../052-character-cast.md)
- `nx-gameservers/docs/specs/100-character-teleport/spec.md`, `nx-pulse/docs/specs/001-headless-sessions/teleport.md`
