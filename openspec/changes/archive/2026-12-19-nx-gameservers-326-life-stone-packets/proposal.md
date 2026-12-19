# Life stone commands through client packets

## Why

Part of the change `nx-gameservers-326-life-stone-packets` of `nx-gameservers`, which holds the design. Issue:
[l2nx/nx-gameservers#326](https://github.com/l2nx/nx-gameservers/issues/326).

An embedded host still runs the life stone commands around its engine and settles a crash from item rows. The scenarios
of item enchant and attribute enchant proved the path through the client's packets; the roll and the apply join it.

## What Changes

- `RollItemAugmentationScenario` and `ApplyItemAugmentationScenario` in `l2-protocol-game-p557-mapper`; both
  report an `ItemAugmentation`.
- Four packet records in `l2-protocol-game-p557-packet`: the roll, the apply and their answers.
- The enchant and attribute scenarios answer an open store with `CHARACTER_BUSY`.
- The contract of the life stone commands: the host plays client packets, writes the candidate after the roll, reports an
  unknown outcome instead of recovering it, and refuses a character that trades or fishes with `CHARACTER_BUSY`.
- Release `protocols/v2.3.0`.

## Impact

- **Commands and results:** unchanged on the wire; `nx-gs-adapter-api` changes only in Javadoc.
- **Store `l2nx_augmentation_candidates`:** unchanged, no migration.
- **Headless hosts:** still answer `UNSUPPORTED_COMMAND` for the family.

## Out of scope

- Running the scenarios, the app fee, item rows, the spend check after a refusal.
- `CheckRollItemAugmentationCommand`: the protocol discloses neither the pairs nor the price.
- Removal of an augmentation, protocol `p140`.
