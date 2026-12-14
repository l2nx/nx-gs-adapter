# Commands - enchant item

> Owner: @n1rmataqq. Issue: [l2nx/nx-gameservers#88](https://github.com/l2nx/nx-gameservers/issues/88). Design
> approved 2026-12-10.
>
> Counterparts: `nx-gameservers/docs/specs/088-item-enchant.md` (platform endpoints `POST /commands/items/enchant` and
> `/commands/items/enchant-check`, permission, rate limits, the `gs_items` write of the reply),
> `nx-gameservers/docs/specs/089-owner-verification.md` (when the platform sends `ownerVerified = true`), the reference
> host's own enchant doc (engine service, receipt resolver), and `nx-pulse/docs/specs/001-headless-sessions/` (the
> headless executor: the enchant stage per client profile, packets, inventory mirror).
>
> Related: [`spec.md`](spec.md) (rail: `OwnerVerified`, `initiator`, `COMMAND_EXPIRED`, `UNSUPPORTED_COMMAND`, R29
> bans), [`../040-command-receipts.md`](../040-command-receipts.md), [`../038-app-offline-sessions.md`](../038-app-offline-sessions.md)
> (app settings file and snapshot), [`../041-settings-sync.md`](../041-settings-sync.md),
> [`change-character-class.md`](change-character-class.md) (the model of an out-of-game command with receipts).

## Summary

Two commands let a player enchant an item of their character from the app with an enchant scroll and, optionally, an
enchant support item. `CheckEnchantItemCommand` asks the host which items of the character the chosen scroll can
enchant now, with the chance without a support item and with each support item stack of the character that fits; the
host answers with the engine's own applicability check, so the platform never repeats an engine rule (R5, R6). `EnchantItemCommand` performs one enchant attempt and answers its
outcome: success with the new enchant level, or a failure with what the failure did to the item (`DESTROY`, `RESET`,
`DECREASE`, `RETAIN`), the items received (crystals) and the item rows after the attempt (R1-R4). The outcome is
exactly what the game client would get: the host runs the same engine code the client's enchant request runs (R9).

An embedded host enchants a character that is out of the game: it takes the character's offline lock, loads the
character without placing it in the world, runs the engine's enchant and stores the result (R8); a character in the
game or in an app session is refused (`CHARACTER_ONLINE`). A headless host (nx-pulse) enchants through the game
protocol in the character's headless session, the way the client does (R12). Every refusal comes before anything is
spent (R10). A retry with the same `idempotencyKey` never enchants twice: the embedded host answers from its receipt,
the headless host deduplicates by `Correlation-Id` (R11). An embedded server offers the feature through
`app.character.item-enchant.enabled`, off by default (R13), and may charge a fee per attempt
(`app.character.item-enchant.attempt-fee.*`): taken with the attempt whatever its outcome, refused with
`INSUFFICIENT_FEE` before anything is spent when the character cannot pay it (R16).

```mermaid
sequenceDiagram
    participant P as platform
    participant H as host
    P->>H: CheckEnchantItemCommand (characterId, scroll, item?)
    H-->>P: scrollType, failureOutcome, targets with chance and supportOptions
    P->>H: EnchantItemCommand (item, expected level, scroll, support?, idempotencyKey)
    H-->>P: success or failureOutcome, enchantLevel, received, item rows
```

```mermaid
flowchart TB
    cmd["EnchantItemCommand"] --> gates{"deadline, enabled, receipt, offline lock, bans"}
    gates -->|refused| problem["CommandProblem + reason, nothing spent"]
    gates -->|passed| checks{"item, materials, expected state, item lock, engine check, fee, under one lock"}
    checks -->|refused| problem
    checks -->|passed| claim["receipt claim with the pre-state"]
    claim --> engine["engine enchant: the client path's code, the fee charged right before the scroll is spent (R16)"]
    engine --> result["EnchantItemResult, recorded in the receipt"]
```

## Problem

A player without access to the game client wants to enchant an item of their character from the app. In the game the
player opens the enchant window with a scroll, puts the item (and, if wanted, a support item), sees the chance and
confirms. The app needs the same action: a list of what the scroll can enchant, then the attempt.

Which items are enchant scrolls and enchant support items on a server, and what each enchants in general, is reference
data the host publishes through gd-sync, not through these commands: the enchant registry
([`../030-gamedata-sync/enchant-contract.md`](../030-gamedata-sync/enchant-contract.md)). The app picks the scroll and
the support item from it; which of the character's items they can enchant now stays `CheckEnchantItemCommand`.

Enchant is destructive: a failure can destroy the item. The app must not invent a different enchant: every rule
(applicability, level limits, chance, step, what a failure does, the rewards) is the engine's, and the outcome must be
byte for byte the one the client path gives.

Terms follow the L2NX glossary: `enchant` (the action), `enchant-level`, `enchant-scroll` (reference data: what and
which grade a scroll enchants, its `type` `REGULAR` / `BLESSED` / `SAFE` / `CURSED`, its failure outcome, step and chances; the
scroll itself is an `item`), `enchant-support-item` (new, reference data: an item that raises the chance and is spent
with the scroll; itself an `item`), `enchant-failure-outcome` (new, concept: the closed list of what a failure does to
the item), `crystallize` (new, concept: turning an item into crystals of its grade, by the crystallize skill or by an
enchant failure with `DESTROY`). The new and corrected terms land in the nx-l2 public glossary in the delivery.

