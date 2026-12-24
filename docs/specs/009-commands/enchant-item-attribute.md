# Commands - enchant item attribute

> Owner: @n1rmataqq. Issue: [l2nx/nx-gameservers#302](https://github.com/l2nx/nx-gameservers/issues/302). Design
> approved 2026-12-12; execution through the client's packets, in the game and out of it -
> [l2nx/nx-gameservers#323](https://github.com/l2nx/nx-gameservers/issues/323), approved 2026-12-19.
>
> Counterparts: `nx-gameservers/docs/specs/102-item-enchant-attribute.md` (platform endpoints
> `POST /commands/items/enchant-attribute` and `/commands/items/enchant-attribute-check`, permission, rate limits, the
> `gs.items` / `gs.item_attributes` write of the reply, the `value` → `power` rename of the item read model),
> the reference host's own attribute enchant doc (its steps and refusals on the packet path),
> `nx-gamedata/docs/specs/035-attribute-stone-registry.md` (storage of the attribute stone registry and the
> `ATTRIBUTE_STONE` picker), and `nx-pulse/docs/specs/001-headless-sessions/` (the headless executor: onboarding stage
> 004 together with enchant).
>
> Related: [`enchant-item.md`](enchant-item.md) (the pattern this command copies; every rule of it that is not
> overridden here holds), [`spec.md`](spec.md) (rail: `OwnerVerified`, `initiator`, `COMMAND_EXPIRED`,
> `UNSUPPORTED_COMMAND`, R29 bans), the capability
> [`adapter/command-scenario`](../../../openspec/specs/adapter/command-scenario/spec.md) (which packets the command sends and how the
> replies are read), [`../040-command-receipts.md`](../040-command-receipts.md),
> [`../038-app-offline-sessions.md`](../038-app-offline-sessions.md) (app settings file, fees R31),
> [`../041-settings-sync.md`](../041-settings-sync.md) (R4 `attribute` group, R12 `character.itemAttribute`),
> [`../030-gamedata-sync/attribute-stone-contract.md`](../030-gamedata-sync/attribute-stone-contract.md) (the attribute
> stone registry).

## Summary

Two commands let a player enchant an attribute into an item of their character from the app with attribute stones.
`CheckEnchantItemAttributeCommand` asks the host which items a chosen stone fits, which of the character's stones fit a
chosen item, or whether one pair fits, and for each fitting pair the attribute that lands on the item, its current and
maximum power and the chance (R5, R6); the engine decides all of it, so the platform never repeats an engine rule.
`EnchantItemAttributeCommand` runs up to `count` attempts in a row with one stone stack on one item, the way the game
client's attribute request does; the batch ends at the cap, when the stones or the fee run out, or when `count`
attempts are done (R1-R4). The result says how many attempts succeeded and failed, the power before and after, why the
batch stopped, and carries the item rows after it. A failure spends the stone and never lowers the attribute.

An embedded host runs the command for a character in the game whose client speaks protocol 557 and for a character out
of the game, as for enchant (R8): it plays the client's own packets into the game's own handlers (R9). A headless host
(nx-pulse) sends them in the character's headless session (R12, executed in its onboarding stage 004). A refusal means
that nothing was spent (R10); a refusal after the stones were spent, or a crash, is `OUTCOME_UNKNOWN`. A retry with the
same `idempotencyKey` never runs a second batch (R11). An embedded server offers the feature through
`app.character.item-attribute.enabled`, off by default, and may charge a fee per attempt
(`app.character.item-attribute.attempt-fee.*`), checked before the batch and charged after it for the attempts made:
when the fee covers only some attempts, those run and the batch stops with `INSUFFICIENT_FEE`; when it covers none, the
command is refused with `INSUFFICIENT_FEE` (R13, R16).

Which items are attribute stones on a server, the attribute each carries and its stone type is reference data the host
publishes through gd-sync: the attribute stone registry
([`../030-gamedata-sync/attribute-stone-contract.md`](../030-gamedata-sync/attribute-stone-contract.md)); the app's
stone picker reads it. Applicability and caps per item are not in the registry: they are `CheckEnchantItemAttributeCommand`.

```mermaid
sequenceDiagram
    participant P as platform
    participant H as host
    P->>H: CheckEnchantItemAttributeCommand (characterId, stone?, item?)
    H-->>P: entries (item, stone, attribute, power, maxPower, chance)
    P->>H: EnchantItemAttributeCommand (item, stone, count, idempotencyKey)
    H-->>P: attribute, previousPower, power, successCount, failCount, stopReason, item rows
```

```mermaid
flowchart TB
    cmd["EnchantItemAttributeCommand"] --> gates{"deadline, receipt, enabled"}
    gates -->|refused| problem["CommandProblem + reason, nothing spent"]
    gates -->|passed| who{"in the game with a 557 client?"}
    who -->|yes| queue["the turn among the player's packets"]
    who -->|no, out of the game| load["load without placing in the world"]
    who -->|other client, store, app session| problem
    queue --> checks{"named item and stone, attempts the fee covers, deadline, under one lock"}
    load --> checks
    checks -->|refused| problem
    checks -->|passed| claim["receipt claim"]
    claim --> packets["the client's packets into the game's handlers, count = the paid attempts"]
    packets -->|refused, stones intact| problem
    packets -->|refused, stones are gone, or a failure| unknown["OUTCOME_UNKNOWN, the receipt stays open"]
    packets -->|result of the batch| fee["the fee of the attempts made (R16)"]
    fee --> result["EnchantItemAttributeResult with stopReason, recorded in the receipt"]
```

## Problem

A player wants to raise the attribute of an item of their character from the app, without the game client or next to it.
In the game the player uses an attribute stone, picks the item in the window that opens, sets how many stones to
insert and confirms; the client shows the result of the whole batch. The app needs the same action: which items a stone
fits (or which stones fit an item) and up to which power, then the batch.

The attribute rules are the engine's and differ by build and by server configuration: which grades and item kinds
accept an attribute, the cap per stone type and grade, the opposite attribute an armor receives, the chances and their
bonuses, custom stone tables. The app must not invent any of it: the outcome must be exactly the one the client path
gives.

Terms follow the L2NX glossary: `attribute` (existing, reference data: an element of attack or defence; `Attribute`,
its values `FIRE`, `WATER`, `WIND`, `EARTH`, `HOLY`, `DARK` canonical as they are), `attribute-target` (new, reference
data: `AttributeTarget` `WEAPON` / `ARMOR`; a weapon carries the attack attribute, an armor the defence one),
`attribute-stone` (new, reference data: an item that adds attribute power to an item when enchanted into it; the stone
itself is an `item`), `attribute-stone-type` (new, reference data: the closed list that decides the cap tier;
`AttributeStoneType`, renamed from `AttributeItemType`), `attribute-change-item` (new, reference data: an item that
changes the attribute of an item; `EtcItemType.ATTRIBUTE_CHANGE_ITEM`, renamed from `CHANGE_ATTR`; no registry and no
command in this delivery), `attribute-power` (new, concept: the numeric value of an attribute on an item; `power` /
`maxPower`), `enchant-attribute` (new, action: attempts to raise an item's attribute power with attribute stones). The
new terms land in the nx-l2 public glossary in the delivery.

## Requirements

**Must:**

- R1. `EnchantItemAttributeCommand` and `CheckEnchantItemAttributeCommand` MUST ship as `NxCommand`s in package
  `api.kafka.commands.item.attribute`, routed by their simple names, with result types `EnchantItemAttributeResult` and
  `CheckEnchantItemAttributeResult`. `EnchantItemAttributeRefusal` (extension keys `REASON`, `APP_FEE`, as `EnchantItemRefusal`) sits in the same package; `AttributeEnchantEntry`,
  `EnchantItemAttributeRefusalReason` and `AttributeEnchantStopReason` in its `model/`. The attribute is the existing
  `api.domain.Attribute` (`FIRE`, `WATER`, `WIND`, `EARTH`, `HOLY`, `DARK`). `ReceivedItem` is now shared by two
  command families and moves from `item.enchant.model` to `api.domain.item` (Rollout). Both commands implement
  `OwnerVerified` and are owner-scoped ([`spec.md`](spec.md) R28, R30): the player is `initiator.userId`.
- R2. `EnchantItemAttributeCommand` payload. The protection, dedup and idempotency fields are the canonical ones of
  every command that changes the game world ([`offline-fishing.md`](offline-fishing.md) R2):

  | Field                 | Type      | Required | Notes                                                            |
  | --------------------- | --------- | -------- | ---------------------------------------------------------------- |
  | `characterId`         | `long`    | yes      | Character whose item receives the attribute                      |
  | `itemId`              | `long`    | yes      | The item instance                                                |
  | `itemTemplateId`      | `long`    | yes      | Its item template as the app saw it (`ITEM_NOT_FOUND` otherwise) |
  | `stoneItemId`         | `long`    | yes      | The attribute stone stack used                                   |
  | `stoneItemTemplateId` | `long`    | yes      | Its item template (`MATERIAL_NOT_FOUND` otherwise)               |
  | `count`               | `int`     | yes      | The most attempts to run, `>= 1`; the host stops earlier by R4   |
  | `ownerVerified`       | `boolean` | no       | R15; absent reads as `false`                                     |
  | `deadline`            | `Instant` | yes      | Checked only before the host acts (R11)                          |
  | `idempotencyKey`      | `UUID`    | yes      | Business identity of the batch, stable across retries (R11)      |

  No expected power: "insert up to `count`, never above the cap" stays valid when the app's view lags, and the command
  never lowers an attribute, so a stale view cannot make it do harm. The constructor rejects a non-positive id or
  `count`, `itemId = stoneItemId`, and a `null` `deadline`, `idempotencyKey` or `initiator`. Gson bypasses the
  constructor, so the host re-validates: `VALIDATION_FAILED` without a reason. The platform answers `400` for these
  before it sends. The wire requires only `count >= 1`; the ceiling of `1..1000` is a platform rule, not the wire's.

- R3. `EnchantItemAttributeResult`:

  | Field            | Type                         | Notes                                                                                                          |
  | ---------------- | ---------------------------- | -------------------------------------------------------------------------------------------------------------- |
  | `attribute`      | `Attribute`                  | The attribute the batch raised on the item (an armor gets the stone's opposite, as the engine decides)         |
  | `previousPower`  | `int`                        | Power of that attribute on the item before the batch, `>= 0` (`0`: the item did not carry it)                  |
  | `power`          | `int`                        | Power after the batch, `>= previousPower`                                                                      |
  | `successCount`   | `int`                        | Attempts that succeeded, `>= 0`                                                                                |
  | `failCount`      | `int`                        | Attempts that failed, `>= 0`; `successCount + failCount` is between `1` and `count`                            |
  | `stopReason`     | `AttributeEnchantStopReason` | Why the batch stopped (R4)                                                                                     |
  | `received`       | `List<ReceivedItem>`         | Items the batch gave the character; normally empty, never `null`                                               |
  | `items`          | `List<ItemDbDto>`            | The rows after the batch of every item it changed or created: the item, the stone remainder, the fee remainder |
  | `deletedItemIds` | `List<Long>`                 | Instances the batch deleted: an exhausted stone or fee stack; empty when none                                  |
  | `observedAt`     | `Instant`                    | Host time of the rows, so the platform orders them against the CDC rows of the same items (newest wins)        |
  | `appFee`         | `Fee?`                       | The app's fee summed over every attempt of the batch (R16); `null` when none was taken. Shape: [`guide.md`](guide.md) § Fees |

  A failed attempt spends its stone (and its fee) and leaves the power as it is. The constructor rejects a negative
  power, count or `power < previousPower`, a zero total of attempts, and `null` lists. `items` and `deletedItemIds`
  follow [`enchant-item.md`](enchant-item.md) R4: the same `ItemDbDto` rows db-sync publishes, ordered by `observedAt`;
  the item row carries the new power in `ItemDbDto.attributes`.

- R4. `AttributeEnchantStopReason` is a closed list: what ended the batch, told from the attempts of the client's result
  packet (owner, 2026-12-19). When several hold at once, the first in this order is the reason: `COUNT_DONE` >
  `STONES_EXHAUSTED` > `INSUFFICIENT_FEE`; `LIMIT_REACHED` is a batch that none of them ended:

  | Value              | When                                                                                                 |
  | ------------------ | ---------------------------------------------------------------------------------------------------- |
  | `LIMIT_REACHED`    | The game stopped before `count`, with stones left: the next attempt is impossible because of the cap |
  | `COUNT_DONE`       | `count` attempts ran, also when the last one met the cap                                             |
  | `STONES_EXHAUSTED` | The stone stack is used up before `count`, also when the last stone met the cap                      |
  | `INSUFFICIENT_FEE` | Embedded host: every attempt the fee covers ran, fewer than `count`, with stones left (R16)          |

  `LIMIT_REACHED` does not mean `power = maxPower`: when the stone's step does not divide the cap, the power stays below
  it and the next step would cross it. The other way round, a batch whose last attempt met the cap does not say so: the
  packets do not tell the two apart.

  `INSUFFICIENT_FEE` is on purpose the same token as the refusal reason: one word for "the fee is not enough" across the
  platform. The enum is not shared with the refusal enum: a stop is a result, a refusal a problem.

- R5. `CheckEnchantItemAttributeCommand` payload: `characterId` (`long`), `stoneItemId`, `stoneItemTemplateId` (`Long`,
  both or none), `itemId`, `itemTemplateId` (`Long`, both or none), `ownerVerified` (`boolean`, R15), `deadline`
  (`Instant`), `initiator` (`CommandInitiator`, as every command, [`spec.md`](spec.md)). At least one of the two pairs
  is set. The constructor rules of R2 apply to what is set. The answer by what is set:

  | Set          | `entries`                                                            |
  | ------------ | -------------------------------------------------------------------- |
  | stone        | Every item of the character this stone fits now                      |
  | item         | Every attribute stone stack of the character that fits this item now |
  | stone + item | At most one entry: the pair, when it fits now                        |

  It is read-only: no `idempotencyKey`, nothing stored, no receipt, no gs.commands row on the platform; a retry simply
  asks again.

- R6. `CheckEnchantItemAttributeResult { entries: List<AttributeEnchantEntry> }`, empty when nothing fits, never
  `null`. `AttributeEnchantEntry`:

  | Field                  | Type        | Notes                                                                                                  |
  | ---------------------- | ----------- | ------------------------------------------------------------------------------------------------------ |
  | `itemId`               | `long`      | The item                                                                                               |
  | `itemTemplateId`       | `long`      | Its template                                                                                           |
  | `stoneItemId`          | `long`      | The stone stack                                                                                        |
  | `stoneItemTemplateId`  | `long`      | Its template                                                                                           |
  | `attribute`            | `Attribute` | The attribute that lands on the item: the stone's own on a weapon, its opposite on an armor (engine's) |
  | `power`                | `int`       | The item's current power of that attribute, `>= 0`                                                     |
  | `nextPower`            | `int`       | The power after one successful attempt with this stone: the engine's step; `power < nextPower`         |
  | `maxPower`             | `int`       | The cap this stone can raise it to on this item, `>= nextPower`                                        |
  | `successChancePercent` | `Double?`   | `0..100`, the chance one attempt succeeds for this character; `null` when the host cannot disclose it  |

  A pair is an entry exactly when the engine's own pre-attempt check passes for it (R9): grade, item kind, the
  attribute already on the item, the number of attributes an armor holds, the opposite pair, the cap with the server's
  configuration and custom stone tables applied. A pair at its cap is not an entry (the attempt would be
  `STONE_NOT_APPLICABLE`), and a pair whose next step would cross the cap is none either, so
  `power < nextPower <= maxPower` always holds. The step is the engine's (it differs by item kind and by the current
  power), so the app shows `power → nextPower` without knowing it (owner, 2026-12-12, after the frontend review; added
  in api 0.162.0). `maxPower` is the cap of this stone type: a pair whose
  stone has reached its cap while a higher stone type would go further is simply absent; the per-type caps of the
  server are in `gamesettings.attribute.limits` ([`../041-settings-sync.md`](../041-settings-sync.md) R4). The chance
  includes every bonus the engine applies to this character (premium included).

- R7. Refusals of both commands carry a reason code under `EnchantItemAttributeRefusal.REASON` in
  `CommandProblem.extensions`, from the closed enum `EnchantItemAttributeRefusalReason` (table below). The tokens are
  the enchant tokens with the same meaning; the enum is separate from `EnchantItemRefusalReason` because the two
  families differ (`ITEM_CHANGED` and `SCROLL_NOT_APPLICABLE` have no place here, `STONE_NOT_APPLICABLE` none there).
- [host rule] R8. Embedded host execution: exactly as [`enchant-item.md`](enchant-item.md) R8, for both commands. A
  character in the game whose client speaks protocol 557 takes the command in turn with its own packets; a character out
  of the game is loaded for the one command without placing it in the world. A client of another protocol is
  `CHARACTER_ONLINE`. `CHARACTER_BUSY`: the character trades or fishes, the lock is held by another command, the turn did
  not come in time or the player left before it, or the game's packet rate limit dropped the command's packet. An
  attribute window the player has open is cancelled by the command; its stones are not spent.
- [host rule] R9. One path with the client ([`enchant-item.md`](enchant-item.md) R9). The host MUST play the client's
  own packets into the game's own packet handlers: use the stone, and once the game lists the item as a possible target,
  the attribute request with the count. The scenario is `EnchantItemAttributeScenario` of `l2-protocol-game-p557-mapper`
  ([`adapter/command-scenario`](../../../openspec/specs/adapter/command-scenario/spec.md)). The checks, the cap, the chance, the rolls
  and the loop of the batch are the handlers'; the command repeats none of them and checks only that the named item and
  stone are the ones in the inventory and that the stone is an attribute stone. What the client path does about a forged
  or impossible request (an illegal-action report) holds for the command too. `CheckEnchantItemAttributeCommand` sends
  no packet: it calls the engine's pre-attempt check, limit and chance code, without a roll.
- [host rule] R10. A refusal means that nothing was spent. The command's own checks (the item and the stone present and
  owned, their templates, the fee of one attempt) run before the claim under the inventory lock, held until the reply,
  so a second command racing the first sees the first one's result (a pair at its cap is `STONE_NOT_APPLICABLE`, a
  used-up stone `MATERIAL_NOT_FOUND`), never the state before it. After a refusal of the game the host compares the
  count of the stones with that before the packets: unchanged - the reason, fewer - `OUTCOME_UNKNOWN`.
