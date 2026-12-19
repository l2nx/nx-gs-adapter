# Commands - offline fishing

> Owner: @n1rmata

## Problem

A player wants their character to fish while they are not in the game client. The platform sends a start command with the
player's choices (duration, rod, bait); the host decides whether the character may go fishing, places it on a fishing
spot without a client and runs the catch cycles; the player or a limit ends it later. The platform needs stable
machine-readable refusal codes to show the player why a start was refused and when to retry, and an idempotent start so
a retried request never creates a second session.

The session mechanics (table, lifecycle, events, restart) are in
[`038-app-offline-sessions`](../038-app-offline-sessions.md); this spec is the command contract.

## Requirements

> Siblings: [`spec.md`](spec.md) (rail: `OwnerVerified`, `COMMAND_EXPIRED`), [`catalog.md`](catalog.md) (wire entry),
> [`player-mail-commands`](../../../openspec/specs/player-mail-commands/spec.md) (reference for the reason conventions), [`../040-command-receipts.md`](../040-command-receipts.md) (receipts).

**Must:**

- [done] R1. `StartOfflineFishingCommand` and `StopOfflineFishingCommand` MUST ship as `NxCommand`s routed by their simple
  names, with result types `StartOfflineFishingResult` and `StopOfflineFishingResult`.
- [done] R2. `StartOfflineFishingCommand` payload. The canonical protection, dedup and idempotency fields are the ones the
  private-store and mail commands already use (`ownerVerified` per [`spec.md`](spec.md) R28, `deadline` per R23,
  `idempotencyKey` with durable receipts, [`../040-command-receipts.md`](../040-command-receipts.md)). The initiator is the command's `initiator`
  (`CommandInitiator`, [`spec.md`](spec.md) R30), not a payload field: the session row stores `initiator.userId` as
  `user_id` (the host reads it back through the session-history read for the user limit, which
  counts app sessions only) and `initiator.ip` as `initiator_ip` (a placeholder as `null`, returned in the session
  event). The `masterAccountId` and `initiatorIp` fields left the payload with R30 (api 0.120.0):

  | Field               | Type       | Required | Notes                                                                                                                                                                                                                                 |
  | ------------------- | ---------- | -------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
  | `characterId`       | `int`      | yes      | Character that goes fishing                                                                                                                                                                                                           |
  | `durationMs`        | `long`     | yes      | Chosen duration, positive. The player picks it from options the frontend builds from the character's `usage`; the host checks it against the minimum and maximum of its app settings and refuses with `INVALID_DURATION` outside them |
  | `rodItemId`         | `int`      | yes      | Inventory instance id (not a template id) of the rod the player chose                                                                                                                                                                 |
  | `baitItemId`        | `int`      | yes      | Inventory instance id of the bait stack the player chose                                                                                                                                                                              |
  | `fishingShotItemId` | `Integer?` | no       | Inventory instance id of the fishing-shot stack the player chose (R9); `null` fishes without shots                                                                                                                                    |
  | `ownerVerified`     | `boolean`  | no       | See R28 in [`spec.md`](spec.md); absent reads as `false`                                                                                                                                                                              |
  | `deadline`          | `Instant`  | yes      | Non-null; checked first, the host replies `COMMAND_EXPIRED` before touching anything once passed                                                                                                                                      |
  | `idempotencyKey`    | `UUID`     | yes      | Business identity of the start, stable across retries; non-null; becomes the session's `idempotency_key` (R5). `correlationId` identifies one delivery attempt only                                                                   |

  Any command that changes the game world carries these canonical fields.

- [done] R3. `StartOfflineFishingResult`: `sessionId` (`UUID`), `spotPool` (`String`), `spotId` (`int`) and
  `effectiveDurationMs` (`long`) - the duration the host will actually run, which may be shorter than requested (R7). The
  platform shows the plan; the duration options themselves are built by the frontend, so no option list or ladder is
  computed in the backend contract.
- [done] R4. `StopOfflineFishingCommand` ends the character's running session. Payload: `characterId`, `ownerVerified`,
  `deadline`, `idempotencyKey`, plus the command's `initiator` (the same fields and meaning as on start; the session is
  addressed by `characterId`). The result is `StopOfflineFishingResult {sessionId, stopped}`. Stopping a character that has no
  running session is an idempotent success `{sessionId: null, stopped: false}` (see the edge-flow table).
