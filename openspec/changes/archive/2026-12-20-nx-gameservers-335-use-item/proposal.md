# Item use and equip commands

Issue: [l2nx/nx-gameservers#335](https://github.com/l2nx/nx-gameservers/issues/335)

## Why

Main change: `nx-gameservers` change `nx-gameservers-335-use-item`. A player of the app puts items on, takes them off and uses consumables, through an embedded host or a headless client.

## What Changes

- `SetItemEquippedCommand`, `UseItemCommand`, their results and `ItemUseRefusalReason` in `nx-gs-adapter-api`.
- `ItemTemplate.equippable` and `ItemTemplate.usable`, nullable.
- `SetItemEquippedScenario` and `UseItemScenario` in `l2-protocol-game-p557-mapper`, their outcomes in `l2-protocol-game-scenario`.

## Impact

- The wire only gains fields; the `ItemTemplate` constructor takes the two flags (migration guide). A host that does not register the commands answers `UNSUPPORTED_COMMAND`, a host that does not send the two flags gets no button in the app.
- Packets exist already: `CUseItem`, `SInventoryUpdate`, `SSystemMsg`, `SMagicSkillUse`. `SSystemMsg` learns to read its parameters.

## Out of scope

Boxes, multisells opened by an item, items that need a target, use by a pet, several pieces per command.
