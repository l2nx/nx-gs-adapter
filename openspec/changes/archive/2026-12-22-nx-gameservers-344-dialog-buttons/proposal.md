# Buttons of a shop dialog with their type

Issue: [l2nx/nx-gameservers#344](https://github.com/l2nx/nx-gameservers/issues/344)

## Why

Main change: `nx-gameservers` change `nx-gameservers-344-dialog-buttons`. An app that shows a dialog cannot tell a button
that opens a shop from one the host refuses: 415 of the 712 buttons of the bohpts merchants are refused from the app.

## What Changes

- `HtmlDialog.buttons`: every button and link of the html with its `click`, `label` and nullable `type`
  (`HtmlDialogButton.Type`: `HTML_DIALOG`, `SHOP`, `NOT_ALLOWED`).
- `OpenShopScenario` and `BuyFromShopScenario` take one function from a bypass to its type instead of a predicate.
- The percent of the purchase fee takes one decimal digit (2.5): `PercentFeeRules`, `PercentFeeSettings`, the key
  `app.character.shop.buy-fee.percent`.

## Impact

- Breaks the source of code that builds `HtmlDialog` or the two scenarios; no host in production answers `OpenShopCommand`
  yet. Modules: `nx-gs-adapter-api`, `nx-gs-adapter-core`, `l2-protocol-game-scenario`, `l2-protocol-game-p557-mapper`.
- A headless client answers `null` for every type: it sees only keys of the server.

## Out of scope

- An own form of the page in place of the html: its text, icons and layout stay in the html.
- The id of the shop behind a button: `OpenShopResult` names it once the shop is open.
