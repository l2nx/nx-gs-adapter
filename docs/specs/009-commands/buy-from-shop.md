# Commands - buy from shop

> Owner: @n1rmataqq. Issue: [l2nx/nx-gamedata#13](https://github.com/l2nx/nx-gamedata/issues/13), epic
> [l2nx/nx-platform#124](https://github.com/l2nx/nx-platform/issues/124). Design approved 2026-12-14.
>
> Contract only: the api release of the shop catalog ships these types; no host executes the command yet (it answers
> `UNSUPPORTED_COMMAND`). The embedded host's handler, the platform endpoint, its sale rule and the app screen are the
> next delivery of the epic.
>
> Counterparts: `nx-gamedata/openspec/specs/shops/spec.md` (the catalog the app shows),
> [`../030-gamedata-sync/shop-contract.md`](../030-gamedata-sync/shop-contract.md) (the `shop` entity and the shared
> `domain.shop` types), `nx-pulse/docs/specs/001-headless-sessions/` (the headless executor).
>
> Related: [`spec.md`](spec.md) (rail: `OwnerVerified`, `initiator`, `COMMAND_EXPIRED`, `UNSUPPORTED_COMMAND`, R29
> bans), [`guide.md`](guide.md) (fee naming), [`enchant-item.md`](enchant-item.md) (embedded vs headless refusal
> pattern), [`../040-command-receipts.md`](../040-command-receipts.md), [`../038-app-offline-sessions.md`](../038-app-offline-sessions.md).

## Summary

`BuyFromShopCommand` buys `count` times one entry of a shop of the game for a character, from the app. The command
names the entry by the shop's `type`, its `id` and the entry's protocol `entryId` from the gd-sync catalog, and carries
the ingredients the app showed: when the host's live entry asks for something else, the purchase is refused with
`PRICE_CHANGED` and nothing moves. The host charges the ingredients, every tax the game itself takes on the purchase
(`gameFee`), the platform's fee on top (`appFee`, a percent of the adena part of the price, burned) and puts the
products into the inventory; the result lists what was paid, both fees and what was received. Stock and per-character, per-clan and per-account limits are the engine's and are checked by the host.

An embedded host buys for a character out of the game, under its offline lock, with no NPC and no distance check (R6).
A headless host buys in the character's headless session through the game protocol, opening the shop the way the
client does (R7). Every refusal comes before anything is spent; a retry with the same `idempotencyKey` never buys twice.

```mermaid
sequenceDiagram
    participant P as platform
    participant H as host
    P->>H: BuyFromShopCommand (characterId, shop, entryId, count, expectedIngredients, acceptedGameFee, acceptedAppFee)
    H-->>P: paid, gameFee, appFee, received
```

```mermaid
flowchart TB
    cmd["BuyFromShopCommand"] --> gates{"deadline, receipt, character state, bans"}
    gates -->|refused| problem["CommandProblem + reason, nothing spent"]
    gates -->|passed| checks{"shop, entry, ingredients as expected, stock, limits, fee, inventory, under one lock"}
    checks -->|refused| problem
    checks -->|passed| buy["charge ingredients, gameFee and appFee, give products, count stock and limits"]
    buy --> result["BuyFromShopResult, recorded in the receipt"]
```

## Requirements

**Must:**

- R1. `BuyFromShopCommand` ships as an `NxCommand` in package `api.kafka.commands.shop`, routed by its simple name,
  with result `BuyFromShopResult` and refusal `BuyFromShopRefusal` (extension keys `REASON`, `APP_FEE = "appFee"` and `GAME_FEE = "gameFee"`,
  whose value is the whole `Fee`, by the fee canon of [`guide.md`](guide.md)). `PaidLine`, `ReceivedLine` and `ShopPurchaseRefusalReason` sit in its `model/`.
  `ShopType` and `ShopIngredient` are the shared types of `domain.shop`; `Fee` is the shared fee type `domain.fee.Fee`. The
  command implements `OwnerVerified` and is owner-scoped ([`spec.md`](spec.md) R28, R30).
- R2. Payload. The protection, dedup and idempotency fields are the canonical ones of every command that changes the
  game world ([`offline-fishing.md`](offline-fishing.md) R2):

  | Field                 | Type                   | Required | Notes                                                                                                 |
  | --------------------- | ---------------------- | -------- | ----------------------------------------------------------------------------------------------------- |
  | `characterId`         | `long`                 | yes      | The buyer                                                                                             |
  | `shopType`            | `ShopType`             | yes      |                                                                                                       |
  | `shopId`              | `int`                  | yes      | `Shop.id` of the catalog, `>= 1`                                                                      |
  | `entryId`             | `long`                 | yes      | `ShopEntry.entryId` of the catalog, `>= 0` (a build may number entries from 0)                        |
  | `count`               | `long`                 | yes      | How many times the entry is bought, `>= 1`                                                            |
  | `expectedIngredients` | `List<ShopIngredient>` | yes      | The ingredients of one purchase as the app showed them; non-empty                                     |
  | `appFeePercent`       | `Integer`              | yes      | Platform fee in whole percent of the adena part of the price, `>= 0`; `0` = no fee                    |
  | `acceptedAppFee`      | `Fee`                  | no       | The fee the player agreed to; `null` when the app showed none. A higher fee is refused, never charged |
  | `acceptedGameFee`     | `Fee`                  | no       | The game tax the player agreed to; `null` when the app showed none. A higher tax is refused           |
  | `ownerVerified`       | `boolean`              | no       | absent reads as `false`                                                                               |
  | `deadline`            | `Instant`              | yes      | Checked only before the host acts                                                                     |
  | `idempotencyKey`      | `UUID`                 | yes      | Business identity of the purchase, stable across retries                                              |

  The constructor rejects a non-positive `characterId`, `shopId` or `count`, a negative `entryId`, an empty
  `expectedIngredients`, an ingredient outside the ranges of the catalog, a negative `appFeePercent` and
  a `null` `shopType`, `deadline`, `idempotencyKey` or `initiator`. Gson bypasses the constructor, so the host
  re-validates: `VALIDATION_FAILED` without a reason. The upper bound of `count` is a platform rule.

- R3. The fee is `ceilDiv(adenaTotal * appFeePercent, 100)` in adena, where `adenaTotal` is the adena part of the
  price of all `count` purchases; an entry paid without adena carries no fee. It is charged with the ingredients and
  credited to nobody. A fee above `acceptedAppFee` (or any fee when it is `null`) is refused with `INSUFFICIENT_FEE`.
- R3a. Every tax the game takes on the same purchase in its own window (the castle tax of a `taxed` shop included) is
  taken from the app as well, at the rate in force at execution, and credited where the game credits it. It is
  `gameFee`, never part of `paid` or `appFee`; `adenaTotal` of R3 is the price without it, the app fee comes on top. A
  tax above `acceptedGameFee` (or any tax when it is `null`) is refused with `GAME_FEE_REQUIRED`.
- R4. `BuyFromShopResult`:

  | Field      | Type                 | Notes                                                                                     |
  | ---------- | -------------------- | ----------------------------------------------------------------------------------------- |
  | `paid`     | `List<PaidLine>`     | Everything taken for the ingredients, `gameFee` and `appFee` excluded; may be empty      |
  | `gameFee`  | `Fee`                | Every tax the game charged (R3a); `null` when none                                        |
  | `appFee`   | `Fee`                | The fee charged; `null` when none                                                         |
  | `received` | `List<ReceivedLine>` | The items put into the inventory; a product with a chance appears only when it was rolled |

  `PaidLine`: `item` (`ItemSnapshot`, `null` for points), `pointsType` (`PointsType`, `null` for an item), `count`
  (`long`). `ReceivedLine`: `item` (`ItemSnapshot`), `count` (`long`). The item rows themselves reach the platform
  through db-sync as usual.

- R5. `ShopPurchaseRefusalReason`, sent in `REASON`; the HTTP-like status of the rail with it:

  | Reason                                                                                  | Status              | When                                                                                                   |
  | --------------------------------------------------------------------------------------- | ------------------- | ------------------------------------------------------------------------------------------------------ |
  | `CHARACTER_ONLINE`                                                                      | `INVALID_STATE`     | embedded host: the character is in the game                                                            |
  | `RECENTLY_LOGGED_OUT`, `LOGIN_IN_PROGRESS`, `CHARACTER_IN_APP_SESSION`                  | `INVALID_STATE`     | embedded host: the offline gates of [`../038-app-offline-sessions.md`](../038-app-offline-sessions.md) |
  | `NO_HEADLESS_SESSION`, `STORE_OR_TRADE_OPEN`, `ACTIONS_DISABLED`                        | `INVALID_STATE`     | headless host: no session for the character, or the client cannot open the shop now                    |
  | `SHOP_NOT_FOUND`, `ENTRY_NOT_FOUND`                                                     | `NOT_FOUND`         | no such shop or entry on the host                                                                      |
  | `PRICE_CHANGED`                                                                         | `INVALID_STATE`     | the live ingredients differ from `expectedIngredients`                                                 |
  | `INSUFFICIENT_FEE`                                                                      | `INVALID_STATE`     | R3; the required fee under `appFee`                                                                    |
  | `GAME_FEE_REQUIRED`                                                                     | `INVALID_STATE`     | R3a; the required tax under `gameFee`                                                                  |
  | `NOT_ENOUGH_ADENA`, `NOT_ENOUGH_ITEMS`                                                  | `INVALID_STATE`     | the character cannot pay                                                                               |
  | `STOCK_EXHAUSTED`, `LIMIT_REACHED`                                                      | `INVALID_STATE`     | the engine's stock or a limit of the entry                                                             |
  | `INVENTORY_FULL`, `STACK_LIMIT`                                                         | `INVALID_STATE`     | the products do not fit; weight is not checked (the game lets it overflow)                             |
  | `COUNT_TOO_LARGE`                                                                       | `VALIDATION_FAILED` | the total overflows the engine's arithmetic                                                            |
  | `CHARACTER_BANNED`, `CHARACTER_JAILED`, `NEGATIVE_REPUTATION`, `TRANSACTIONS_FORBIDDEN` | `FORBIDDEN`         | the engine bars the character from buying                                                              |
  | `ITEM_LOCKED`                                                                           | `FORBIDDEN`         | a paid item is locked; relaxed only by `ownerVerified` as the rail allows                              |

- R6. Embedded host: only a character out of the game; the purchase runs under the offline character lock with the
  engine's own purchase rules (stock, limits), without loading the
  character into the world and without an NPC or distance check. All checks and the purchase happen under one lock.
- R7. Headless host: the purchase runs in the character's headless session through the game protocol: it opens the
  shop through one of its openers and buys `entryId` the way the client does; a shop with no opener the client can
  reach is refused `SHOP_NOT_FOUND`. `CHARACTER_ONLINE` and the offline gates do not apply.
- R8. A retry with the same `idempotencyKey` returns the recorded result and never buys again
  ([`../040-command-receipts.md`](../040-command-receipts.md)).

## Threat model

- **Attacker:** the player, or a script with the player's own platform token; controls every field, timing and rate.
- **What holds:** the platform authorizes the owner and limits the rate; the host checks the live entry against
  `expectedIngredients`, so a stale or forged price buys nothing; stock, limits and payment are the engine's; a retry
  never buys twice; the offline gates stop buying right after leaving a hunting spot.
- **Out of scope:** another local OS account, local admin, malware under the player's account, a captured node.
- **Baseline:** the game's own shop window: the same engine purchase, without the walk to the NPC.

## Rollout

The api release of the shop catalog carries the command, its result, refusal and `model/` types and the `domain.shop`
types, after the api release that introduces `Fee`. Hosts answer `UNSUPPORTED_COMMAND` until their handler ships.

## Decisions

- **Address by `(shopType, shopId, entryId)`**, the protocol ids, so a headless host can execute it.
- **Optimistic check by `expectedIngredients`**, not by a version of the catalog: the platform's catalog may lag the
  host, and the ingredients are what the player agreed to pay.
- **Fee only on the adena part** (owner, 2026-12-14): an entry paid in other items or points pays none.
- **Game taxes as in the game, app fee on top** (owner, 2026-12-14): a purchase from the app costs what the game window
  would, plus the app fee; the app channel is never tax-exempt. The tax is reported as `gameFee` by the fee canon.
- **Delivery into the inventory**, not by mail (owner, 2026-12-14): refused when it does not fit.
- **Offline characters only on an embedded host** (owner, 2026-12-14): an online player uses the game's own window.
- **No "sold in the app" flag in the catalog or the command**: which shops the app sells is a platform rule.

## Out of scope

- Selling to an NPC shop.
- Item Mall purchases.
