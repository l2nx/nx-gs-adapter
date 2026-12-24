# app/shop-command Specification

## Purpose

Commands with which a player of the app opens the game's shops and buys in them the way the PC client does: from an
opener (an NPC dialog or the Community Board) through the clicks the player made to the shop the last click opens, then
the purchase of one entry. The game's handlers decide every rule of the shop; the host decides which openers and
clicks the app may use; the command checks that the player buys what they saw. Migrated from
`docs/specs/009-commands/buy-from-shop.md`, whose catalog-addressed, offline-only contract no host ever ran.

```mermaid
flowchart TB
    cmd["OpenShopCommand / BuyFromShopCommand"] --> gates{"deadline, receipt, settings, opener, character state"}
    gates -->|refused| problem["CommandProblem + ShopRefusalReason, nothing spent"]
    gates -->|passed| path["opener, then each click: number, label, inputs"]
    path -->|changed or not allowed| problem
    path -->|dialog| dialog["OpenShop: HtmlDialog"]
    path -->|shop| shop{"OpenShop: ShopSnapshot / BuyFromShop: entry as seen?"}
    shop -->|differs| problem
    shop -->|same| buy["purchase packet, fee after it"]
    buy --> result["BuyFromShopResult, in the receipt"]
```

Parent: `app/shop`

## Requirements

### Requirement: Two commands of the shop family

`OpenShopCommand` (result `OpenShopResult`) and `BuyFromShopCommand` (result `BuyFromShopResult`, refusal
`BuyFromShopRefusal`) SHALL ship in `api.kafka.commands.shop`, routed by simple name, both `OwnerVerified` and
owner-scoped.

#### Scenario: Routing

- **WHEN** a host registers the shop family
- **THEN** both commands reach it by their simple names and answer with their own result types

### Requirement: What both commands carry

Both commands SHALL carry `characterId`, `locale` (the app user's language; `null`: the server's default), `opener`
(`ShopOpenerType` `NPC` with `npcTemplateId`, or `COMMUNITY_BOARD`), `path` (at most 8 `ShopClick`: `click`, `label` or `null` for a button without text,
`values` by input name), `ownerVerified`, `deadline` and `initiator`.

#### Scenario: An NPC opener without its NPC

- **WHEN** `opener.type` is `NPC` and `npcTemplateId` is absent, or it is set for `COMMUNITY_BOARD`
- **THEN** the constructor rejects the command and a host answers `VALIDATION_FAILED`

#### Scenario: A path too long

- **WHEN** `path` holds more than 8 clicks
- **THEN** the command is rejected with `VALIDATION_FAILED`

### Requirement: What a purchase adds

`BuyFromShopCommand` SHALL add `shopType`, `shopId`, `entryId`, `amount` (at least 1), `expectedIngredients` (the
ingredients of one purchase as the app showed them, non-empty) and `idempotencyKey`.

#### Scenario: No expected ingredients

- **WHEN** `expectedIngredients` is empty
- **THEN** the command is rejected with `VALIDATION_FAILED`

### Requirement: The path is replayed from the opener

A host SHALL open the opener and play every click of `path` in order on the dialog it just received, through
`app/html-dialog`, on every command; no dialog, key or path is kept between commands.

#### Scenario: Same path twice

- **WHEN** the same `OpenShopCommand` comes twice
- **THEN** each one opens the opener again and plays the path again

#### Scenario: The page changed

- **WHEN** the clickable at `click` is missing, or its label differs from the click's `label`, a missing one included
- **THEN** the answer is `WINDOW_CHANGED` and no later click is sent

#### Scenario: A click leads nowhere

- **WHEN** no dialog and no shop answers a click before the scenario's wait ends
- **THEN** the answer is `WINDOW_CHANGED`

#### Scenario: An action of the client itself

- **WHEN** the clickable at `click` does not lead to the server, such as `link`
- **THEN** the answer is `ACTION_NOT_ALLOWED`

### Requirement: Open answers what the last click opened

`OpenShopResult` SHALL carry `type` `HTML_DIALOG` with `htmlDialog` (`opener`, `npcTemplateId` for an NPC, `locale`
the server actually served, `html` with `data-click` ids and no bypass keys, `buttons`), or `type` `SHOP` with `shop`
(`ShopSnapshot`: `shopType`, `shopId`, `taxRate` in percent, `entries` of `ShopEntrySnapshot`: `entryId`,
`ingredients` as `ShopIngredient`, `products` as `ShopProduct`, `stockCount` or `null` for unlimited).

