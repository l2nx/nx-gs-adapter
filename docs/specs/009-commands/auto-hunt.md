# Commands - auto hunt

> Owner: @n1rmata. Issue: [l2nx/nx-pulse#6](https://github.com/l2nx/nx-pulse/issues/6) (epic
> [l2nx/nx-pulse#1](https://github.com/l2nx/nx-pulse/issues/1)). Design approved 2026-12-09.
>
> Counterparts: `nx-gameservers/docs/specs/101-character-auto-hunt/spec.md` (platform endpoints, permissions, audit,
> rate limit, `autoHunt` on the character, the start after a session restore), `nx-pulse/docs/specs/001-headless-sessions/auto-hunt.md`
> (the first executor: the build codecs, packets, refusal mapping).
>
> Related: [`053-auto-hunt-sync.md`](../053-auto-hunt-sync.md) (the state and the settings these commands change),
> [`017`](../017-character-runtime-activity.md) (`AUTO_HUNT` / `OFFLINE_AUTO_HUNT`, usage), [`spec.md`](spec.md) (rail:
> `OwnerVerified`, `initiator`, `COMMAND_EXPIRED`, `UNSUPPORTED_COMMAND`).

## Summary

Three commands drive a character's auto hunt the way the player drives it in the game client:
`StartAutoHuntCommand` turns it on with the settings the character already has, `StopAutoHuntCommand` turns it off,
`UpdateAutoHuntSettingsCommand` writes a complete `AutoHuntSettings` ([`053`](../053-auto-hunt-sync.md) R3) whether
the auto hunt runs or not. Every reply carries the state the game confirmed, as an `AutoHuntDbDto`; the host also
publishes that state on the character topic. The settings are concepts, never one build's bytes: a concept the server
does not have is `null`, and a command that sets one is refused with `SETTING_UNSUPPORTED`.

Main path: the app shows the character's state, the player changes settings (one update per change, the full set each
time, as the client does) and starts; the host sends the game what its client would send, the game confirms, the
reply and the sync row carry the new state, and the runtime activity becomes `AUTO_HUNT`. Failure path: a character
that is dead or not in the world, a setting the server lacks or out of its bounds, or a refusal by the game answers a
refusal with its reason.

```mermaid
sequenceDiagram
    participant P as platform
    participant H as host
    P->>H: UpdateAutoHuntSettingsCommand (characterId, settings)
    H-->>P: reply AutoHuntDbDto (the game's confirmed state)
    P->>H: StartAutoHuntCommand (characterId)
    H-->>P: reply AutoHuntDbDto active true
    H-->>P: runtime activity AUTO_HUNT
```

## Problem

A player holds a character in the world from the app and wants it to hunt by itself, set up as in the game client,
with the app closed. The game keeps the auto hunt settings per character and changes them on every click in the
client; the app needs the same three actions: turn on, turn off, change the settings.

Terms follow the L2NX glossary: `auto-hunt` (concept, existing: the game's own auto play), `auto hunt settings`
(owned state, new: how the auto hunt picks targets, where it hunts and how it uses skills), `target mode`, `range
preset`, `hunting zone` (concepts, new). The new terms land in the nx-l2 public glossary (en + ru) in the delivery.

## Requirements

**Must:**

- [done] R1. `StartAutoHuntCommand`, `StopAutoHuntCommand` and `UpdateAutoHuntSettingsCommand` MUST ship as
  `NxCommand`s in package `api.kafka.commands.character.autohunt`, routed by their simple names, with the result types `AutoHuntResult` (Start, Update) and `StopAutoHuntResult` (Stop). `AutoHuntRefusal` (the extension key) sits in the same package, `AutoHuntRefusalReason` in its
  `model/`.
- [done] R2. Payload of every command: the canonical protection, dedup and idempotency fields of a command that acts
  on the world ([`offline-fishing.md`](offline-fishing.md) R2):

  | Field            | Type               | Required         | Notes                                                                       |
  | ---------------- | ------------------ | ---------------- | --------------------------------------------------------------------------- |
  | `characterId`    | `long`             | yes              | The character                                                               |
  | `settings`       | `AutoHuntSettings` | Update only, yes | The complete settings ([`053`](../053-auto-hunt-sync.md) R3)                |
  | `ownerVerified`  | `boolean`          | no               | See R28 in [`spec.md`](spec.md); the platform sends `false` (R9)            |
  | `deadline`       | `Instant`          | yes              | Checked first; past it the host replies `COMMAND_EXPIRED` before any effect |
  | `idempotencyKey` | `UUID`             | yes              | Business identity of the action, stable across retries                      |

  The commands are owner-scoped ([`spec.md`](spec.md) R30): the player is `initiator.userId`; a start the platform sends
  after a session restore carries the service initiator. The constructors reject `null` required fields; Gson bypasses
  them, so the host re-validates (`VALIDATION_FAILED` without a reason).

- [done] R3. `AutoHuntResult { state }`: the `AutoHuntDbDto` the game confirmed after the command; Start and Update reply once the game
  reported the new state, never on sending. `StopAutoHuntResult { state, stopped }`: `stopped = false` when the auto hunt
  was not running, a success (idempotent) with the unchanged state, and nothing is sent to the game.
- [todo] R4. Start uses the settings stored with the character; it takes none. To start with other settings the
  platform sends an Update first, then a Start: one path per change, one set of refusals each.
- [todo] R5. Update carries the full settings and replaces the character's settings as a whole: a concept the
  command leaves `null` must be `null` in the state too (the server lacks it). Two clients updating at once: the last
  one wins, as in the game client.
- [todo] R6. Execution follows the game. The host does what the game's own client does for the same click, with the
  game's conditions; it adds no rules of its own beyond the refusals of R7. Settings that only change the client's
  picture (zone circle, its style, skill panels) are kept as the game holds them.
- [done] R7. Refusals carry a reason under `AutoHuntRefusal.REASON` in `CommandProblem.extensions`, from the closed enum
  `AutoHuntRefusalReason`:

  | Reason                 | When                                                                                          | Rail status         |
  | ---------------------- | --------------------------------------------------------------------------------------------- | ------------------- |
  | `NO_HEADLESS_SESSION`  | The character has no headless session (not in the world)                                      | `INVALID_STATE`     |
  | `CHARACTER_DEAD`       | Start while the character is dead                                                             | `INVALID_STATE`     |
  | `SETTING_UNSUPPORTED`  | Update sets a concept the server does not have; `AutoHuntRefusal.FIELD` names it              | `VALIDATION_FAILED` |
  | `SETTING_OUT_OF_RANGE` | Update sets a radius or a limit outside the server's bounds; `AutoHuntRefusal.FIELD` names it | `VALIDATION_FAILED` |
  | `REFUSED_BY_GAME`      | The game refused with a message the host does not map to a reason; its text goes to `detail`  | `INVALID_STATE`     |

  A game refusal a host recognises gets its own reason by the order of a new closed-enum value (api, platform, host);
  `REFUSED_BY_GAME` is the fallback, never a substitute for a known reason.

  [planned] `NO_HEADLESS_SESSION` was `NOT_IN_GAME` until the api release of [`enchant-item.md`](enchant-item.md)
  (owner, 2026-12-10): a breaking wire rename with no deprecated copy, done in `TeleportRefusalReason` too; the platform
  reads `NOT_IN_GAME` from a headless host not yet on that release with its own legacy mapping (gate and order in
  [`enchant-item.md`](enchant-item.md) › Rollout).

- [todo] R8. A server without auto hunt answers every command `UNSUPPORTED_COMMAND`.
- [todo] R9. The platform sends `ownerVerified = false` without a fresh ownership check on all three: they spend nothing
  and unlock nothing; the field stays on the wire per [`spec.md`](spec.md) R28.

**Non-goals:**

- Moving the character into the game's own offline auto hunt from the app, auto revive and auto return to a hunting
  spot after death, farm measurement: not in this family (the producer's spec lists what the first server offers).

## Decisions

- **Three commands, not one `SetAutoHunt {active, settings}`** (owner, 2026-12-09). A start begins an activity with
  refusals of its own; a settings change is an edit without side effects, also while the auto hunt is off. One command
  would show every toggle as "start" in the audit, refusals and rate limit.
- **Start takes no settings** (R4): otherwise two paths change the settings, each with its own refusals.
- **Reply with the confirmed state** (R3), not an acknowledgement: the game may rewrite a value (a range preset change
  rewrites the current zone radius), and the app must show what the game holds.
- **Concepts, `null` = not on the server, refusal for an unsupported concept** ([`053`](../053-auto-hunt-sync.md)
  Decisions). Rejected: silently ignoring an unsupported concept (the app would show a setting that does nothing).

## Out of scope

- The state's sync and its settings model: [`053`](../053-auto-hunt-sync.md).
- Revive: [`revive-character.md`](revive-character.md).

## Open questions

None.
