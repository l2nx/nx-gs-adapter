## ADDED Requirements

### Requirement: A dialog tells what its buttons open

`HtmlDialog.buttons` SHALL list every clickable of the html (`html-dialogs`) in document order as `HtmlDialogButton`: `click`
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

## MODIFIED Requirements

### Requirement: The path is replayed from the opener

A host SHALL open the opener and play every click of `path` in order on the dialog it just received, through
`html-dialogs`, on every command; no dialog, key or path is kept between commands.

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
