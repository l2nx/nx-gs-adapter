# Commands — Clan divisions (change)

> Owner: @n1rmata
>
> Snapshot and the division model: [050-clan-divisions.md](../050-clan-divisions.md). Platform:
> `nx-gameservers/docs/specs/099-clan-divisions.md`.

## Problem

Moving a clan between divisions needed a GM in the game. This command lets the platform add parts of divisions to a
clan and remove others in one step, a whole division or only some of its parts; the host applies it and publishes the
new snapshot. Which combinations are allowed is the platform's policy, not the host's.

## Requirements

- R1. `ChangeClanDivisionsCommand` ships in package `clan.division` as `NxCommand<ChangeClanDivisionsResult>`. Fields:

  | Field       | Type                        | Required | Meaning                                                   |
  | ----------- | --------------------------- | -------- | --------------------------------------------------------- |
  | `clanId`    | `long`                      | yes      | Target clan                                               |
  | `add`       | `List<ClanDivisionPartRef>` | yes      | Parts the clan gets; may be empty                         |
  | `remove`    | `List<ClanDivisionPartRef>` | yes      | Parts the clan loses; may be empty                        |
  | `deadline`  | `Instant`                   | yes      | A command received after it is answered `COMMAND_EXPIRED` |
  | `initiator` | initiator                   | yes      | As every command                                          |

  `ClanDivisionPartRef { code String, type ClanDivisionPartType, npcId Integer? }` names one part: the division code
  and the part key of 050 §2 (`ClanDivisionPartKey`, same rules: no `npcId` on `SIEGE`, a positive `npcId`). The
  constructor rejects both lists empty, a `null` or repeated reference and a reference present in both; a wire-path
  payload is re-validated by the host (`VALIDATION_FAILED`).

- R2. Idempotent by construction: adding a part the clan holds, or removing one it does not hold, changes nothing,
  so no `idempotencyKey`. A whole division is every part the snapshot lists for it; adding the parts a partial clan
  misses (050 R4) repairs it. Re-delivery is also dropped by the host's correlation dedup.
- R3. All or nothing on checks: the host resolves every reference against its divisions before it changes anything.
  It checks existence only, no combination rule: the platform applies its own policy before sending. A failure while
  applying (storage down) answers `INTERNAL_ERROR`; the snapshot then shows the real state.
- R4. Success payload `ChangeClanDivisionsResult { clanId long, parts List<ClanDivisionPartRef> }`: every part the
  clan holds after the change. It is for the caller's reply only; the mirror changes from the snapshot (050 R6).
- R5. Refusals:

  | Status              | Reason (`ClanDivisionRefusal.REASON`) | When                                                                                |
  | ------------------- | ------------------------------------- | ----------------------------------------------------------------------------------- |
  | `NOT_FOUND`         | -                                     | no such clan                                                                        |
  | `VALIDATION_FAILED` | `UNKNOWN_DIVISION`                    | a code this server does not have                                                    |
  | `VALIDATION_FAILED` | `UNKNOWN_PART`                        | the division has no part with that key on this server                               |
  | `COMMAND_EXPIRED`   | -                                     | received after `deadline`                                                           |
  | `UNAVAILABLE`       | -                                     | the host has not finished loading its world; transient, the platform may send again |

  With either reason `ClanDivisionRefusal.PART` holds the first offending reference. `ClanDivisionRefusalReason` is a
  closed enum in the package's `model/`, apart from other refusal enums.

- R6. The command has no side effect in the world beyond membership: nobody is moved out of a zone or a siege.

## Decisions

- **`add` + `remove` in one command** — see [050 §4](../050-clan-divisions.md#4-decisions).
- **Parts, not division codes** (owner, 2026-12-08): staff assign a clan partially as well as wholly. Was: division
  codes, every part written by the host.
- **No combination rule on the host** (owner, 2026-12-08): the allowed combinations are per-tenant policy the platform
  keeps in its config. Was: `DIVISION_CONFLICT` with `conflicts` from a rule in the host.
- **`deadline` without `idempotencyKey`.** A late move made on a stale picture must not apply, so the deadline stays;
  the command is idempotent itself, so a business key adds nothing.

## Open questions

None.