- [done] R5. Start MUST be idempotent: `idempotencyKey` is the session's `idempotency_key`; a repeated command finds the
  session it created and returns the same result, never a second session.
- [done] R6. Every refusal MUST carry a stable `reason` from the shared enum below in `CommandProblem.extensions`;
  the host never sends player-facing text. `RECENTLY_LOGGED_OUT` and `COOLDOWN` also carry `retryAt` (`Instant`);
  `DAILY_LIMIT` carries it as the moment the daily allowance resets, when the host knows that moment.
  `ALREADY_ACTIVE` carries a `scope` and may carry `blockedByCharacterId` (see the scope table). `INVENTORY_FULL`
  carries `requiredSlots` and `freeSlots`, `OVERWEIGHT` carries `requiredWeight` and `freeWeight` (R14).
- [host rule] R7. A duration longer than the host's daily stop allows is not a refusal (a host may count the time to its
  daily reset plus the next day's limit when the allowance lasts to the reset): the session
  runs shorter and the result shows the effective plan. Rod and bait are the player's choice: the host checks that the
  items belong to the character, the rod is a rod, the bait is allowed for fishing and its count is above zero. When the
  chosen bait runs out the session ends with `OUT_OF_BAIT`, when the game takes it off the hand because the
  character's level left its range with `BAIT_LEVEL_MISMATCH`, and when the rod leaves the hands with `NO_ROD`; it
  never switches to another bait or rod.
- [host rule] R8. The host enforces every rule: the platform delivers the command and shows the answer, the adapter
  carries the command, the session and the rule parameters but evaluates no rule. The tenant-agnostic parameters are keys
  of the adapter's app settings file `l2nx-app.properties` ([`038`](../038-app-offline-sessions.md) R20), read by the host
  through `NxAppRules`; host-only rules stay in the host's own configuration. The host reads the session facts a rule
  needs (previous start, open sessions of a user) through the adapter's session-history read (`038` R21),
  never from the table. The reason codes below are the contract. A session type the server has disabled is refused with
  `FEATURE_DISABLED`.
- [done] R9. **Fishing shot.** A start MAY name a fishing shot (`fishingShotItemId`). The host checks that the item
  belongs to the character and its count is above zero (`NO_FISHING_SHOT`), that it is a fishing shot
  (`INVALID_FISHING_SHOT`), and that its grade fits the chosen rod (`FISHING_SHOT_GRADE_MISMATCH`). During the session
  the host charges one shot before every cast, as its own fishing-shot use does, and stores the choice in the session's
  type state. When the stack runs out the session goes on without shots: running out of shots is not an end reason.
  What a shot does to a catch is the host's game mechanics, not part of this contract. Released in api 0.120.0 / core 0.51.0.
- [done] R10. **`CheckOfflineFishingCommand`** is the check command of this session type ([`spec.md`](spec.md)
  R31): the start's payload without `idempotencyKey` and with every player choice optional, result
  `AppSessionCheckResult`. It runs the start's checks in the start's order, `COOLDOWN`, `RECENTLY_LOGGED_OUT` and
  `DAILY_LIMIT` with `retryAt` as on start, and the daily stop as `effectiveDurationMs`, and changes nothing. It is how the platform shows a cooldown or
  a missing item before the player presses start. Released in api 0.120.0 / core 0.51.0.
- [done] R11. **Running session in the activity usage.** While the session runs, the host fills the `OFFLINE_FISHING`
  activity-usage row's metadata with `remaining`, `elapsed`, `rodItemId`, `baitItemId`, `fishingShotItemId`, `spotPool`
  and `spotId` ([`017`](../017-character-runtime-activity.md) R17), so every device of the player sees the plan and the
  gear, not only the one that started it. Released in api 0.120.0 / core 0.51.0.