## Requirements

**Must:**

- R1. `EnchantItemCommand` and `CheckEnchantItemCommand` MUST ship as `NxCommand`s in package
  `api.kafka.commands.item.enchant`, routed by their simple names, with result types `EnchantItemResult` and
  `CheckEnchantItemResult`. `EnchantItemRefusal` (the extension key `REASON`) sits in the same package;
  `EnchantTarget`, `EnchantSupportOption` and `EnchantItemRefusalReason` in its `model/` (`ReceivedItem` moved to
  `api.domain.item` in api 0.161.1). `EnchantFailureOutcome` and
  `EnchantScrollType` are shared with the gd-sync enchant registry and live in `api.domain.item` (moved from `model/`
  in api 0.160.0, [`../030-gamedata-sync/enchant-contract.md`](../030-gamedata-sync/enchant-contract.md) §2). Both commands implement `OwnerVerified` and are owner-scoped ([`spec.md`](spec.md) R28, R30): the player is
  `initiator.userId`.
- R2. `EnchantItemCommand` payload. The protection, dedup and idempotency fields are the canonical ones of
  every command that changes the game world ([`offline-fishing.md`](offline-fishing.md) R2):

  | Field                   | Type      | Required | Notes                                                                                 |
  | ----------------------- | --------- | -------- | ------------------------------------------------------------------------------------- |
  | `characterId`           | `long`    | yes      | Character whose item is enchanted                                                     |
  | `itemId`                | `long`    | yes      | The item instance to enchant                                                          |
  | `itemTemplateId`        | `long`    | yes      | Its item template as the app saw it (`ITEM_CHANGED` otherwise)                        |
  | `expectedEnchantLevel`  | `int`     | yes      | Its enchant level as the app saw it, `>= 0` (`ITEM_CHANGED` otherwise)                |
  | `scrollItemId`          | `long`    | yes      | The item instance used as the enchant scroll                                          |
  | `scrollItemTemplateId`  | `long`    | yes      | Its item template (`MATERIAL_NOT_FOUND` otherwise)                                    |
  | `supportItemId`         | `Long`    | no       | The item instance used as the enchant support item; with `supportItemTemplateId` only |
  | `supportItemTemplateId` | `Long`    | no       | Its item template; with `supportItemId` only                                          |
  | `ownerVerified`         | `boolean` | no       | R15; absent reads as `false`                                                          |
  | `deadline`              | `Instant` | yes      | Checked only before the host acts (R11)                                               |
  | `idempotencyKey`        | `UUID`    | yes      | Business identity of the attempt, stable across retries (R11)                         |

  The constructor rejects a non-positive id, a negative `expectedEnchantLevel`, a support pair with one half set, the
  same instance named twice (`itemId`, `scrollItemId`, `supportItemId` pairwise distinct) and a `null` `deadline`,
  `idempotencyKey` or `initiator`. Gson bypasses the constructor, so the host re-validates: `VALIDATION_FAILED` without
  a reason. The platform answers `400` for these before it sends.

- R3. `EnchantItemResult`:

  | Field                  | Type                     | Notes                                                                                                                          |
  | ---------------------- | ------------------------ | ------------------------------------------------------------------------------------------------------------------------------ |
  | `success`              | `boolean`                | The attempt succeeded                                                                                                          |
  | `failureOutcome`       | `EnchantFailureOutcome?` | What the failure did to the item; `null` iff `success`                                                                         |
  | `previousEnchantLevel` | `int`                    | The item's level before the attempt                                                                                            |
  | `enchantLevel`         | `Integer?`               | The item's level after the attempt; `null` iff `failureOutcome = DESTROY`                                                      |
  | `received`             | `List<ReceivedItem>`     | Items the attempt gave the character (crystals of a destroyed item, failure rewards); empty when none, never `null`            |
  | `items`                | `List<ItemDbDto>`        | The rows after the attempt of every item it changed or created: the item, the scroll and support remainders, the crystal stack |
  | `deletedItemIds`       | `List<Long>`             | Instances the attempt deleted: the destroyed item, exhausted scroll or support stacks; empty when none                         |
  | `observedAt`           | `Instant`                | Host time of the rows, so the platform orders them against the CDC rows of the same items (newest wins)                        |
  | `appFee`               | `Fee?`                   | The app's attempt fee taken with the attempt (R16); `null` when none was taken. Shape: [`guide.md`](guide.md) § Fees          |

  `ReceivedItem { itemTemplateId: long, count: long }`, both positive. `EnchantFailureOutcome` is the closed list
  `DESTROY` (the item is destroyed; crystals, if the item gives any, are in `received`), `RESET` (the level drops to the
  reset level: `0`, or a level the server's configuration saves), `DECREASE` (the level drops by the engine's step),
  `RETAIN` (the level stays). A success may still leave the level unchanged when the engine clamps it at a cap; that is
  `success = true` with `enchantLevel = previousEnchantLevel`, as the engine decides. One attempt spends one scroll and,
  when named, one support item, whatever its outcome: the client path of both lines. The platform tells the player what
  is left from the rows in `items` (a stack in `deletedItemIds` is used up) and what was spent from this rule
  (owner, 2026-12-12).

