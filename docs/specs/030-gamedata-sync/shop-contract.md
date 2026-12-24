# gd-sync shop contract

Planned for the api / gd-sync release of the shop catalog (not released). This file is the living, build-agnostic
contract of the shop catalog on the gd-sync stream: the entity `shop`. It is kept in sync with the DTOs in
`kafka.sync.gd.shop` and the enums and shared types in `domain.shop` in the same commit. The module mechanics (burst
protocol, readiness, `null` vs empty snapshot) are in [`spec.md`](spec.md); the naming rules N1-N10 of
[`skill-contract.md`](skill-contract.md) apply.

Counterparts: platform storage and its internal API — `nx-gamedata/openspec/specs/gamedata/shop/spec.md`; the shop commands —
OpenSpec capability [`app/shop-command`](../../../openspec/specs/app/shop-command/spec.md). Issue:
[l2nx/nx-gamedata#13](https://github.com/l2nx/nx-gamedata/issues/13), epic
[l2nx/nx-platform#124](https://github.com/l2nx/nx-platform/issues/124).

## Summary

A shop of the game is one entity with a `type`: an exchange list (`MULTISELL`), an NPC shop selling for adena
(`BUY_LIST`) or a limit shop of the Essence line (`LIMIT_SHOP`). The host publishes every shop its engine has loaded,
overlays and rate multipliers applied, one record per shop, with its entries (what is paid, what is received, stock
and per-scope limits) and its openers: the ways a player opens it in the game (an NPC, the community board, an item,
a window of the client). The entry id is the id the game protocol uses to buy that entry, so the embedded host and a
headless host execute a purchase by the same key. Usual snapshot semantics: `null` while the host is not ready, an
empty collection for a server without shops.

```mermaid
flowchart TB
    E[engine: multisell lists, buy lists, limit shop, community board allowlist] --> P[ShopProvider: Shop records]
    P --> G[gd sync topic]
    G --> C[nx-gamedata: shop tables, internal API]
```

## 1. Entity

| `entityName` | pk                            | payload | provider       |
| ------------ | ----------------------------- | ------- | -------------- |
| `shop`       | `type.ordinal() * 10^10 + id` | `Shop`  | `ShopProvider` |

A record exists for every shop the engine loaded and only for those. `id` is unique within its `type` only: a
multisell list and a buy list may share a number. The pk packs both so it stays unique per record; it is
diagnostic, the consumer keys by the payload (`type`, `id`), as for `classtemplate`.

## 2. Packages

| package                 | types                                                                          |
| ----------------------- | ------------------------------------------------------------------------------ |
| `domain.shop`           | `ShopType`, `ShopOpenerType`, `ShopLimitScope`, `PointsType`, `ShopIngredient` |
| `kafka.sync.gd.shop`    | `Shop`, `ShopEntry`, `ShopProduct`, `ShopEntryLimit`, `ShopOpener`             |
| `spi.provider` (Tier-2) | `ShopProvider`                                                                 |

`ShopType` and `ShopIngredient` sit in `domain.shop` because the sync record and the purchase command share them
([`../034-api-package-layout.md`](../034-api-package-layout.md)).

## 3. DTOs

The constructors check every rule of the tables below, the ranges included (they match the CHECKs of the platform
storage), with `IllegalArgumentException`: the host skips a rejected record. Gson bypasses the constructors, so a
consumer re-checks what it receives.

### `Shop`

| field              | type               | notes                                                                                                     |
| ------------------ | ------------------ | --------------------------------------------------------------------------------------------------------- |
| `type`             | `ShopType`         | required                                                                                                  |
| `id`               | `int`              | `> 0`: the engine's id of the list within its type; for `LIMIT_SHOP` the shop code of the client protocol |
| `name`             | `LocalizedText`    | optional: what the game shows for the shop (a button or window caption); `null` when it has none          |
| `taxed`            | `boolean`          | an in-game purchase pays the castle tax                                                                   |
| `keepEnchantLevel` | `boolean`          | a product takes the enchant level of the matching ingredient                                              |
| `entries`          | `List<ShopEntry>`  | required, may be empty                                                                                    |
| `openers`          | `List<ShopOpener>` | required, may be empty: a shop no opener reaches exists in the engine but no player can open it           |

### `ShopEntry`

| field             | type                   | notes                                                                                                                                                                                                                                |
| ----------------- | ---------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `entryId`         | `long`                 | `>= 0` (a build may number multisell entries from 0): the id the game protocol buys the entry by: the entry id of a multisell list, the product's item template id in a buy list, the product id of a limit shop; unique in the shop |
| `ingredients`     | `List<ShopIngredient>` | required, non-empty; in the order the engine lists them                                                                                                                                                                              |
| `products`        | `List<ShopProduct>`    | required, non-empty                                                                                                                                                                                                                  |
| `stockCount`      | `Long`                 | `>= 0`: server-wide stock the entry starts with and refills to; `null` = no stock                                                                                                                                                    |
| `restockDelaySec` | `Integer`              | `> 0`: refill period; only with `stockCount`                                                                                                                                                                                         |
| `limits`          | `List<ShopEntryLimit>` | required, may be empty; at most one per `scope`                                                                                                                                                                                      |

A buy-list price is the single ingredient "adena × price", already resolved the way the engine charges it (a missing
price in the datapack becomes the item's reference price): the platform never repeats that rule.

### `ShopIngredient` (`domain.shop`)

| field            | type         | notes                                                         |
| ---------------- | ------------ | ------------------------------------------------------------- |
| `itemTemplateId` | `Integer`    | `> 0`; exactly one of `itemTemplateId` and `pointsType`       |
| `pointsType`     | `PointsType` |                                                               |
| `count`          | `long`       | `> 0`                                                         |
| `enchantLevel`   | `Integer`    | `>= 0`: required enchant level of the paid item; `null` = any |
| `consumed`       | `boolean`    | `false`: the item must be held but is not taken               |

### `ShopProduct`

| field            | type         | notes                                                                                         |
| ---------------- | ------------ | --------------------------------------------------------------------------------------------- |
| `itemTemplateId` | `Integer`    | `> 0`; exactly one of `itemTemplateId` and `pointsType`                                       |
| `pointsType`     | `PointsType` |                                                                                               |
| `count`          | `long`       | `> 0`                                                                                         |
| `enchantLevel`   | `Integer`    | `>= 0`; `null` = as the engine creates it                                                     |
| `chancePercent`  | `Double`     | `0 < x <= 100`; `null` = always received. Products with a chance are alternatives of one roll |

### `ShopEntryLimit`

| field           | type             | notes                                                                  |
| --------------- | ---------------- | ---------------------------------------------------------------------- |
| `scope`         | `ShopLimitScope` | required                                                               |
| `limit`         | `int`            | `> 0`: entries one subject of the scope may buy between resets         |
| `resetSchedule` | `String`         | RRULE in UTC (as the respawn schedule of spec 014); `null` = not known |

### `ShopOpener`

| field            | type             | notes                                 |
| ---------------- | ---------------- | ------------------------------------- |
| `type`           | `ShopOpenerType` | required                              |
| `npcTemplateId`  | `Integer`        | required for `NPC`, `null` otherwise  |
| `itemTemplateId` | `Integer`        | required for `ITEM`, `null` otherwise |

`npcTemplateId` and `itemTemplateId` are `> 0` when set. The openers of a shop are a set: a repeated opener (same
`type` and ids) is collapsed by the consumer, which stores each opener once.

## 4. Vocabularies

All closed: a new value follows the order of the root `CLAUDE.md` (adapter enum, platform enum and CHECK, then host).

| enum             | values                                          | meaning                                                                                                                                                                               |
| ---------------- | ----------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `ShopType`       | `MULTISELL`, `BUY_LIST`, `LIMIT_SHOP`           | exchange list; NPC shop selling for adena; limit shop of the Essence line («L2 Store»)                                                                                                |
| `ShopOpenerType` | `NPC`, `COMMUNITY_BOARD`, `ITEM`, `CLIENT_MENU` | an NPC dialog opens it; the community board opens it (the engine allows the list there); using an item opens it; a window of the client opens it with no NPC (the Essence limit shop) |
| `ShopLimitScope` | `CHARACTER`, `CLAN`, `ACCOUNT`                  | who the limit counts for                                                                                                                                                              |
| `PointsType`     | `PC_CAFE_POINTS`, `CLAN_REPUTATION`, `FAME`     | non-item currencies a shop takes or gives                                                                                                                                             |

An NPC that only opens the community board window is not an `NPC` opener: the shop's opener is `COMMUNITY_BOARD`, once.

## 5. Host guidance

- Publish the engine's loaded state, not its datapack files: custom overlays, stage overlays and rate multipliers
  applied.
- An entry the host cannot express (a currency outside `PointsType`, an ingredient kind the contract lacks) is left out
  and logged once per burst: a partial entry would sell something else than the game.
- `name` comes from what the game shows. A host whose engine has no shop names sends `null`.
- A host that cannot tell openers (a headless host sees only what the client sees) sends the openers it knows.

## 6. Compatibility and rollout

New entity: a host without `ShopProvider` sends nothing, and the platform shows no shops for its server. The platform
consumer ships before the first host sends the entity; an unknown `entityName` is skipped by older consumers. The
`Shop` DTO and the enums land in the same api release as the purchase command.

## Decisions

- **One entity with a `type`** instead of one per list kind: a buy-list entry is the special case "adena × price →
  item" of an exchange. Rejected: separate multisell and buy-list entities (the split followed the engine's file
  layout, not the game).
- **`entryId` is the protocol id**, so a headless host can buy by it. Rejected: the position in the snapshot.
- **Openers belong to the shop**, not a page tree of the community board: the tree is one build's menu navigation.
- **`LIMIT_SHOP`, `CLIENT_MENU` and `ACCOUNT` from the start**, checked against the Essence line of L2J Mobius (limit
  shop data and its client packets): a later value of a closed enum is a breaking order.
- **`PointsType` holds only the currencies a known host uses** (PC café points, clan reputation, fame). Experience and
  SP as a price were dropped: no known shop uses them. Essence currencies join with the first Essence provider.
- **No "sold in the app" flag**: the catalog describes the game; which shops the app sells is a platform rule.

## Out of scope

- Live state: remaining stock, used limits, the current castle tax. Only the host knows them; the purchase command
  checks them.
- The Item Mall: its products are not a shop of the game.

## Open questions

None.