- [done] R12. **IP limit.** The app session counts in the host's per-IP fishing limit (scope `IP`, a new
  `AlreadyActiveScope` value) under `initiator.ip` of the start. Game fishing counts app sessions under that IP too.
  The IP passes `ClientIdentifiers`; a placeholder limits nothing. The limit itself is a host rule, off
  when the host's per-IP limit is off. Released in api 0.120.0 / core 0.51.0.
- [host rule] R13. **Parity with game fishing.** A start MUST be refused where game fishing with the same gear is refused.
  A character without the fishing skill is refused with `NO_FISHING_EXPERTISE`; a bait whose character level range
  excludes the character with `BAIT_LEVEL_MISMATCH`; any other item condition of the bait with `INVALID_BAIT` and of the
  rod with `INVALID_ROD`, which also cover an item the character may not use and a hero or quest item. Registration for
  the olympiad and an event count as `UNSAFE_LOGOUT_LOCATION`. Check gets the same answer at once. These are start
  checks: a restore does not run them, as a player fishing in game who leaves the bait's level range goes on fishing with the bait
  on. The level range the frontend shows comes from the fishing catalog
  ([`fishing-gear-contract.md`](../030-gamedata-sync/fishing-gear-contract.md),
  `FishingBait.minCharacterLevel` / `maxCharacterLevel`), with no adapter change.
- [host rule] R14. **Capacity at the start.** A start MUST be refused when the first catch cannot fit, by the same
  predicate the host applies at every catch: `INVENTORY_FULL` when no slot is free for it, `OVERWEIGHT` when it would
  overload the character. The host checks every item one catch can give, at the count one catch gives. The numbers are `requiredSlots` / `freeSlots`, `requiredWeight` / `freeWeight`, the free side
  never below `0`. They travel in `CommandProblem.extensions` and in `AppSessionCheckResult`. `placeInWorld` does not repeat
  this check, so a `PLACEMENT_REFUSED` never carries these numbers.
- [host rule] R15. **Capacity at a catch.** A catch that has no free slot ends the session with `INVENTORY_FULL`; a
  catch that would overload the character ends it with `OVERWEIGHT`. The two reasons never stand in for each other.
- [done] R16. **Current usage in the check.** `AppSessionCheckResult.usage` (`ActivityUsage?`) carries the
  character's `FISHING` row as of the answer: `used`, `limit`, `remaining`, `steps` and `resetSchedule`, with everything
  that shifts the limit or the steps for this character. The host sets it on an allowed and on a refused check once it has found the character;
  `null` when refused before that, when the row cannot be read, or from a core that predates the field. No invariant ties it to `allowed`. It exists
  because a published usage row may be older than what the start would apply. It carries no running state
  (`activeSince`). Consumer: nx-gameservers
  (`nx-gameservers/docs/specs/086-offline-fishing.md` §4.8). Released in api 0.132.0.

**Non-goals:**

- A command that queries the available durations or spots. The frontend builds duration options from the character's
  activity usage ([`017`](../017-character-runtime-activity.md)); the backend specs carry no ladder algorithm. The check
  command (R10) answers "would this start now", it lists nothing.
- Trust-level gating of the start, shop for fishermen, potions, quest flows, a "fishing for one hour" bot task: backlog
  items on the platform side.
- Player-facing text of the refusals.

### Reason codes

Shared enum in `nx-gs-adapter-api` (names are `UPPER_SNAKE_CASE`):