- R4. The rows travel in the reply so the platform shows the item after the attempt at once, without waiting
  for the next CDC cycle; they are the same `ItemDbDto` rows db-sync publishes for those items, and the CDC rows that
  follow carry the same state. `observedAt` orders the two sources: the platform keeps the newer one.
- R5. `CheckEnchantItemCommand` payload: `characterId` (`long`), `scrollItemId`, `scrollItemTemplateId`
  (`long`), `itemId`, `itemTemplateId` (`Long`, both or none: the item the player picked), `ownerVerified` (`boolean`,
  R15), `deadline` (`Instant`). The same constructor rules as R2. With `itemId` the result holds at most that one item
  (a headless host takes its chance with one put-target on it, as the real client does); without it, every target. It
  names no support item: every fitting support item comes back with its chance in the target (R6), so the app shows the
  choice in one call, and an embedded host computes it all on one load of the character (owner, 2026-12-12; the pair
  `supportItemId` / `supportItemTemplateId` was removed in api 0.162.0). It is read-only: no `idempotencyKey`, nothing
  stored, no receipt; a retry simply asks again.
- R6. `CheckEnchantItemResult`:

  | Field            | Type                     | Notes                                                                                                 |
  | ---------------- | ------------------------ | ----------------------------------------------------------------------------------------------------- |
  | `scrollType`     | `EnchantScrollType?`     | `REGULAR`, `BLESSED`, `SAFE` or `CURSED`; `null` when the host does not disclose it before an attempt |
  | `failureOutcome` | `EnchantFailureOutcome?` | What a failure with this scroll does to the item; `null` as `scrollType`                              |
  | `targets`        | `List<EnchantTarget>`    | The character's items this scroll can enchant now; empty when none, never `null`                      |

  `EnchantTarget { itemId: long, itemTemplateId: long, enchantLevel: int, successChancePercent: Double?, safe: Boolean?,
  supportOptions: List<EnchantSupportOption>? }`. `successChancePercent` is `0..100`, the chance the engine would use
  for this item with this scroll and no support item, for this character; `null` when the host cannot tell it (a
  headless host whose protocol does not disclose it). An item is a target exactly when the engine's own pre-attempt
  check passes for it with the scroll alone (R9): the platform filters nothing itself. `safe` is `true` when this attempt
  cannot fail (the engine's chance is `100`), told even when the chance itself is hidden: the safe levels are common
  player knowledge, the chance is not; `null` when the host does not tell it (a headless host, or a host on an api
  before 0.163.0).
  `EnchantSupportOption { supportItemId: long, supportItemTemplateId: long, successChancePercent: Double?, safe: Boolean? }`:
  `supportOptions` lists every support item stack of the character for which the engine's check passes with this
  scroll on this target, each with the chance with it; empty when none fits. `null` when the host does not disclose
  them: a headless profile that has not put each support item, or a host on an api before 0.162.0, which never sends
  the field; the app then offers the attempt without the chances of support items.
  `failureOutcome` belongs to the scroll, not to the item's level: on the levels where the chance is `100` a regular
  scroll still answers `DESTROY`. The app shows what a failure does only when the attempt is not `safe`.
  `EnchantScrollType` is a closed list: `BLESSED` covers the scrolls the game names blessed (including a scroll that
  decreases instead of resetting, which shows as `failureOutcome = DECREASE`), `SAFE` the scrolls that keep the level on
  failure; a chance bonus ("crystal" scrolls) or a random step is not a type. A scroll family outside the three is a new
  closed value, by the api, platform, host order.

- R7. Refusals of both commands carry a reason code under `EnchantItemRefusal.REASON` in
  `CommandProblem.extensions`, from the closed enum `EnchantItemRefusalReason` (table below), one enum for the family.
  It is a separate enum from `ClassChangeRefusalReason` and `TeleportRefusalReason`: enchant shares only some codes with
  them.
- [host rule] R8. Embedded host execution: no character in the world. The host takes the character's mutation lock for
  offline characters (the one the app-session start, the revive and the class change take), loads the out-of-game
  character without placing it in the world, runs the enchant, stores the character and discards the loaded object. A
  character in the game with a client, in an offline store or in an app session (running or waiting for its restore)
  is `CHARACTER_ONLINE`; the lock held by another command is `CHARACTER_BUSY`. Nothing stays in the world between two
  commands: enchant has no state between attempts.
- [host rule] R9. One engine path. The enchant MUST be the engine's own enchant code, the same code the client's enchant
  request runs: the host extracts the body of its enchant packet handlers into one engine service, the client packets
  and the command handler both call it, and the order of checks, spends and the roll stays as it is on the client
  path. Its side effects (achievements and listeners, announcements, enchant skills of the item, the enchant log) run
  inside that service; what needs a client (a packet to send) is a no-op without one. The command handler adds only
  the lock, the receipt and the mapping of the engine's outcome; it never calls the scroll's spend or the item's
  destruction itself. `CheckEnchantItemCommand` calls the same service's pre-attempt check and chance calculation,
  without a roll, for every item of the character, and for each target with every support item stack it holds.
- [host rule] R10. Every refusal comes before anything is spent. Every data check of the command (the item and the
  materials present and owned, their templates, `expectedEnchantLevel`, the item lock, the engine's pre-attempt check)
  runs under the same inventory lock as the attempt, so a second command racing the first sees the first one's result
  (`ITEM_CHANGED`), never the state before it. The engine's pre-attempt check runs before the attempt, so an engine
  refusal after the scroll is spent is unreachable for honest input.
- R11. Idempotency and deadline.
  - An embedded host records the outcome under `idempotencyKey` in the command receipts store
    ([`040`](../040-command-receipts.md)): a claim with the pre-state (the item's level and template, the counts of the
    scroll, support item and crystal stacks) before the engine call, the result after it. A retry with the same key
    answers the recorded result (replay). After a crash the host's resolver compares the live state with the pre-state:
    a state that tells the outcome settles the receipt with it, an ambiguous one settles `OUTCOME_UNKNOWN`, final.
  - A headless host keeps no outcome store: it deduplicates a redelivered record by its `Correlation-Id`, and the
    platform never sends one `idempotencyKey` twice: it answers a player's retry from its own command audit
    ([`teleport-character.md`](teleport-character.md) R9). A session that ends after the enchant request reached the
    game answers `OUTCOME_UNKNOWN`.
  - The deadline is checked only before the host acts (an embedded host: on pickup and again right before the claim;
    a headless host: before the first packet). Once the attempt may have started, the host answers the real outcome
    even past the deadline, never `COMMAND_EXPIRED`: "expired" would invite a retry that spends a second scroll.
- R12. Headless host (nx-pulse). The headless host enchants in the character's headless session through the
  game protocol, as the client does: put the item (and support item), read the chance the server discloses, confirm,
  read the result. Before every packet it checks its inventory mirror of the character: a mirror not loaded or not
  matching the command answers a refusal before the first packet, because a packet with a foreign or missing instance
  is treated by game servers as an illegal action that can punish the player's account. The protocol work (packets,
  the chance, the mapping into `EnchantItemResult`) is per client profile; a profile whose enchant stage is not closed
  answers `UNSUPPORTED_COMMAND`, so a headless tenant gets the feature profile by profile. One operation is in flight
  per session (shared with teleport); a second one answers `CHARACTER_BUSY`. The headless host has no settings switch:
  `FEATURE_DISABLED` is the embedded host's only. Its document: `nx-pulse/docs/specs/001-headless-sessions/`.
- R13. App settings key (catalog in [`038`](../038-app-offline-sessions.md#app-settings-file), public table in
  `docs/public/{en,ru}/configuration.md`):

  | Key                                  | Type    | Default | Meaning                                                           |
  | ------------------------------------ | ------- | ------- | ----------------------------------------------------------------- |
  | `app.character.item-enchant.enabled` | boolean | `false` | Item enchant from the app on this server; off: `FEATURE_DISABLED` |

  | Key                                                          | Type    | Default | Meaning                                                    |
  | ------------------------------------------------------------ | ------- | ------- | ---------------------------------------------------------- |
  | `app.character.item-enchant.attempt-fee.enabled`             | boolean | `false` | Fee per attempt (R16); `true` requires the two keys below  |
  | `app.character.item-enchant.attempt-fee.item-template-id`    | long    | unset   | Item template of the fee, stackable and known to the host  |
  | `app.character.item-enchant.attempt-fee.item-template-count` | long    | unset   | How many of it one attempt costs                           |

  The snapshot carries it as `character.itemEnchant.enabled` (`ItemEnchantSettings`, nullable on `CharacterSettings`,
  [`041`](../041-settings-sync.md) R10); `null` comes from a host whose adapter predates the group and reads as "no
  enchant on this server". The platform shows the action only when the group is present and `enabled`; a host without
  a handler answers `UNSUPPORTED_COMMAND` anyway. Off by default like every feature that acts on the world. The fee
  travels as `character.itemEnchant.attemptFee` (`FeeSettings`, [`041`](../041-settings-sync.md) R11), `null` from a
  host whose adapter predates it (no fee), so the app shows the price before the attempt.

- [host rule] R14. Bans ([`spec.md`](spec.md) R29). An embedded host refuses a character with an active in-game BAN or
  JAIL with `FORBIDDEN` and `CHARACTER_BANNED` / `CHARACTER_JAILED`, BAN before JAIL, on both commands. A headless host
  acts as the player's client and the game server applies its own rules: a banned account never enters the world
  (`NO_HEADLESS_SESSION`).
- R15. `ownerVerified` ([`spec.md`](spec.md) R28). An embedded host relaxes only the device-bound item lock
  with it: an item under a device-bound lock is `ITEM_LOCKED` unless `ownerVerified = true`. The platform sends `true`
  only after its fresh owner verification, which it runs only when its replica shows a device-bound item lock on the
  character (`nx-gameservers/docs/specs/089-owner-verification.md`). A headless host ignores the field: the game server
  judges the lock against the session's own client, and the platform sends `false` to it without a verification.
  `CheckEnchantItemCommand` spends and unlocks nothing; the platform sends `false`, and the field is on the wire only
  because every owner-scoped command implements `OwnerVerified`.
- [host rule] R16. Attempt fee ([`038`](../038-app-offline-sessions.md) R31). With
  `app.character.item-enchant.attempt-fee.enabled = true` an embedded host takes `itemTemplateCount` of
  `itemTemplateId` from the character for every attempt, whatever its outcome (a destroyed item pays as a success
  does). The fee is checked under the inventory lock with the other data checks (R10), counting what the attempt itself
  spends of the same template (the scroll or the support item when the fee item is one of them): not enough is
  `INSUFFICIENT_FEE` before the claim, nothing spent, with the extension `appFee` (the
  fee the command asked for as a `Fee` object, from the rules it read; key of `EnchantItemRefusal`). It is charged after the claim, at
  the moment the attempt becomes irreversible: right before the engine spends the scroll, in the same unit of work, so
  an engine refusal before that point charges nothing. The receipt's pre-state holds the count of the fee stack and the
  result holds the charge (`appFee`), so the resolver proves it by the stack's delta like the scroll's. A fee item the host does
  not know or that is not stackable (038 R31) refuses the attempt with `FEATURE_DISABLED` and one ERROR per rules
  version; the attempt never runs without its fee. `CheckEnchantItemCommand` charges nothing and does not refuse for
  the fee: the app knows the fee from the snapshot. A headless host charges no fee: the game server's own client path
  has none.

### Reason codes

| Reason                  | Command | When                                                                                                                                                                             | Status                          |
| ----------------------- | ------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------- |
| `ITEM_NOT_FOUND`        | Enchant | The character has no item `itemId`                                                                                                                                               | `NOT_FOUND`                     |
| `MATERIAL_NOT_FOUND`    | both    | The character has no scroll or support item with that id, its template is not the one named, or it is not an enchant scroll / enchant support item                               | `NOT_FOUND`                     |
| `ITEM_CHANGED`          | Enchant | The item's template or enchant level is not `itemTemplateId` / `expectedEnchantLevel`                                                                                            | `INVALID_STATE`                 |
| `SCROLL_NOT_APPLICABLE` | Enchant | The engine's pre-attempt check refuses: grade, item type, the scroll's level window, a chance of `0`, a support item that does not fit — whatever the engine's own check refuses | `INVALID_STATE`                 |
| `CHARACTER_ONLINE`      | both    | Embedded host: the character is in the game, in an offline store or in an app session (running or waiting for its restore)                                                       | `INVALID_STATE`                 |
| `NO_HEADLESS_SESSION`   | both    | Headless host: the character has no headless session, or it ended before the enchant request reached the game                                                                    | `INVALID_STATE`                 |
| `STORE_OR_TRADE_OPEN`   | Enchant | Headless host: the engine refuses because a trade or a store of the character is open                                                                                            | `INVALID_STATE`                 |
| `ACTIONS_DISABLED`      | Enchant | The engine refuses because the character cannot act: it logged out dead or with a stun, sleep or paralysis that is restored with it                                              | `INVALID_STATE`                 |
| `ITEM_LOCKED`           | Enchant | The item carries a device-bound lock and `ownerVerified` is `false` (R15)                                                                                                        | `FORBIDDEN`                     |
| `INSUFFICIENT_FEE`      | Enchant | Embedded host: the character does not hold the attempt fee on top of what the attempt itself spends of the same item (R16); extension `appFee`                                   | `INVALID_STATE`                 |
| `FEATURE_DISABLED`      | both    | Embedded host: `app.character.item-enchant.enabled = false`; on `EnchantItemCommand` also an attempt fee whose item the host does not know or that is not stackable (R16)        | `INVALID_STATE`                 |
| `CHARACTER_BANNED`      | both    | Active in-game ban (R14)                                                                                                                                                         | `FORBIDDEN`                     |
| `CHARACTER_JAILED`      | both    | Jailed (R14)                                                                                                                                                                     | `FORBIDDEN`                     |
| `CHARACTER_BUSY`        | both    | The character's lock is held by another command (embedded), or another operation is in flight in the session (headless)                                                          | `INVALID_STATE`                 |
| `OUTCOME_UNKNOWN`       | Enchant | The outcome cannot be determined: an ambiguous recovery of the receipt, or a headless session lost after the request (R11)                                                       | `INTERNAL_ERROR`                |
| `COMMAND_EXPIRED`       | both    | `deadline` passed before the host acted (R11)                                                                                                                                    | rail ([`spec.md`](spec.md) R23) |
| `VALIDATION_FAILED`     | both    | A malformed payload (R2, R5); no reason                                                                                                                                          | rail                            |
| `UNSUPPORTED_COMMAND`   | both    | A host without a handler, or a headless client profile whose enchant stage is not closed (R12)                                                                                   | rail                            |

The `rail` rows are `CommandStatus` values the command rail answers with ([`spec.md`](spec.md) R23), not constants of
the reason enum. A missing character is `NOT_FOUND` without a reason code, as for every command; `ITEM_NOT_FOUND` and
`MATERIAL_NOT_FOUND` are `NOT_FOUND` with a reason, so the reason tells a missing item from a missing character.
`OUTCOME_UNKNOWN` is a problem only, no payload, as in [`accept-mail.md`](accept-mail.md): the platform treats it as
final and never resends the command.

### Edge-flow table

| Situation                                                    | Outcome                                                                                                              |
| ------------------------------------------------------------ | -------------------------------------------------------------------------------------------------------------------- |
| Success                                                      | `success = true`, `enchantLevel` the new level (a random step may add more than one); the item row in `items`        |
| Failure with a regular scroll, the item gives crystals       | `DESTROY`, `enchantLevel = null`, crystals in `received`, the crystal stack in `items`, the item in `deletedItemIds` |
| Failure with a blessed scroll, the server saves a level      | `RESET`, `enchantLevel` the saved level, not necessarily `0`                                                         |
| Failure with a safe scroll                                   | `RETAIN`, `enchantLevel = previousEnchantLevel`                                                                      |
| Item outside the scroll's level window                       | Not a target of the list; the attempt is `SCROLL_NOT_APPLICABLE` before anything is spent                            |
| The last scroll of the stack                                 | Its id in `deletedItemIds`                                                                                           |
| An equipped item destroyed                                   | The engine unequips it as on the client path; the item's skills and the character's stats follow the same code       |
| Double click: two commands with two keys on one item         | The second sees the first's result under the lock: `ITEM_CHANGED`; one roll                                          |
| Retry with the same `idempotencyKey` after the outcome       | Embedded host: the recorded result; headless host: never reaches it, the platform answers from its audit             |
| Crash between the scroll spend and the result                | The resolver settles from the live state against the pre-state; ambiguous: `OUTCOME_UNKNOWN`                         |
| Headless: the player logs into the client during the attempt | The headless session is kicked: after the enchant request `OUTCOME_UNKNOWN`, before it `NO_HEADLESS_SESSION`         |
| A server build without the handler                           | `UNSUPPORTED_COMMAND`; the snapshot has no `character.itemEnchant` group, the app hides the action                   |
| `deadline` passes after the host acted                       | The real outcome, late; never `COMMAND_EXPIRED`                                                                      |
| Fee on, the attempt fails and destroys the item              | The fee is spent all the same: it is the price of the attempt (R16)                                                  |
| Fee on, the character holds the scroll but not the fee       | `INSUFFICIENT_FEE` before the claim; nothing spent                                                                   |
| Crash between the fee charge and the result                  | The resolver proves the fee and the scroll by their stacks' deltas against the pre-state, as for the scroll alone    |

## Technical design

### Wire shape

Plain Java 8 command, result and value classes with builders, `equals`, `hashCode`, `toString`, as
`ChangeCharacterClassCommand`. `EnchantItemRefusal` holds the extension keys `REASON` and
`APP_FEE` (the latter only with `INSUFFICIENT_FEE`, a `Fee` object). Both
commands join the owner-verification lists of [`spec.md`](spec.md) R28 and [`catalog.md`](catalog.md) › Owner
verification. `ItemDbDto` is the item row db-sync publishes on the item topic.

```json
{
  "characterId": 268481234,
  "itemId": 268512001,
  "itemTemplateId": 81,
  "expectedEnchantLevel": 5,
  "scrollItemId": 268512090,
  "scrollItemTemplateId": 959,
  "ownerVerified": false,
  "deadline": "2026-12-10T12:00:30Z",
  "idempotencyKey": "6c1f3a0e-5d0b-5b8e-9a51-0e2f1c4d7a10",
  "initiator": { "source": "user", "userId": "…" }
}
```

A refusal reply: `status = INVALID_STATE`, `problem.extensions.reason = "ITEM_CHANGED"`.

### Embedded host semantics (summary)

Order: wire validation → `COMMAND_EXPIRED` → receipt replay (R11) → `FEATURE_DISABLED` → the offline lock
(`CHARACTER_ONLINE`, `CHARACTER_BUSY`) → load without placing in the world → `CHARACTER_BANNED` / `CHARACTER_JAILED`
→ under the inventory lock: `ITEM_NOT_FOUND`, `MATERIAL_NOT_FOUND`, `ITEM_CHANGED`, the engine's own checks with
`ITEM_LOCKED` and `SCROLL_NOT_APPLICABLE` → the fee item check (`FEATURE_DISABLED`) and `INSUFFICIENT_FEE` (R16) →
deadline again → receipt claim with the pre-state → the engine's enchant, the fee charged right before the scroll is
spent →
receipt result → store, discard, `requestNow` of the touched items and the character. The order inside the engine's
checks is the engine's; the handler only maps them.

Every engine gate of the client path stays where it is: the character state checks (actions disabled, online, store or
trade open, the device-bound item lock) are false by construction for a character out of the world, except the item
lock; ownership and enchantability of the item, the scroll's applicability and a chance above `0`, the level caps, the
step and what a failure does are the engine's own code, never repeated by the handler or the platform.

### Fit for HighFive and Essence

- Both lines share the enchant shape: a scroll, an optional support item, a chance, and one of the four failure
  outcomes; Essence adds random steps and saved levels, which reach the wire as the resulting `enchantLevel`, and
  scroll families the game names differently ("Protecting", "Stable" scrolls) that map to `BLESSED` / `SAFE`.
- Ids are the host's instance and template ids; nothing of an engine's scroll catalog is on the wire, so a build with
  other scroll data needs only its host mapping.
- Multi-enchant of Essence (several items in one request) is another action, not this command.

## Threat model

The commands cross a trust boundary: a player-initiated, destructive action on the game world, executed by the host
on the player's behalf.

- **Attacker:** the player, or a script holding the player's own platform token. It controls every request field (ids,
  expected level, support pair, `requestId`), their timing (parallel requests, retries) and their rate.
- **What holds:** the platform authorizes the owner (owned characters only, checked on every request, no linked
  characters) and limits the rate; the host's commands consumer requires a user initiator (owner scope); the host checks
  that every named instance belongs to the character and re-validates the payload; every check and the attempt run
  under one lock (R10), so parallel requests cannot enchant a stale level; the roll and every game rule are the
  engine's (R9); a retry never rolls twice (R11); bans hold (R14); the device-bound item lock is relaxed only with the
  platform's fresh owner verification (R15). Enchanting in series is a game mechanic: allowed, bounded by the rate
  limit.
- **Headless risk:** a packet built on a stale mirror would make the game server punish the player's account; the
  mirror gate refuses before the first packet (R12).
- **Out of scope:** another local OS account, local admin, malware under the player's account, a compromised signing
  key, a captured platform or host node.
- **Baseline:** the game client's own enchant window: the app path offers nothing the client cannot do, with the same
  engine code and the same outcome.

## Rollout

Order: api minor release (both commands, results, `model/` types, the refusal enum, `ItemEnchantSettings` and the key in
the catalog, and the breaking rename below; in 0.160.0 the attempt fee: `INSUFFICIENT_FEE`, `attemptFee` and its keys); nx-gameservers (endpoints, the reply's item write, the renamed token); the
embedded host (engine service, handlers, receipt resolver, the key turned on per server in its `l2nx-app.properties`); nx-pulse per client profile once its enchant stage closes. An older host does not know the
commands and answers `UNSUPPORTED_COMMAND`, and its snapshot has no `character.itemEnchant` group.

**Breaking (wire): `NOT_IN_GAME` is renamed `NO_HEADLESS_SESSION`** in `TeleportRefusalReason` and
`AutoHuntRefusalReason`, in the same api release, without a deprecated copy (`CLAUDE.md` › Breaking wire changes). No
straddle: the platform does not read `NOT_IN_GAME`, and the headless host ships the rename in the same deploy window as
the platform, sending only `NO_HEADLESS_SESSION` from then on. The platform's catalog key and its texts in four locales
are renamed in the same delivery.

**api 0.162.0: the check names no support item, the targets carry `supportOptions`** (owner, 2026-12-12). Breaking at
source level for code that sets `supportItemId` / `supportItemTemplateId` on `CheckEnchantItemCommand`; on the wire the
removed pair is simply absent. No straddle: the platform sends no support item from the release on, and a host that has
not restarted answers the targets without `supportOptions` (read as `null`, not disclosed) and its chance without a
support item, which is what the command now asks. The embedded host ships the new check in the same core release as
the attribute enchant.

**api 0.163.0: `safe` on the targets and support options** (owner, 2026-12-13). Additive: a host that has not
restarted sends no `safe`, read as `null` (unknown), and the app then warns as before.

## Decisions

- **One command family `item.enchant`, no `item.modification` family** (owner, 2026-12-10): the attribute and life
  stone designs are obsolete and are redone later after this one. Rejected: the `ItemModificationCommand` interface and
  a shared refusal enum for five commands (an interface and an enum without a second consumer).
- **No app-phantom: offline lock, load without placing, engine call, discard** (owner, 2026-12-10, R8): enchant has no
  state between attempts, and the out-of-game pattern is already proven by the class change. Rejected: a character held
  in the world between clicks (needed only by a life stone re-roll; it brought spot pools, idle and supersede ends and
  their invariants).
- **One engine service for the packet and the command** (R9): app paths that copied packet logic drifted from the
  client before. Rejected: a command handler next to the packet with its own copy of the logic.
- **The engine order stays; the receipt claims a pre-state before the attempt and records the result after** (R11).
  Rejected: moving the roll before the scroll spend so the receipt could journal the outcome first (it changes the
  client path too).
- **Applicability from the engine: `CheckEnchantItemCommand`** (R5, R6): the platform never repeats the engine's
  check, and builds without a published enchant catalog work the same. Rejected: platform filters of the targets from a
  catalog (a copy of the engine rule that drifts). Was: no enchant catalog in the gamedata sync at all; since
  2026-12-11 the registry is published for the scroll picker and the wiki
  ([`../030-gamedata-sync/enchant-contract.md`](../030-gamedata-sync/enchant-contract.md)), and target applicability
  stays here.
- **`success` + `EnchantFailureOutcome`, the client's wording** (R3): `DESTROY` (the client's "destroyed
  (crystallized)"; crystals are a by-product, in `received`), `RESET`, `DECREASE`, `RETAIN`. Rejected: an
  `EnchantOutcome` with `FAILED_*` values (a second vocabulary for one concept), `CRYSTALLIZE` (the game destroys with
  or without crystals), `EnchantFailureEffect` (owner's choice of name).
- **One `SCROLL_NOT_APPLICABLE` for everything the engine's check refuses**: the engine answers one boolean and the
  client one message. Rejected: `ENCHANT_LIMIT`, `SUPPORT_NOT_APPLICABLE`, `ITEM_NOT_ENCHANTABLE` apart (they would
  need logic next to the engine's).
- **`EnchantScrollType` stays in the list result** (owner, 2026-12-10, Q4): the app shows the scroll's type next to
  its failure outcome. Rejected: dropping it as derivable from `failureOutcome`.
- **`NO_HEADLESS_SESSION`, and `NOT_IN_GAME` renamed in all three enums** (owner, 2026-12-10, Q9): the name says what
  is missing. Rejected: reusing `NOT_IN_GAME` (it reads as the opposite of the embedded host's `CHARACTER_ONLINE`).
- **`ITEM_NOT_FOUND` / `MATERIAL_NOT_FOUND` are `NOT_FOUND` with a reason** (design, 2026-12-10): the platform answers
  `404` for both. This differs from teleport, where a missing destination is `INVALID_STATE` so that `NOT_FOUND` stays
  the character's; here the reason disambiguates, and a missing character carries none.
- **A non-scroll named as the scroll is `MATERIAL_NOT_FOUND`** (this spec): the named material does not exist as an
  enchant scroll; the list command has no `SCROLL_NOT_APPLICABLE`. Rejected: an empty target list (the result would
  have no scroll type to show).
- **`OUTCOME_UNKNOWN` is final** (owner, 2026-12-10, Q6): the platform answers `500 OUTCOME_UNKNOWN` and never repeats
  the command. Rejected: a `202` the client would poll forever.
- **Per-server switch only on the embedded host** (owner, 2026-12-10, Q3): nx-pulse gets the feature per client profile
  through its onboarding stage. Rejected: a pulse switch through its `APP` snapshot in this delivery.
- **The list command implements `OwnerVerified`** (this spec, by [`spec.md`](spec.md) R28): every owner-scoped command
  does, as `CheckOfflineFishingCommand`; the platform sends `false`. Rejected: a read command outside the owner scope
  (the consumer would accept a service initiator for a player's character).

- **A fee per attempt, charged whatever the outcome, refused before anything is spent** (owner, 2026-12-11, R16): the
  fee is the price of the attempt, like the scroll. Rejected: a fee only on success (a destroyed item would make the
  attempt free) and a fee on `CheckEnchantItemCommand` (a read).
- **No recently-left-game delay for enchant** (owner, 2026-12-11): the app sessions' delay after the character left the
  game (`app.session.recently-left-game-minutes`) does not apply to an enchant attempt.
- **The check returns every fitting support item with its chance** (owner, 2026-12-12, after the frontend review): the
  app shows the support item choice with the chance of each in one call. The host computes it on the one load of the
  character the check already takes. Rejected: the platform sending one check per support item (one load of the
  character under its offline lock per command) and the platform computing the chance from the registry's
  `baseChanceBonusPercent` (the engine adds character bonuses the platform does not know).

## Out of scope

- Attribute, life stone insert and re-roll, augmentation removal: separate designs after this one, on a shared engine
  service pattern. The app-phantom session, its spot pools, `OFFLINE_PHANTOM` and its logout reasons went with the old
  design and are not planned.
- Multi-enchant (several items in one request).
- Platform-side target filters from the gd-sync enchant registry: target applicability is `CheckEnchantItemCommand`.
- Owner verification for user portals other than the one the platform supports today (a limit that existed before
  this feature): an item under a device-bound lock stays `ITEM_LOCKED` there.

## Open questions

None.

## Links

- [`spec.md`](spec.md), [`catalog.md`](catalog.md), [`change-character-class.md`](change-character-class.md),
  [`teleport-character.md`](teleport-character.md), [`accept-mail.md`](accept-mail.md)
- [`../038-app-offline-sessions.md`](../038-app-offline-sessions.md), [`../040-command-receipts.md`](../040-command-receipts.md),
  [`../041-settings-sync.md`](../041-settings-sync.md),
  [`../030-gamedata-sync/enchant-contract.md`](../030-gamedata-sync/enchant-contract.md)
- `nx-gameservers/docs/specs/088-item-enchant.md`, `nx-gameservers/docs/specs/089-owner-verification.md`,
  `nx-pulse/docs/specs/001-headless-sessions/`
