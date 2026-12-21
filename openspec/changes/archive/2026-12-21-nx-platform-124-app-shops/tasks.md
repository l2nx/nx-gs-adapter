## 1. html dialogs

- [x] 1.1 Module `l2-protocol-game-html` (`protocols/game/html`, `settings.gradle.kts`, version catalog entry `jsoup`): `L2Html` with the client's `TagSet`, `parse`, `clickables()`, `bypassOf(clickable, values)` with `INPUT_REQUIRED` / `INPUT_INVALID`, `withClickIds()`, `SAFELIST`; tests on real dialog pages kept as fixtures (a board shop page with unclosed buttons and icons, an NPC dialog, a page with `edit` and `combobox`, a page with a player's title holding markup)

## 2. Wire

- [x] 2.1 `api.kafka.commands.shop`: `OpenShopCommand`, `OpenShopResult` (`HtmlDialog`, `ShopSnapshot`, `ShopEntrySnapshot`), `BuyFromShopCommand` rewritten (`opener`, `path`, `locale`; no `appFeePercent`, `acceptedAppFee`, `acceptedGameFee`), `BuyFromShopResult` (`paid`, `appFee` as `List<Fee>`, `received`; no `gameFee`), `ShopClick`, `ShopRefusalReason` replacing `ShopPurchaseRefusalReason`; constructor validation and Gson round-trip tests
- [x] 2.2 Settings: `ShopSettings`, `PercentFeeSettings` in the snapshot (`character.shop`), `ShopRules` / `PercentFeeRules` on `CharacterRules.shop()`; keys `app.character.shop.*` in the catalog of `core.appsettings` and the reference `l2nx-app.properties`; tests of the default file, a fee without its percent, the snapshot group

## 3. Scenarios

- [x] 3.1 p557 packets the scenarios need and do not have yet: board home and board page, NPC dialog, bypass, multisell list (pages) and choose, buy list (`S_EX_BUY_SELL_LIST`) and its request; codec tests on the reference layout (a check against captured frames of a client: l2nx/nx-pulse#52)
- [x] 3.2 `OpenShopScenario`, `BuyFromShopScenario` in `p557/mapper`, outcomes in `game/scenario`: opener, clicks with label check and inputs, pages of the multisell, reserved ids of points, entry check, purchase answer by inventory update and messages; scenario tests for each requirement of `command-scenarios` and `shop-commands`

## 4. Docs and release

- [x] 4.1 `docs/specs/009-commands/buy-from-shop.md` removed (content in `shop-commands`), its rows in `docs/CLAUDE.md` and `009-commands/catalog.md` point to the capability; capability list in `docs/CLAUDE.md` gains `html-dialogs` and `shop-commands`
- [x] 4.2 `docs/public/{en,ru}/`: migration guide section for the breaking `BuyFromShopCommand` change and the new command; configuration page for the new keys (`DocsCoverageTest` if it reads them)
- [x] 4.3 Review of the tests written in this change against the test canon: a test stays only if it catches a bug of ours, survives a refactor and no other test covers it
