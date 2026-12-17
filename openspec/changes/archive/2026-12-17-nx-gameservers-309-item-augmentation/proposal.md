## Why

Part of `nx-gameservers-309-item-augmentation` (main repo `nx-gameservers`, issue
[l2nx/nx-gameservers#309](https://github.com/l2nx/nx-gameservers/issues/309); shared decisions in its `design.md`). A
player augments an item of an out-of-game character from the app with a life stone, as the game client does, browse
mode included. The adapter carries the wire contract of three commands, the app settings keys, the durable candidate
store and the `LIFE_STONE` subtype. The engine decides every rule, roll and price.

## What Changes

- New commands in package `api.kafka.commands.item.augmentation`: `RollItemAugmentationCommand`,
  `CheckRollItemAugmentationCommand`, `ApplyItemAugmentationCommand`, their results, `ItemAugmentationRefusal`, and in
  `model/` `ItemAugmentationRefusalReason`, `AugmentationRollOutcome` (`APPLIED`, `CANDIDATE`), `AugmentationRollEntry`,
  `AugmentationCandidate`, `AugmentationMaterial`. All three implement `OwnerVerified`.
- New adapter-owned table `l2nx_augmentation_candidates` (`nx-gs-db-migrations`) and the host capability
  `NxAdapter.augmentationCandidates()` (`NxAugmentationCandidates`): the one pending candidate per character, no game
  rules.
- App settings: `app.character.item-augmentation.enabled` (default `false`) and the fee triple
  `app.character.item-augmentation.roll-fee.*`; snapshot group `character.itemAugmentation`.
- New `EtcItemType` value `LIFE_STONE`, given by the `lifestone` registry record through `LifeStone#etcItemType()`.
- Migrates `docs/specs/030-gamedata-sync/augmentation-contract.md` into capability `augmentation-catalog`; the new
  commands are capability `item-augmentation-commands`.

## Impact

- A host bumping the api and core MUST bump `nx-gs-db-migrations` in the same change (migration note).
- Other repos (same change id): nx-gamedata (the `augmentable` source), nx-libs (`ItemFlagsDto.augmentable`, the
  `LIFE_STONE` subtype value), nx-gameservers (endpoints, picker filters, settings), the reference host (engine
  service, handlers, recovery), nx-pulse (capability `headless-item-augmentation`).

## Out of scope

- Removing an augmentation from the app (`RequestRefineCancel`): browsing covers changing an augmentation; removal is
  its own mechanic with its own prices, a separate delivery if asked for.
- Outcome chances on the command wire or in the app: the owner decided the app shows none (2026-12-17); the gd catalog
  keeps them for other readers.