- R11. Idempotency and deadline: [`enchant-item.md`](enchant-item.md) R11 with one batch in place of one attempt.
  - An embedded host records the outcome under `idempotencyKey` in the command receipts store
    ([`040`](../040-command-receipts.md)): a claim before the first packet, the result after the batch. A refusal after
    the stones were spent, a failure of a handler, a lost reply and a crash answer `OUTCOME_UNKNOWN`: the receipt stays
    open, a retry answers the same, and the batch never runs again. There is no resolver and no pre-state.
  - A headless host keeps no outcome store: it deduplicates by `Correlation-Id`, and the platform never sends one
    `idempotencyKey` twice. A session that ends after the attribute request reached the game answers `OUTCOME_UNKNOWN`.
  - The deadline is checked only before the host acts. Once the batch may have started, the host answers the real
    outcome even past the deadline, never `COMMAND_EXPIRED`.
- R12. Headless host (nx-pulse). The headless host runs the batch in the character's headless session through the
  game protocol, as the client does, after the mirror gate of [`enchant-item.md`](enchant-item.md) R12 (a mirror not
  loaded or not matching the command refuses before the first packet). Contract notes for its onboarding stage 004,
  which executes them; until it closes, a headless host answers `UNSUPPORTED_COMMAND`:

  | Wire field                                                         | Packet                                                                                                                                                     |
  | ------------------------------------------------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------- |
  | `stoneItemId`                                                      | The stone used first through the client's item-use request, which opens the attribute window                                                               |
  | `itemId`, `count`                                                  | `D0:0x32` `RequestExEnchantItemAttribute(objectId = itemId, count)`                                                                                        |
  | `previousPower`, `power`, `successCount`, `failCount`, `attribute` | `ExAttributeEnchantResult` (`FE:0x63` or `FE:0x62` by client profile); a field the profile's packet lacks comes from the inventory mirror before and after |
  | `stopReason`                                                       | Derived by R4 from the counts and the stones held                                                                                                          |
  | `successChancePercent` (check)                                     | Only for the selected pair, when the profile discloses it; otherwise `null`                                                                                |

  A client profile whose request carries no count sends one request per attempt and stops by R4. One operation is in
  flight per session; a second answers `CHARACTER_BUSY`. No settings switch and no fee on the headless host:
  `FEATURE_DISABLED` and `INSUFFICIENT_FEE` are the embedded host's only.