| Reason code                   | Meaning                                                                                                                                                                                                                           | Extras                         |
| ----------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------ |
| `RECENTLY_LOGGED_OUT`         | The character left the game less than `app.session.recently-left-game-minutes` ago (default 2); the leave time is recorded on every client disconnect                                                                             | `retryAt`                      |
| `COOLDOWN`                    | The previous app fishing session of the same user (any character) started too recently: less than `app.session.fishing.start-cooldown-minutes` (default 15) since its real start; `retryAt` = that start + the cooldown | `retryAt`                      |
| `CHARACTER_ONLINE`            | The character is in the game with a client                                                                                                                                                                                        |                                |
| `DEAD`                        | The character is dead                                                                                                                                                                                                             |                                |
| `NEGATIVE_REPUTATION`         | The character has negative reputation (karma on HighFive)                                                                                                                                                                         |                                |
| `CHARACTER_JAILED`            | The character is in jail                                                                                                                                                                                                          |                                |
| `CHARACTER_BANNED`            | The character or account is banned                                                                                                                                                                                                |                                |
| `UNSAFE_LOGOUT_LOCATION`      | The character logged out in a place from which a session may not start (olympiad, event, instance, siege)                                                                                                                         |                                |
| `IN_TRADE`                    | The character has a private store open                                                                                                                                                                                            |                                |
| `NO_ROD`                      | The chosen rod is missing                                                                                                                                                                                                         |                                |
| `NO_BAIT`                     | The chosen bait is missing or its count is zero                                                                                                                                                                                   |                                |
| `INVALID_ROD`                 | The chosen item is not a rod of this character                                                                                                                                                                                    |                                |
| `INVALID_BAIT`                | The chosen item is not an allowed bait for this character                                                                                                                                                                         |                                |
| `NO_FISHING_EXPERTISE`        | The character does not have the fishing skill (R13)                                                                                                                                                                               |                                |
| `BAIT_LEVEL_MISMATCH`         | The character's level is outside the chosen bait's level range (R13)                                                                                                                                                              |                                |
| `INVENTORY_FULL`              | No free slot for the first catch (R14)                                                                                                                                                                                            | `requiredSlots`, `freeSlots`   |
| `OVERWEIGHT`                  | The first catch would overload the character (R14)                                                                                                                                                                                | `requiredWeight`, `freeWeight` |
| `NO_FISHING_SHOT`             | The chosen fishing shot is missing or its count is zero                                                                                                                                                                           |                                |
| `INVALID_FISHING_SHOT`        | The chosen item is not a fishing shot                                                                                                                                                                                             |                                |
| `FISHING_SHOT_GRADE_MISMATCH` | The chosen fishing shot's grade does not fit the chosen rod                                                                                                                                                                       |                                |
| `DAILY_LIMIT`                 | The daily fishing allowance is used up; `retryAt` = the moment it resets, when the host knows it                                                                                                                                  | `retryAt`                      |
| `RESTART_SOON`                | A scheduled restart is closer than `app.session.restart-window-minutes` (default 15 minutes)                                                                                                                                      |                                |
| `INVALID_DURATION`            | `durationMs` is outside `app.session.fishing.min-duration-minutes`..`app.session.fishing.max-duration-minutes`                                                                                                                    |                                |
| `FEATURE_DISABLED`            | The session type is turned off on this server (`app.session.fishing.enabled`)                                                                                                                                                     |                                |
| `NO_FREE_SPOT`                | Every spot of the pool is taken                                                                                                                                                                                                   |                                |
| `ALREADY_ACTIVE`              | The character already has an open app session, or a limit of one fishing is hit                                                                                                                                                   | `scope`, see below             |

**`ALREADY_ACTIVE` scopes** (`AlreadyActiveScope`, one per refusal, the first limit hit):

