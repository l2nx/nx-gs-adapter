# App shops through client packets

Issue: [l2nx/nx-gs-adapter#92](https://github.com/l2nx/nx-gs-adapter/issues/92), epic
[l2nx/nx-platform#124](https://github.com/l2nx/nx-platform/issues/124). Design approved by the owner 2026-12-21.

## Why

Main change: `nx-gameservers` change `nx-platform-124-app-shops`. A player of the app buys in the game's shops (NPC
merchants, multisells behind an NPC dialog, Community Board shops) the way the PC client does: the host opens the
same html dialogs, follows the same clicks and sends the same purchase packets, so every rule of the game (who may
open which page, taxes, stock, limits) stays the game's. Every client of the platform needs one way to read an html
dialog and to click through it: the embedded host now, a headless client later.

## What Changes

- New capability `html-dialogs`: module `l2-protocol-game-html` (`protocols/game/html`) with `L2Html` on jsoup. It holds
  the client's html dialect, one click numbering rule, the rewrite of bypass actions into `data-click` ids and the
  dialect's sanitizing allowlist for the platform.
- New capability `shop-commands`, migrated from `docs/specs/009-commands/buy-from-shop.md` and rewritten:
  `OpenShopCommand` (read: play a click path from an opener, answer the html dialog or the shop the last click opened)
  and `BuyFromShopCommand` (play the path, check the entry against what the player saw, buy). The shop is addressed by
  the path the player clicked, not by catalog ids; online and offline characters both, by the host's rules.
- `command-scenarios`: `OpenShopScenario` and `BuyFromShopScenario` in `l2-protocol-game-p557-mapper`.
- App settings: `app.character.shop.enabled`, `.npc-allowlist`, `.community-board.enabled` and the percent fee
  `app.character.shop.buy-fee.{enabled, percent, item-template-ids}`; snapshot group `character.shop`.
- **BREAKING** `BuyFromShopCommand` loses `appFeePercent`, `acceptedAppFee`, `acceptedGameFee` and gains `opener` and
  `path`; `BuyFromShopResult` loses `gameFee`; `ShopPurchaseRefusalReason` becomes `ShopRefusalReason`. No host runs
  the old command, no platform sends it.

## Impact

- **Code:** `nx-gs-adapter-api` (`kafka.commands.shop`, settings), `nx-gs-adapter-core` (settings catalog and
  snapshot), `protocols/game/html` (new), `protocols/game/scenario` (outcomes), `protocols/game/p557` (packets of the
  board, the NPC dialog, multisell and buy list; the two scenarios).
- **Dependency:** jsoup in `l2-protocol-game-html` only; adapter modules and the Java 8 modules do not get it.
- **Release:** `api/`, `core/`, `protocols/`; migration guide section for the breaking command change.
- **Other repos:** the bohpts-core host and nx-gameservers (main change), nx-pulse later
  ([l2nx/nx-pulse#52](https://github.com/l2nx/nx-pulse/issues/52)).

## Out of scope

- A general click on a dialog (a buffer, a teleport, a service): its answer may be no dialog at all or come later;
  designed with quests.
- Client strings inside a dialog (`<fstring>`, `&$N;`): no shop page uses them; resolved with quests (l2nx/nx-gamedata#96).
- Selling to an NPC, several buy list items per command, the Item Mall.
- A headless client's scenario wiring: nx-pulse takes every new app command in one pass later.
