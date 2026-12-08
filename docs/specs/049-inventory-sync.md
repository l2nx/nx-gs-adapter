# Inventory sync (`InventoryDbDto`)

> Owner: @n1rmataqq. Issue: [l2nx/nx-gs-adapter#84](https://github.com/l2nx/nx-gs-adapter/issues/84).
> Counterparts: `nx-pulse/docs/specs/001-headless-sessions/spec.md` §6.1 and `protocol-essence-557.md` §9.7 (producer),
> `nx-gameservers/docs/specs/044-sync-ingestion/spec.md` (consumer).

## Summary

`InventoryDbDto` is one db-sync row that carries the complete inventory of one character: every item it holds in
`INVENTORY` and `EQUIP`. A consumer replaces the owner's items in those two locations with it. It rides the item
topic `<tenant>.gs.sync.db.item` in an ordinary `SyncEvent`, routed by `entityName = "inventory"`, next to the
per-item `SyncEvent<ItemDbDto>` rows.

The producer is a provider that sees a server only through its client (nx-pulse, `SessionSource.HEADLESS`): it gets
the full inventory when the character enters the world and per-item changes afterwards, but nothing about what
happened while it was not connected. The embedded adapter does not send it: CDC sees every change of the host
database, including deletions.

```mermaid
flowchart TB
    il["ItemList on entering the world"] --> inv["SyncEvent inventory, pk = characterId"]
    iu["InventoryUpdate"] --> item["SyncEvent item UPDATED / DELETED, pk = itemId"]
    inv --> gs["nx-gameservers: replace the owner's INVENTORY + EQUIP"]
    item --> gs2["nx-gameservers: upsert / delete one item"]
```

## Problem

A per-item `SyncEvent<ItemDbDto>` can only say that one known item changed or went away. A provider that was not
connected while the player sold or used an item on another client never learns that item's id again, so the item
stays in the platform replica forever. The only statement that removes it is "this is everything the character holds
now".

## Requirements

- R1 [todo] The api MUST carry `InventoryDbDto`: `characterId` (required) and `items` (required, a list of
  `ItemDbDto`, possibly empty), `ENTITY_NAME = "inventory"`. Every item has `ownerId = characterId` and `location`
  `INVENTORY` or `EQUIP`.
- R2 [todo] The row MUST ride `<tenant>.gs.sync.db.item` as `SyncEvent<InventoryDbDto>`: `pk` = `characterId`, `op`
  `UPDATED`, `timestampEpochMs` = the moment the provider observed the full set.
- R3 [todo] A consumer MUST treat `items` as the complete content of the owner's `INVENTORY` and `EQUIP` at
  `timestampEpochMs`: items in the set are upserted, the owner's items in those locations that are absent and not
  newer than the event are removed. Other locations (`WH`, `CLAN_WH`, `PET_*`) are untouched.
- R4 [todo] A producer SHOULD key the inventory row and the per-item rows of one character by `characterId`, so they
  arrive in order. A per-item row of an item that came from another owner travels under that owner's key, so the
  consumer still orders the removal by `timestampEpochMs`, not by arrival.

## Decisions

- **A new row, not a new op of `SyncEvent`** (owner, 2026-12-08): modelled on `CharacterActivityUsagesDto` (complete
  set of one character's rows, replaced wholesale, routed by `entityName`). Rejected: the provider remembers the ids it
  published and sends `DELETED` for the difference (a second copy of the platform's truth, ghosts forever when that
  store is lost); `ResyncCompletedEvent` ghost sweep (bound to a platform resync operation, cannot be sent on every
  login).
- **Name** (owner, 2026-12-08): glossary term `inventory` (the character's own item container, equipped items
  included). Rejected: `characteritems` (not a glossary term).
- **No `locations` field:** inventory is `INVENTORY` + `EQUIP` by definition, so the scope is fixed.

## Versioning

- `nx-gs-adapter-api`: additive minor release with `InventoryDbDto`.
- `nx-gs-adapter-core` and the hosts: no change.
- `nx-gameservers`: ingest of `inventory` on the item topic (l2nx/nx-gameservers#283) ships before the producer.
- `nx-pulse`: producer (l2nx/nx-pulse#32).

## Open questions

None.

## Links

- `CharacterActivityUsagesDto` - [017-character-runtime-activity.md](017-character-runtime-activity.md)
- Item row - [042-item-snapshot.md](042-item-snapshot.md), [026-item-augmentation-sync.md](026-item-augmentation-sync.md)