| Scope            | Limit                                                                                                                                                        |
| ---------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `CHARACTER`      | the character already has an open app session of any type (the engine's `CHARACTER_BUSY`, one active session per character)                                  |
| `USER` | another fishing app session of the same user is open; counts app sessions only, because the host does not know the user of a game player |
| `ACCOUNT`        | the game account already fishes, in game or through the app                                                                                                  |
| `HWID`           | the device (the session's hwid snapshot) already fishes, in game or through the app; a missing or placeholder hwid is `null` and limits nothing              |
| `IP`             | the IP already fishes, in game or through the app (R12); an app session counts under the start's `initiator.ip`                                              |

`blockedByCharacterId` (`AppSessionRefusal.BLOCKED_BY_CHARACTER_ID`, `int`, positive) names the character that holds the
slot, in the game client or from the app. Optional, only with `ALREADY_ACTIVE`: absent for `CHARACTER` (it is the
character itself) and when the host does not know it. It travels in `CommandProblem.extensions` and in
`AppSessionCheckResult`. Both `scope` and `blockedByCharacterId` are staff diagnostics: a platform never shows them to
players.

Until R12 ships there is no IP scope and app sessions are not counted in any per-IP limit.

`CHARACTER_BANNED` and `CHARACTER_JAILED` are the same codes the other character-acting commands use ([`spec.md`](spec.md)
R29). The set of codes is the design's. The `CommandStatus` carrying each follows the convention of
[`player-mail-commands`](../../../openspec/specs/player-mail-commands/spec.md) (the status classifies the refusal, the reason names it):

| Status              | Reason codes                                                                                                                                   |
| ------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------- |
| `INVALID_STATE`     | `NO_ROD`, `NO_BAIT`, `NO_FISHING_SHOT`, `NO_FISHING_EXPERTISE`, `INVENTORY_FULL`, `OVERWEIGHT`, and every other state refusal not listed below |
| `VALIDATION_FAILED` | `INVALID_ROD`, `INVALID_BAIT`, `BAIT_LEVEL_MISMATCH`, `INVALID_FISHING_SHOT`, `FISHING_SHOT_GRADE_MISMATCH`, `INVALID_DURATION`                |
| `FORBIDDEN`         | `CHARACTER_BANNED`, `CHARACTER_JAILED`                                                                                                         |

A character that is already fishing in the game client counts for the account and device limits as an offline session
does (those limits cover game and offline fishing together); the user limit sees app sessions only. A game login
of the fishing character closes its session (`CLIENT_LOGIN`, login is never blocked); a game login of another character of
the same account keeps the session, and that character's own game fishing is then refused by the account limit.

### Edge-flow table

| Situation                                                                       | Result                                                                                                                                                                                                                                                                                                                                                                                                 |
| ------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Duplicate start (same request id)                                               | The stored result of the first start; no second session                                                                                                                                                                                                                                                                                                                                                |
| Start with a different request id while a session runs                          | `ALREADY_ACTIVE` (scope by which limit hit, `CHARACTER` for the same character)                                                                                                                                                                                                                                                                                                                        |
| Start while the character is online                                             | `CHARACTER_ONLINE`                                                                                                                                                                                                                                                                                                                                                                                     |
| Start within N minutes of leaving the game                                      | `RECENTLY_LOGGED_OUT` + `retryAt`                                                                                                                                                                                                                                                                                                                                                                      |
| Start before the cooldown has passed                                            | `COOLDOWN` + `retryAt`                                                                                                                                                                                                                                                                                                                                                                                 |
| Start close to a scheduled restart                                              | `RESTART_SOON`                                                                                                                                                                                                                                                                                                                                                                                         |
| Login of the character mid-session                                              | Session closes with `CLIENT_LOGIN` before the character loads; the end presence event is emitted ([`038`](../038-app-offline-sessions.md) R9)                                                                                                                                                                                                                                                          |
| Login of another character of the same account                                  | Session continues                                                                                                                                                                                                                                                                                                                                                                                      |
| Restart mid-session                                                             | Session restored once the host's world is loaded (`hostReady`), on the same spot (or a free one of the pool); presence event with `resumed = true`. No free spot: `RESTORE_FAILED`. Until the restore reaches it the session keeps its account and device limit slots and its spot: the host reads every open fishing session with `NxAppSessions.findOpen` right before `hostReady` and reserves them |
| Bait runs out                                                                   | Session ends `OUT_OF_BAIT`                                                                                                                                                                                                                                                                                                                                                                             |
| The chosen bait leaves the hand because the character's level left its range    | Session ends `BAIT_LEVEL_MISMATCH`; the stack still in the inventory tells it from `OUT_OF_BAIT`                                                                                                                                                                                                                                                                                                       |
| The rod leaves the hands (its conditions failed or it is gone)                  | Session ends `NO_ROD`                                                                                                                                                                                                                                                                                                                                                                                  |
| Fishing shots run out                                                           | Session goes on without shots (R9)                                                                                                                                                                                                                                                                                                                                                                     |
| Check (any outcome)                                                             | `OK` with `allowed` and the first `reason`; no lock, no reservation, nothing stored (R10)                                                                                                                                                                                                                                                                                                              |
| Start when the first catch cannot fit                                           | `INVENTORY_FULL` + `requiredSlots`, `freeSlots`, or `OVERWEIGHT` + `requiredWeight`, `freeWeight` (R14)                                                                                                                                                                                                                                                                                                |
| No free slot at a catch                                                         | Session ends `INVENTORY_FULL`; checked at every catch                                                                                                                                                                                                                                                                                                                                                  |
| Catch would overload the character                                              | Session ends `OVERWEIGHT`; checked at every catch                                                                                                                                                                                                                                                                                                                                                      |
| Restored session whose character left the bait's level range                    | Goes on: the level check is a start check (R13)                                                                                                                                                                                                                                                                                                                                                        |
| Daily allowance reached while running                                           | Session ends `DAILY_LIMIT`                                                                                                                                                                                                                                                                                                                                                                             |
| Duration longer than today's remaining allowance                                | Not a refusal: shorter effective plan in the result                                                                                                                                                                                                                                                                                                                                                    |
| Duration outside the host's minimum..maximum                                    | `INVALID_DURATION`                                                                                                                                                                                                                                                                                                                                                                                     |
| Session type disabled in the app settings file                                  | `FEATURE_DISABLED`; running sessions finish                                                                                                                                                                                                                                                                                                                                                            |
| Stop of a session that is not running                                           | Idempotent success `{sessionId: null, stopped: false}`; nothing changes                                                                                                                                                                                                                                                                                                                                |
| Stop while running                                                              | Session closes `STOPPED`; an `active_ms` below `app.session.return-threshold-minutes` (one threshold for all session types, 30 minutes by default) returns the character to its origin, the threshold or more leaves it on the fishing spot                                                                                                                                                            |
| Stop before the post-restart restore reached the character                      | Restore is cancelled, session closes `STOPPED_BEFORE_RESTORE`; the character never re-entered the world, the return rule applies                                                                                                                                                                                                                                                                       |
| Stop while the server is down                                                   | Never reaches the host: the platform answers `409 SERVER_OFFLINE` before dispatch; the session stays open and is restored after the start                                                                                                                                                                                                                                                              |
| All spots taken                                                                 | `NO_FREE_SPOT`                                                                                                                                                                                                                                                                                                                                                                                         |
| Ban or kick of the character                                                    | Session ends `BANNED` / `KICKED`                                                                                                                                                                                                                                                                                                                                                                       |
| The game stops the fishing loop (moved off the spot, the loop fails to restart) | Session ends `INTERRUPTED`: not a staff kick and not the player's stop                                                                                                                                                                                                                                                                                                                                 |

### Session end

There is no dedicated end event. On every end the adapter emits the existing `CharacterPresenceEvent` with
`online = false`, `source = APP`, `activity = OFFLINE_FISHING` and the end reason in the required `logoutReason`
(`TIME_UP`, `STOPPED`, `STOPPED_BEFORE_RESTORE`, `CLIENT_LOGIN`, `OUT_OF_BAIT`, `BAIT_LEVEL_MISMATCH`,
`NO_ROD`, `DAILY_LIMIT`, `INVENTORY_FULL`, `OVERWEIGHT`, `INTERRUPTED`, `BANNED`, `KICKED`, `RESTORE_FAILED`). A new reason goes out in order:
adapter enum, then the platform enum and its CHECK, then the host. The event carries the session's catch,
consumption and experience in `result` ([`043-session-results`](../043-session-results.md)). Fishing notifications are a deferred, separate task: the platform can later derive "fishing ended" from the
activity usage (the `FISHING` row's `activeSince` clears, for game and offline fishing alike).

## Technical design

### Wire shape

Same rail as the other commands: `Message-Type = StartOfflineFishingCommand` / `StopOfflineFishingCommand` /
`CheckOfflineFishingCommand`, `Correlation-Id` (stable per logical start), `Server-Id`.
Permission on the platform side: `GS_COMMANDS_OFFLINE_FISHING_OWN`, one permission for start, stop and check,
own-character scope. Caching and rate-limiting checks is the platform's job.

Example refusal:

```json
{
  "status": "INVALID_STATE",
  "problem": {
    "title": "Cannot start fishing",
    "extensions": {
      "reason": "RECENTLY_LOGGED_OUT",
      "retryAt": "2026-10-15T12:02:00Z"
    }
  }
}
```

### Host semantics (summary)

The handler validates against the host rules, then asks the app-session engine for an `OFFLINE_FISHING` session through
`ctx.appSessions().start(...)` ([`038`](../038-app-offline-sessions.md)) and maps the outcome: `STARTED` / `EXISTING`
to the result, `CHARACTER_BUSY` to `ALREADY_ACTIVE` with `scope = CHARACTER` (see the scope table), `SPOT_TAKEN` to
another spot or
`NO_FREE_SPOT`, `PLACEMENT_REFUSED` to its reason; stop is `ctx.appSessions().stop(characterId, OFFLINE_FISHING)`. The unknown-outcome behavior (reply lost after the session was created) is
covered by R5: the retry returns the created session. The platform's shape for an unknown outcome is the same as for the
private store start. The start stores the initiator's IP in the session; the session event returns it as `ip`, and the
character's hwid snapshot as `hwid`, both marked as coming from the app. A check runs the same handler steps
in check mode and maps the first refusal into `AppSessionCheckResult` instead of a `CommandProblem`.

`AppSessionRefusal` has `REQUIRED_SLOTS`, `FREE_SLOTS`, `REQUIRED_WEIGHT` and `FREE_WEIGHT` with the wire names
`requiredSlots`, `freeSlots`, `requiredWeight` and `freeWeight`, and `AppSessionCheckResult` has `requiredSlots`, `freeSlots` (`Integer?`), `requiredWeight`,
`freeWeight` (`Long?`). Its constructor requires each pair exactly with its reason, as it does `scope` with
`ALREADY_ACTIVE`, so these two refusals need the builder, not `refused(reason)`. A `blockedByCharacterId` (`Integer?`)
that breaks its rule (see the scope table) is read as `null`: a diagnostic value never fails the check.

## Rollout

Additive wire (new commands, new reason enum), api minor version. Until the host registers the handlers the adapter
replies `UNSUPPORTED_COMMAND` to an unknown `Message-Type` (`CommandsConsumer`) and the platform answers `501` to its
clients; the platform ships first, the permission is
granted only after the host phase ([`038`](../038-app-offline-sessions.md) Rollout).

Status: the commands, results and reason codes are released, and the reference host runs offline fishing: its start
is gated only by the server's `app.session.fishing.enabled` (`FEATURE_DISABLED` when off). The adapter side it needs (`038`
R20-R22: app settings file, session-history read, `ClientIdentifiers`) shipped in api 0.111.0 / core 0.45.0.

R9 (fishing shot), R10 (check), R11 (session state in the activity usage) and R12 (`IP` scope), together with the
initiator that replaced `masterAccountId` / `initiatorIp`, shipped in api 0.120.0 / core 0.51.0; the reference host runs
them since bohpts-core #3153, the platform since nx-gameservers 0.212.0.

R13-R15 ship in the adapter release of [`043`](../043-session-results.md): the four refusals, the numbers and
`OVERWEIGHT`. Order (new vocabulary values): this api release, then the platform's enums, `close_reason` CHECKs and
frontend changelog, then the host.

The chronicle-agnostic api release ([`044`](../044-chronicle-agnostic-contract-delivery.md)) renames two shared reason
codes (owner, 2026-12-02, Q22): `KARMA` → `NEGATIVE_REPUTATION` (the canonical term is the signed `reputation`, karma
is the HighFive name of its negative part) and `IN_PRIVATE_STORE` → `IN_TRADE` (trade canon,
[l2nx/nx-gs-adapter#77](https://github.com/l2nx/nx-gs-adapter/issues/77)). Rejected: keeping the old codes (a second
token for one concept next to `reputation` and `TRADE`). The platform reads both forms until the gate of
[`044`](../044-chronicle-agnostic-contract-delivery.md) §2.

## Links

- Session mechanics: [`038-app-offline-sessions`](../038-app-offline-sessions.md)
- Session result: [`043-session-results`](../043-session-results.md)
- Rail: [`spec.md`](spec.md); wire entry: [`catalog.md`](catalog.md)
- Platform contract: `nx-gameservers/docs/specs/086-offline-fishing.md`
- Host documentation: not linked here, this repository does not name tenant hosts.