#### Scenario: An empty path

- **WHEN** `path` is empty
- **THEN** the answer is the opener's own dialog

#### Scenario: A buy list

- **WHEN** the last click opens a buy list
- **THEN** each entry's `entryId` is the product's item template id and its single ingredient is adena at the price
  with the tax

#### Scenario: Points in a multisell

- **WHEN** an entry asks for or gives clan reputation or PC cafe points
- **THEN** that ingredient or product carries `pointsType` and no `itemTemplateId`

### Requirement: The player buys what they saw

`BuyFromShopCommand` SHALL be refused with `PRICE_CHANGED` before the purchase packet when the shop the path opens is
not `shopType` / `shopId`, has no `entryId`, or the entry's ingredients for one differ from `expectedIngredients`, line by line as the app
received them; only whether an ingredient is consumed is not compared.

#### Scenario: The price rose

- **WHEN** the live entry asks for more adena than `expectedIngredients`
- **THEN** the answer is `PRICE_CHANGED` and nothing is spent

#### Scenario: Lines that add up to the price

- **WHEN** `expectedIngredients` splits or repeats an ingredient, whatever the lines add up to
- **THEN** the answer is `PRICE_CHANGED`

#### Scenario: Another list

- **WHEN** the path opens a shop other than `shopId`
- **THEN** the answer is `PRICE_CHANGED`

### Requirement: A purchase answers what it took and gave

`BuyFromShopResult` SHALL carry `paid` (`PaidLine`: everything the purchase took for the ingredients, the game's tax
included, the app fee excluded), `appFee` (`List<Fee>`, empty when none) and `received` (`ReceivedLine`: the items put
into the inventory; a product with a chance appears only when it was rolled).

#### Scenario: A taxed merchant

- **WHEN** a castle tax applies to the purchase
- **THEN** the tax is part of `paid` and is credited by the game as in the game

### Requirement: The app fee is a percent of the price in named templates

With `app.character.shop.buy-fee.enabled`, the host SHALL charge after a successful purchase, for each item template of
`item-template-ids` the price contains, `ceil(price in that template × amount × percent / 100)` of that template, the
price counted with the tax; an entry with none of the templates pays none. The host checks before the purchase packet
that the character holds the price and the fee together, else `INSUFFICIENT_FEE`.

#### Scenario: Rounding up

- **WHEN** the percent is 1 and the price in adena is 50
- **THEN** the fee is 1 adena

#### Scenario: Paid in other items

- **WHEN** the entry asks for no template of the list
- **THEN** `appFee` is empty

#### Scenario: Enough for the price only

- **WHEN** the character holds the price in adena but not the price and the fee
- **THEN** the answer is `INSUFFICIENT_FEE` and nothing is spent

#### Scenario: A fractional percent

- **WHEN** the percent is 2.5 and the price in adena is 1000
- **THEN** the fee is 25 adena, and for a price of 1001 it is 26

### Requirement: A refusal means nothing was spent

Every refusal except `OUTCOME_UNKNOWN` MUST come before the purchase packet or be the game's own refusal of it. A retry
with the same `idempotencyKey` returns the recorded result and never buys again. No answer after the purchase packet is
`OUTCOME_UNKNOWN`, unless the host proves that nothing was taken and knows why the game was silent (a limit, the stock, a
character that cannot act): then it answers that reason.

#### Scenario: A retry

- **WHEN** a `BuyFromShopCommand` is repeated with the same `idempotencyKey` after it bought
- **THEN** the host answers the recorded result and sends no packet

#### Scenario: Silence after the purchase

- **WHEN** no reply comes to the purchase packet
- **THEN** the answer is `OUTCOME_UNKNOWN`

### Requirement: Refusal reason enum

Refusals SHALL carry a reason under `REASON` of the command's refusal from the closed enum `ShopRefusalReason`:
`FEATURE_DISABLED`, `NPC_NOT_ALLOWED`, `NPC_NOT_FOUND`, `TOO_FAR`, `CHARACTER_ONLINE`, `CHARACTER_BUSY`,
`ACTIONS_DISABLED`, `CHARACTER_BANNED`, `ACTION_NOT_ALLOWED`, `WINDOW_CHANGED`, `INPUT_REQUIRED`, `INPUT_INVALID`,
`PRICE_CHANGED`, `NOT_ENOUGH_ITEMS`, `INSUFFICIENT_FEE`, `STOCK_EXHAUSTED`, `LIMIT_REACHED`, `INVENTORY_FULL`,
`OUTCOME_UNKNOWN`.

