# Commands — Clan divisions (change)

> Owner: @n1rmata
>
> Snapshot and the division model: [050-clan-divisions.md](../050-clan-divisions.md). Platform:
> `nx-gameservers/docs/specs/099-clan-divisions.md`.

## Problem

Moving a clan between divisions needed a GM in the game. This command lets the platform add a clan to divisions and
remove it from others in one step; the host applies it with its own rules and publishes the new snapshot.

## Requirements

- R1. `ChangeClanDivisionsCommand` ships in package `clan.division` as `NxCommand<ChangeClanDivisionsResult>`. Fields:

  | Field       | Type          | Required | Meaning                                                   |
  | ----------- | ------------- | -------- | --------------------------------------------------------- |
  | `clanId`    | `long`        | yes      | Target clan                                               |
  | `add`       | `Set<String>` | yes      | Division codes the clan joins; may be empty               |
  | `remove`    | `Set<String>` | yes      | Division codes the clan leaves; may be empty              |
  | `deadline`  | `Instant`     | yes      | A command received after it is answered `COMMAND_EXPIRED` |
  | `initiator` | initiator     | yes      | As every command                                          |

  The constructor rejects both sets empty, a code present in both and a `null` code; a wire-path payload is
  re-validated by the host (`VALIDATION_FAILED`).

- R2. Idempotent by construction: joining a division the clan is in, or leaving one it is not in, changes nothing,
  so no `idempotencyKey`. Joining a division the clan holds only some parts of writes the missing ones, leaving it
  clears the held ones: this is how a partial clan (050 R4) is repaired. Re-delivery is also dropped by the host's correlation dedup.
- R3. All or nothing on checks: the host validates every code and its game rules against the clan's resulting set
  before it changes anything. A failure while applying (storage down) answers `INTERNAL_ERROR`; the snapshot then
  shows the real state.
- R4. Success payload `ChangeClanDivisionsResult { clanId long, divisionCodes Set<String> }`: the clan's divisions
  after the change. It is for the caller's reply only; the mirror changes from the snapshot (050 R6).
- R5. Refusals:

  | Status              | Reason (`ClanDivisionRefusal.REASON`) | When                                                                                                      |
  | ------------------- | ------------------------------------- | --------------------------------------------------------------------------------------------------------- |
  | `NOT_FOUND`         | -                                     | no such clan                                                                                              |
  | `VALIDATION_FAILED` | `UNKNOWN_DIVISION`                    | a code this server does not have                                                                          |
  | `INVALID_STATE`     | `DIVISION_CONFLICT`                   | an `add` leaves a set that breaks a game rule; `ClanDivisionRefusal.CONFLICTS` lists the codes that cannot coexist |
  | `COMMAND_EXPIRED`   | -                                     | received after `deadline`                                                                                 |
  | `UNAVAILABLE`       | -                                     | the host has not finished loading its world; transient, the platform may send again                        |

  `ClanDivisionRefusalReason` is a closed enum in the package's `model/`, apart from other refusal enums.

- R6. The command has no side effect in the world beyond membership: nobody is moved out of a zone or a siege.

## Decisions

- **`add` + `remove` in one command** — see [050 §4](../050-clan-divisions.md#4-decisions).
- **`deadline` without `idempotencyKey`.** A late move made on a stale picture must not apply, so the deadline stays;
  the command is idempotent itself, so a business key adds nothing.

## Open questions

None.
