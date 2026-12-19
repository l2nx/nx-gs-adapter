# Command scenarios and the first one: attribute enchant in protocol 557

Issue: [l2nx/nx-gs-adapter#90](https://github.com/l2nx/nx-gs-adapter/issues/90)

## Why

A player command from an app ends as client packets. Today every host translates it on its own: an embedded host repeats the checks around its engine, a headless host writes its own packet exchange. One description of the exchange, used by both, makes a new command a matter of its packets and its steps.

Attribute enchant goes first: two requests, an answer at once, no NPC, and an existing implementation to compare with.

## What Changes

- New module `protocols/game/scenario` (`l2-protocol-game-scenario`): the contract of a scenario (`Scenario`, `Step`) and the outcomes of commands that every protocol shares.
- New module `protocols/game/p557/mapper` (`l2-protocol-game-p557-mapper`): `EnchantItemAttributeScenario`.
- Four packet records in `protocols/game/p557/packet`: `CUseItem`, `CExChooseInventoryAttributeItem`, `SExChooseInventoryAttributeItem`, `SExAttributeEnchantResult`.
- Both modules join the `protocols/vX.Y.Z` release; next version `2.1.0`.

## Impact

- **`EnchantItemAttributeCommand` and its result:** unchanged on the wire.
- **Existing artifacts:** `l2-protocol-game-p557-packet` gains records. The `packet` modules still depend on no adapter module.
- **Consumers:** none yet. The reference host takes the mapper in the next delivery, `nx-pulse` later.

## Out of scope

- Running a scenario: loading the character, queueing packets, catching replies, hiding the item window from an online player, the app fee, idempotency. All of it is the runner's, in the host.
- The command contract `docs/specs/009-commands/enchant-item-attribute.md`: its execution rules (R4, R8, R9) change when a host starts to run the scenario, in that delivery.
- `CheckEnchantItemAttributeCommand`: the protocol does not disclose the cap or the chance.
- Protocol `p140` and other commands.