- R13. App settings keys (catalog in [`038`](../038-app-offline-sessions.md#app-settings-file), public table in
  `docs/public/{en,ru}/configuration.md`, reference file `l2nx-app.properties`):

  | Key                                                            | Type    | Default | Meaning                                                      |
  | -------------------------------------------------------------- | ------- | ------- | ------------------------------------------------------------ |
  | `app.character.item-attribute.enabled`                         | boolean | `false` | Item attribute enchant from the app; off: `FEATURE_DISABLED` |
  | `app.character.item-attribute.attempt-fee.enabled`             | boolean | `false` | Fee per attempt (R16); `true` requires the two keys below    |
  | `app.character.item-attribute.attempt-fee.item-template-id`    | long    | unset   | Item template of the fee, stackable and known to the host    |
  | `app.character.item-attribute.attempt-fee.item-template-count` | long    | unset   | How many of it one attempt costs                             |

  The snapshot carries them as `character.itemAttribute` (`ItemAttributeSettings { enabled, attemptFee }`, nullable on
  `CharacterSettings`, [`041`](../041-settings-sync.md) R12); the host reads them as `ItemAttributeRules` on
  `CharacterRules.itemAttribute()`, with `attemptFee()` as `FeeRules`. `null` comes from a host whose adapter predates
  the group and reads as "no attribute enchant on this server". Off by default like every feature that acts on the
  world.

- [host rule] R14. Bans: [`enchant-item.md`](enchant-item.md) R14 on both commands, a character out of the game.
- R15. `ownerVerified` (owner, 2026-12-12, Q9). The engines' attribute path has no item-lock check today, so a host
  does not emit `ITEM_LOCKED` now; the token stays in the enum for the day an engine adds the check. The platform still
  runs the lazy owner verification of enchant (`nx-gameservers/docs/specs/088-item-enchant.md` §6.2): its replica
  shows a device-bound item lock on the character → fresh owner verification → `ownerVerified = true`; no lock →
  `false`; it never sends `true` without that verification. `true` opens the device-bound item lock where the game's
  handler checks it ([`enchant-item.md`](enchant-item.md) R15), so an engine that adds the check needs no host change.
  `CheckEnchantItemAttributeCommand` carries `false`.
- [host rule] R16. Attempt fee ([`038`](../038-app-offline-sessions.md) R31). With
  `app.character.item-attribute.attempt-fee.enabled = true` an embedded host takes `itemTemplateCount` of
  `itemTemplateId` for every attempt made, whatever its outcome. Before the claim, under the inventory lock (R10), the
  host counts how many attempts the character can pay, counting what the attempts themselves spend of the same template
  (the stone when the fee item is the stone): none is the refusal `INSUFFICIENT_FEE`, nothing spent, with the extension
  `appFee` (a `Fee` object); fewer than `count` is no refusal, the batch is sent with that many attempts and answers
  `stopReason = INSUFFICIENT_FEE` when all of them ran with stones left. The fee is charged once, after the result, for
  the attempts made (owner, 2026-12-19); a refusal and an unknown outcome charge nothing. A charge that fails and a
  crash before it are those of [`enchant-item.md`](enchant-item.md) R16. A fee item the host does not know or that is
  not stackable refuses with `FEATURE_DISABLED` and one ERROR per rules version. `CheckEnchantItemAttributeCommand`
  charges nothing and does not refuse for the fee.

### Reason codes

| Reason                 | Command | When                                                                                                                                                                                                            | Status                          |
| ---------------------- | ------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------- |
| `ITEM_NOT_FOUND`       | Enchant | The character has no item `itemId`, or its template is not `itemTemplateId`                                                                                                                                     | `NOT_FOUND`                     |
| `MATERIAL_NOT_FOUND`   | both    | The character has no stone `stoneItemId`, its template is not `stoneItemTemplateId`, or it is not an attribute stone                                                                                            | `NOT_FOUND`                     |
| `STONE_NOT_APPLICABLE` | Enchant | The game does not list the item for the stone or refuses the pair: grade, item kind, another attribute on a weapon, the armor's attribute count or opposite pair, the cap already reached — whatever it refuses | `INVALID_STATE`                 |
| `CHARACTER_ONLINE`     | both    | Embedded host: in the game with a client of a protocol other than 557                                                                                                                                           | `INVALID_STATE`                 |
| `NO_HEADLESS_SESSION`  | both    | Headless host: no headless session, or it ended before the attribute request reached the game                                                                                                                   | `INVALID_STATE`                 |
| `STORE_OR_TRADE_OPEN`  | Enchant | Not emitted by the embedded host nor by the 557 scenario, which answer `CHARACTER_BUSY`; a host of another protocol may                                                                                         | `INVALID_STATE`                 |
| `ACTIONS_DISABLED`     | Enchant | The game refuses because the character cannot act: dead, stunned, asleep or paralysed, in the game or logged out so                                                                                             | `INVALID_STATE`                 |
| `ITEM_LOCKED`          | Enchant | Reserved: a host whose engine checks the item lock on this path refuses an item under a device-bound lock when `ownerVerified` is `false`; not emitted today (R15)                                              | `FORBIDDEN`                     |
| `INSUFFICIENT_FEE`     | Enchant | Embedded host: the character cannot pay the fee of even one attempt (R16); extension `appFee`                                                                                                                   | `INVALID_STATE`                 |
| `FEATURE_DISABLED`     | both    | Embedded host: `app.character.item-attribute.enabled = false`; on `EnchantItemAttributeCommand` also a fee item the host does not know or that is not stackable (R16)                                           | `INVALID_STATE`                 |
| `CHARACTER_BANNED`     | both    | Active in-game ban; embedded host: a character out of the game (R14)                                                                                                                                            | `FORBIDDEN`                     |
| `CHARACTER_JAILED`     | both    | Jailed, when the game's own handler refuses it (R14)                                                                                                                                                            | `FORBIDDEN`                     |
| `CHARACTER_BUSY`       | both    | Embedded host: the character trades or fishes, the lock is held by another command, the turn did not come or the game's packet rate limit dropped the packet (R8); headless host: a store is open or another operation is in flight | `INVALID_STATE`                 |
| `OUTCOME_UNKNOWN`      | Enchant | The outcome cannot be determined: a refusal after stones were spent, a failure or a crash after the claim, or a headless session lost after the request (R11)                                                   | `INTERNAL_ERROR`                |
| `COMMAND_EXPIRED`      | both    | `deadline` passed before the host acted (R11)                                                                                                                                                                   | rail ([`spec.md`](spec.md) R23) |
| `VALIDATION_FAILED`    | both    | A malformed payload (R2, R5); no reason                                                                                                                                                                         | rail                            |
| `UNSUPPORTED_COMMAND`  | both    | A host without a handler, or a headless client profile whose stage 004 is not closed (R12)                                                                                                                      | rail                            |

The `rail` rows are `CommandStatus` values, not constants of the reason enum. A missing character is `NOT_FOUND`
without a reason. `OUTCOME_UNKNOWN` is a problem only, final: the platform never resends the command.
`CheckEnchantItemAttributeCommand` answers a pair that does not fit, and an item the character does not have (or whose
template is not `itemTemplateId`), with an empty `entries`, not a refusal.

### Stone types

`AttributeStoneType` (`api.domain.item`, the `type` of `gamesettings.attribute.chances` / `.limits` and of the
registry record) is the existing closed list, renamed from `AttributeItemType` (Rollout), with all seven values kept
(owner, 2026-12-12, Q8): `STONE`, `STONE_SUPER`, `ROUGH_ORE`, `CRYSTAL`, `CRYSTAL_SUPER`, `JEWEL`, `ENERGY`. The
`target` of those settings stays `AttributeTarget` (`WEAPON`, `ARMOR`), the glossary's `attribute-target`. The type decides the cap tier on each grade; the caps are
the server's (`gamesettings.attribute.limits`, `maxPower` per grade, type and target). A stone kind of a build outside
the list is a new closed value, by the api, platform, host order.

### Edge-flow table

| Situation                                            | Outcome                                                                                                  |
| ---------------------------------------------------- | -------------------------------------------------------------------------------------------------------- |
| `count = 10`, all ten run below the cap              | `COUNT_DONE`, `successCount + failCount = 10`                                                            |
| `count = 10`, the cap is reached on the 4th success  | `LIMIT_REACHED`, the remaining stones untouched                                                          |
| The next step would cross the cap, power below it    | `LIMIT_REACHED`, `power < maxPower`                                                                      |
| The last of `count` attempts reaches the cap         | `COUNT_DONE`; on the last stone, with fewer attempts than `count`, `STONES_EXHAUSTED`                    |
| `count` above the stones held                        | The stones run out: `STONES_EXHAUSTED`, the stone id in `deletedItemIds`                                 |
| Fee on, it covers 3 of 10 attempts                   | Three run, `INSUFFICIENT_FEE` as the stop reason                                                         |
| Fee on, it covers none                               | Refusal `INSUFFICIENT_FEE` before the claim, nothing spent                                               |
| The game refuses, but stones are gone                | `OUTCOME_UNKNOWN`, no fee; the receipt stays open                                                        |
| A trade of the player in the game is open            | No refusal: using the stone cancels it, as with the client                                               |
| Every attempt fails                                  | `successCount = 0`, `power = previousPower`, stones (and fees) spent                                     |
| Item already at the stone's cap                      | `STONE_NOT_APPLICABLE` before anything is spent; not an entry of the check                               |
| Weapon already carries another attribute             | `STONE_NOT_APPLICABLE` (engine rule); not an entry of the check                                          |
| Armor with a fire stone                              | `attribute = WATER` (the opposite), as the engine decides                                                |
| Double click: two commands with two keys on one item | The second runs under the lock after the first: from the new power, or `STONE_NOT_APPLICABLE` at the cap |
| Retry with the same `idempotencyKey`                 | Embedded host: the recorded result; headless host: never reaches it, the platform answers from its audit |
| Crash between the claim and the result               | The receipt stays open: every retry answers `OUTCOME_UNKNOWN`, no second batch                           |
| A server build without the handler                   | `UNSUPPORTED_COMMAND`; the snapshot has no `character.itemAttribute` group, the app hides the action     |
| `deadline` passes after the host acted               | The real outcome, late; never `COMMAND_EXPIRED`                                                          |

## Technical design

### Wire shape

Plain Java 8 command, result and value classes with builders, `equals`, `hashCode`, `toString`, as
`EnchantItemCommand`. Both commands join the owner-verification lists of [`catalog.md`](catalog.md) › Owner
verification. `ItemDbDto` (`kafka.sync.db.item`) is the item row db-sync publishes; its `attributes`
(`Map<Attribute, Integer>`, element to power) carries the new power.

```json
{
  "characterId": 268481234,
  "itemId": 268512001,
  "itemTemplateId": 81,
  "stoneItemId": 268512090,
  "stoneItemTemplateId": 9546,
  "count": 10,
  "ownerVerified": false,
  "deadline": "2026-12-12T12:00:30Z",
  "idempotencyKey": "0b6f4a8e-2c1d-5e3f-8a90-1d2e3f4a5b6c",
  "initiator": { "source": "user", "userId": "…" }
}
```

A result: `{"attribute": "FIRE", "previousPower": 150, "power": 175, "successCount": 5, "failCount": 2,
"stopReason": "LIMIT_REACHED", "received": [], "items": [ … ], "deletedItemIds": [], "observedAt": "…"}`.

### Embedded host semantics (summary)

Order: wire validation → `COMMAND_EXPIRED` → receipt replay (R11) → `FEATURE_DISABLED` → the turn among the player's
packets, or the load without placing in the world (`CHARACTER_ONLINE`, `CHARACTER_BUSY`,
`CHARACTER_BANNED`) → receipt replay again → trading or fishing (`CHARACTER_BUSY`) → under the inventory lock:
`ITEM_NOT_FOUND`, `MATERIAL_NOT_FOUND` → the fee
item check (`FEATURE_DISABLED`) and the attempts the fee covers, `INSUFFICIENT_FEE` for none (R16) → deadline again →
receipt claim → the scenario's packets, with the game's own refusals (`STONE_NOT_APPLICABLE`, `ACTIONS_DISABLED`,
`CHARACTER_BUSY`, and `ITEM_LOCKED` once the engine checks the item lock, R15) and the comparison
of the stones after one (R10) → the fee of the attempts made → store of a character out of the game, the item rows,
receipt result, `requestNow` of the touched items and the character.

### Fit for HighFive and Essence

- Both lines insert attributes with stones of the same kinds into weapons (one attribute) and armor (the opposite
  attribute, up to the build's count), with per-grade caps per stone type; the `_SUPER` stone kinds of later builds are
  values of the same list.
- Essence's client request carries a count and answers success and failure counts; an older client request runs one
  attempt. The wire is the batch in both cases (R9, R12): the host or the headless profile loops where the protocol
  does not.
- Ids are the host's instance and template ids; nothing of an engine's stone table is on the wire beyond the registry.

### `value` → `power` (owner, 2026-12-12, Q5)

The owner chose `power` as the one word for attribute power, matching `maxPower` of the settings. The adapter's wire
already carries no `value`: item attributes are `Map<Attribute, Integer>` (element to power) on `ItemDbDto` and
`ItemSnapshot`, and the settings use `maxPower`. So no adapter DTO changes for Q5; the renames are the platform's: the REST
`attributes[].type` / `value` → `attribute` / `power` in this delivery (`nx-gameservers/docs/specs/102-item-enchant-attribute.md`,
breaking, with its api changelog), the `gs.item_attributes` columns in the table-move migration of
`l2nx/nx-gameservers#308` (owner, 2026-12-12, Q11).

## Threat model

The commands cross the same trust boundary as enchant: a player-initiated action on the game world, executed by the
host on the player's behalf.

- **Attacker:** the player, or a script with the player's own platform token. It controls every request field (ids,
  `count`, `requestId`), timing (parallel requests, retries) and rate.
- **What holds:** the platform authorizes the owner (owned characters only) and limits the rate; the consumer requires
  a user initiator; the host checks every named instance belongs to the character; checks and the batch run under one
  lock (R10); the packets are built by the scenario from the checked fields; every rule, roll and cap is the game's
  (R9); a retry never runs a second batch (R11); bans hold (R14); the device-bound lock, once an engine checks it here,
  opens only with fresh owner verification (R15). A large `count` buys nothing the client cannot: the batch stops at the
  cap and at the stones held.
- **Headless risk:** a packet on a stale mirror could make the game server punish the account; the mirror gate refuses
  first (R12).
- **Out of scope:** another local OS account, local admin, malware under the player's account, a compromised signing
  key, a captured platform or host node.
- **Baseline:** the game client's own attribute window: same handlers, same packet rate limit, same outcome.

## Rollout

Order: api minor release (both commands, results, `model/` types, `EnchantItemAttributeRefusal`,
`ItemAttributeSettings` / `ItemAttributeRules` and the keys in the catalog, the attribute stone registry entity and
provider, and the breaking changes below) with core (the key catalog, the reference
file, the settings publisher) and gd-sync (the `attributestone` descriptor); nx-gamedata (registry consumer, the
legacy read of `SCROLL_ENCHANT_ATTR`); nx-gameservers (endpoints, the reply's item write, the `power` rename);
the embedded host (handlers, the registry and item-template providers, the key turned on per server); nx-pulse per
client profile in stage 004. An older host answers `UNSUPPORTED_COMMAND` and publishes no `character.itemAttribute`
group.

Client packets, in the game and out of it (owner, 2026-12-19): the wire is unchanged, no api release; the note is in
[`enchant-item.md`](enchant-item.md) › Rollout.

Breaking changes in the same api release, each without a deprecated copy (root `CLAUDE.md` › Breaking wire changes):

- **Source and binary, wire unchanged:** `AttributeItemType` renamed `AttributeStoneType` (values unchanged), its glossary
  name `attribute-stone-type`; `ReceivedItem` moved from `kafka.commands.item.enchant.model` to `domain.item`. Hosts and
  the platform fix imports when they bump the api; nothing to straddle.
- **Wire:** two `EtcItemType` constants renamed, the old ones removed:
  `SCROLL_ENCHANT_ATTR` → `ATTRIBUTE_STONE` (registry-decided, the rest fall back to `NONE`,
  [`../030-gamedata-sync/attribute-stone-contract.md`](../030-gamedata-sync/attribute-stone-contract.md) §4) and
  `CHANGE_ATTR` → `ATTRIBUTE_CHANGE_ITEM` (value rename only). The practice of the enchant subtypes
  ([`../027-etctype-consumable-market-signals.md`](../027-etctype-consumable-market-signals.md),
  [`../030-gamedata-sync/enchant-contract.md`](../030-gamedata-sync/enchant-contract.md) §6) applies: the host carries
  no straddle, it switches in one release and from then on sends only `ATTRIBUTE_STONE` / `ATTRIBUTE_CHANGE_ITEM`. The
  straddle is the platform's: until every game server of every tenant runs a host on the new adapter, the gd consumer
  and its readers (the market categories included) read the old tokens with their own legacy mapping in the consumer
  slice, marked `TODO: drop once ...`, until the gate [l2nx/nx-gamedata#89](https://github.com/l2nx/nx-gamedata/issues/89).
  Stored `etc_item_type` values with the old tokens get no data migration: the next gd snapshot of each host rewrites
  them.

### Delivery items in this repo

- api: the classes of R1, `ItemAttributeSettings` / `ItemAttributeRules`, the registry DTO and provider, the renames
  above; `nx-gs-adapter-api/CLAUDE.md` package map.
- core: the four keys of R13 in the app settings catalog, the reference file `l2nx-app.properties` (the
  `AppSettingsFileTest` gate), the `character.itemAttribute` group in the settings publisher.
- gd-sync: the `attributestone` descriptor.
- Docs: the key rows in the catalog table of [`038`](../038-app-offline-sessions.md#app-settings-file) and in
  `docs/public/{en,ru}/configuration.md`; the migration note (renames, removed tokens, the gate) in
  `docs/public/{en,ru}/migration.md`; both commands in the owner-verification list of [`catalog.md`](catalog.md#owner-verification).

## Decisions

- **One batch command with `count`** (owner, 2026-12-12, A1): the client's own request runs a batch and stops at the
  cap; the app's "×1 / several / all" are values of `count`. Deliberate difference from enchant (one command, one
  attempt). Rejected: one attempt per command (N round trips for what the client does in one); an `expectedPower` field
  (a stale view does no harm here, and it would refuse a valid batch after a replica lag).
- **Name `ENCHANT_ITEM_ATTRIBUTE` / `EnchantItemAttributeCommand`** (owner, 2026-12-12, Q4): the client lexicon
  (`RequestExEnchantItemAttribute`, `ExAttributeEnchantResult`), the pair of `EnchantItemCommand`. Rejected:
  `INSERT_ITEM_ATTRIBUTE` (no such word in the protocol).
- **The client's packets, in the game and out of it, an unknown outcome after a failure** (owner, 2026-12-19): the
  decisions of enchant with their reasons ([`enchant-item.md`](enchant-item.md) › Decisions). Was: one engine service
  for the packet and the command, a character out of the game only, a receipt with a pre-state and a resolver (A2).
- **Applicability, caps and chance from the engine: `CheckEnchantItemAttributeCommand` with a flat `entries` list**
  (A3): one shape answers "what does this stone fit", "which stones fit this item" and "this pair". Rejected: platform
  filters from the registry or from `gamesettings.attribute.limits` (a copy of the engine rule: hero items, the
  minimum item grade, custom stone tables and the opposite element would drift).
- **Fee per attempt made, charged after the batch; partial cover runs what it covers** (A4; owner, 2026-12-19): the fee
  is the price of an attempt, as for enchant. Was: charged right before each stone. Rejected: taking the fee of the
  whole batch first and giving the rest back (a failed refund takes the player's money), refusing the whole batch when
  the fee does not cover `count` (the player would have to guess the number), and a fee per batch (one fee for one or a
  hundred attempts).
- **One `STONE_NOT_APPLICABLE` for everything the engine's check refuses, the cap included** (A7, as enchant's
  `SCROLL_NOT_APPLICABLE`). Rejected: `LIMIT_REACHED` as a refusal next to it (logic beside the engine's).
- **No `ITEM_CHANGED`** (A7): there is no expected field to change; a template mismatch is `ITEM_NOT_FOUND`, as
  `MATERIAL_NOT_FOUND` for the stone.
- **`AttributeEnchantStopReason` with `INSUFFICIENT_FEE` as a stop** (owner, 2026-12-12, Q7): one token for "fee not
  enough" across the platform; the enum is its own, since no second batch command exists yet. Rejected: a shared
  `BatchStopReason`.
- **The stone type reuses the settings vocabulary, renamed `AttributeStoneType`, all seven values** (owner, 2026-12-12,
  Q6, Q8): the registry, the check's caps and `gamesettings.attribute.limits` speak of the same tiers. Rejected: a
  second enum for the same list; dropping `STONE_SUPER` / `CRYSTAL_SUPER` (breaking for the settings, and kinds of
  later builds).
- **`ITEM_LOCKED` kept with the lazy owner verification** (owner, 2026-12-12, Q9): the engines do not check the lock
  here yet, and the day one does the feature works without a contract change. Rejected: dropping the token; an
  engine-side lock check in this delivery.
- **`LIMIT_REACHED` only when the cap cut the batch short** (owner, 2026-12-19, R4): the packets do not tell that the
  last asked attempt or the last stone met the cap, and a host that computed the cap would bring a game rule back. Was:
  `LIMIT_REACHED` first whenever it held (owner, 2026-12-12, Q12).
- **`CHANGE_ATTR` renamed `ATTRIBUTE_CHANGE_ITEM` in the same release** (owner, 2026-12-12): the glossary rule that a
  touched closed list is canonized value by value; one breaking window for both attribute subtypes. Rejected: a second
  breaking release later.
- **`power` as the one word** (owner, 2026-12-12, Q5): the adapter needs no change (above); the platform renames.
- **`ReceivedItem` moves to `domain.item`** (this spec, by the package rule of
  [`../034-api-package-layout.md`](../034-api-package-layout.md)): two command families share it. Rejected: an import
  of `item.enchant.model` from `item.attribute`.
- **`attribute` in the result and the entry is the one that lands on the item** (A3): the engine says it, so the
  platform never applies the opposite-pair rule itself.

## Out of scope

- Life stone insert and re-roll (`l2nx/nx-gameservers#309`), attribute removal, attribute change items
  (`EtcItemType.ATTRIBUTE_CHANGE_ITEM`: renamed only).
- nx-pulse execution: its onboarding stage 004, with enchant; the contract notes of R12 are its input.
- The `gs_items` → `gs.items` table move (`l2nx/nx-gameservers#308`): the platform's, shipped first.
- Platform screens (`nx-miniapp-web#78`) and permissions.

## Open questions

None.

## Links

- [`spec.md`](spec.md), [`catalog.md`](catalog.md), [`enchant-item.md`](enchant-item.md),
  [`offline-fishing.md`](offline-fishing.md)
- [`../038-app-offline-sessions.md`](../038-app-offline-sessions.md), [`../040-command-receipts.md`](../040-command-receipts.md),
  [`../041-settings-sync.md`](../041-settings-sync.md),
  [`../030-gamedata-sync/attribute-stone-contract.md`](../030-gamedata-sync/attribute-stone-contract.md)
- `nx-gameservers/docs/specs/102-item-enchant-attribute.md`, the reference host's own attribute enchant doc,
  `nx-gamedata/docs/specs/035-attribute-stone-registry.md`, `nx-pulse/docs/specs/001-headless-sessions/`