#### Scenario: Inventory full

- **WHEN** the game refuses the purchase because the products do not fit
- **THEN** the answer is `INVENTORY_FULL` and nothing is spent

### Requirement: Refusal statuses

A refusal SHALL have the status `INVALID_STATE`, except `FORBIDDEN` for `NPC_NOT_ALLOWED`, `CHARACTER_BANNED` and
`ACTION_NOT_ALLOWED`, `NOT_FOUND` for `NPC_NOT_FOUND`, `VALIDATION_FAILED` for `INPUT_REQUIRED` and `INPUT_INVALID`, and
`INTERNAL_ERROR` for `OUTCOME_UNKNOWN`.

#### Scenario: A click the host does not allow

- **WHEN** the host refuses a click of the path
- **THEN** the status is `FORBIDDEN` with `ACTION_NOT_ALLOWED`

### Requirement: App settings keys

The app settings file SHALL carry `app.character.shop.enabled` (default `false`), `app.character.shop.npc-allowlist`
(NPC template ids, comma separated, default empty), `app.character.shop.community-board.enabled` (default `false`) and
`app.character.shop.buy-fee.enabled` (default `false`), `.percent` (0.1 to 100 in steps of 0.1) and `.item-template-ids`
(comma separated); `buy-fee.enabled = true` requires both values.

#### Scenario: Default file

- **WHEN** a server's file does not set the keys
- **THEN** both commands answer `FEATURE_DISABLED`

#### Scenario: A fee without its percent

- **WHEN** `buy-fee.enabled` is `true` and `percent` is empty
- **THEN** the file is invalid and the last valid one stays in force

### Requirement: Settings snapshot group

The snapshot SHALL carry the keys as the nullable group `character.shop` (`ShopSettings { enabled, communityBoard,
npcTemplateIds, buyFee }`, `buyFee` as `PercentFeeSettings { enabled, percent, itemTemplateIds }`, always present
inside the group). The host reads them as `ShopRules` on `CharacterRules.shop()`, `buyFee()` as `PercentFeeRules`.

#### Scenario: A host before the feature

- **WHEN** a host's adapter does not know the group
- **THEN** the snapshot has no `character.shop` and the app offers no shop

### Requirement: A dialog tells what its buttons open

`HtmlDialog.buttons` SHALL list every clickable of the html (`app/html-dialog`) in document order as `HtmlDialogButton`: `click`
and `label`, which go into a `ShopClick` as they are, and `type`: `HTML_DIALOG`, `SHOP`, `NOT_ALLOWED`, or `null` when it is
unknown before the click. The host MUST decide the type and the refusal of a click by one rule: a click is refused with
`ACTION_NOT_ALLOWED` exactly when its type is `NOT_ALLOWED`.

#### Scenario: A merchant's page

- **WHEN** a page has a link to a buy list, a link to its next page and a link to quests the host does not allow
- **THEN** their types are `SHOP`, `HTML_DIALOG` and `NOT_ALLOWED`

#### Scenario: A button with inputs

- **WHEN** the bypass of a button carries inputs
- **THEN** its type is judged on the bypass before they are filled, its click on the filled one

#### Scenario: A headless client

- **WHEN** the runner sees only keys of the server in place of actions
- **THEN** the types of these buttons are `null` and their clicks are sent

#### Scenario: An action of the client itself

- **WHEN** the action of a link is not a bypass
- **THEN** its type is `NOT_ALLOWED`

## Decisions

- **Clicks, not shop ids.** The command carries the clicks the player made from an opener; the host plays them from the
  opener every time. Shops gated by the page a player sees (a guild page, a page behind a condition) stay gated, the
  tax and the list come from the game's own handlers, and nothing about a build's pages lives in the adapter.
  Rejected: opening a list by its id, which skips the dialog and its conditions; a catalog of paths, which drifts on
  every html edit of a server.
- **One language per answer.** The command carries the app user's locale; the dialog carries the language the server
  actually served. A path is bound to its language: its labels are that language's.
- **One shop form.** A buy list is a shop whose entry id is the product's item template and whose single ingredient is
  adena at the price with tax, as in the `shop` catalog. Rejected: two result forms.
- **A button tells its type, by the rule that refuses clicks.** One function of the host maps a bypass to `HTML_DIALOG`, `SHOP`,
  `NOT_ALLOWED` or `null`; `null` is "unknown before the click", as for a headless client that sees only keys, and its click
  is sent. Rejected: a predicate for clicks next to a function for types, two rules that drift; naming actions such as a
  quest, which belong to a build.
- **The percent of the fee has one decimal digit** (owner, 2026-12-22; whole percent before, the fee became 2.5%). A host
  counts in tenths of a percent, so no rounding error of `double` reaches an amount.
- **The fee follows the other app fees.** The host reads it from the settings, no field of consent on the command; the
  percent fee is a second kind next to the fixed `FeeSettings`. The game's own tax is taken by the game's handler and
  is part of `paid`: there is no separate game fee. Rejected: fields of consent to a fee on the command.
- **Which clicks a host allows is the host's rule.** A host that loads a character only for the command may refuse
  clicks whose effect would not survive the unload; the adapter carries the refusal `ACTION_NOT_ALLOWED`, never a list
  of bypass prefixes, which belong to a build.

## Refusals in detail

| Reason                             | Status              | When                                                         |
| ---------------------------------- | ------------------- | ------------------------------------------------------------ |
| `FEATURE_DISABLED`                 | `INVALID_STATE`     | shops off, or the Community Board opener off                 |
| `NPC_NOT_ALLOWED`                  | `FORBIDDEN`         | the NPC is not in the host's allowlist                       |
| `NPC_NOT_FOUND`                    | `NOT_FOUND`         | no live NPC of the template to talk to                       |
| `TOO_FAR`                          | `INVALID_STATE`     | a character in the game is not next to the NPC               |
| `CHARACTER_ONLINE`                 | `INVALID_STATE`     | in the game with a client whose packets the host cannot play |
| `CHARACTER_BUSY`                   | `INVALID_STATE`     | a store, a trade, fishing, another command                   |
| `ACTIONS_DISABLED`                 | `INVALID_STATE`     | the character cannot act (dead, stunned)                     |
| `CHARACTER_BANNED`                 | `FORBIDDEN`         |                                                              |
| `ACTION_NOT_ALLOWED`               | `FORBIDDEN`         | the host does not allow that click from the app              |
| `WINDOW_CHANGED`                   | `INVALID_STATE`     | the path no longer matches the server's dialogs              |
| `INPUT_REQUIRED`, `INPUT_INVALID`  | `VALIDATION_FAILED` | inputs of a click (`app/html-dialog`)                           |
| `PRICE_CHANGED`                    | `INVALID_STATE`     | the shop or the entry differs from what the player saw       |
| `NOT_ENOUGH_ITEMS`                 | `INVALID_STATE`     | the character cannot pay the price                           |
| `INSUFFICIENT_FEE`                 | `INVALID_STATE`     | the price and the app fee together are not there             |
| `STOCK_EXHAUSTED`, `LIMIT_REACHED` | `INVALID_STATE`     | the shop's stock or a limit of the entry                     |
| `INVENTORY_FULL`                   | `INVALID_STATE`     | the products do not fit                                      |
| `OUTCOME_UNKNOWN`                  | `INTERNAL_ERROR`    | the purchase may have happened, its outcome is unknown       |

## Out of scope

- A general click on a dialog (a buffer, a teleport, a service): its answer may be no dialog at all or come later; designed
  with quests.
- Selling to an NPC, several buy list items per command, the Item Mall.
- A headless client's wiring of the scenarios: l2nx/nx-pulse#52.

## Threat model

- **Attacker:** the player, or a script with the player's platform token; controls every field, the path, the inputs
  and the rate.
- **What holds:** the game's handlers run every rule of the dialog and the shop, as for the PC client; a forged path
  only reaches what a client could click; the host refuses clicks it does not allow before sending them; inputs are
  checked as the client checks them; the entry is checked against what the player saw, so a stale price buys nothing;
  a retry never buys twice. A dialog is untrusted html (it can show other players' names and titles) and is cleaned
  with the dialect's allowlist before any app shows it.
- **Out of scope:** another local OS account, local admin, malware under the player's account, a captured node.
- **Baseline:** the game's own dialogs and shop windows, without the walk to the NPC.
