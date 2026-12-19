# Item enchant scenario in protocol 557

Issue: [l2nx/nx-gameservers#325](https://github.com/l2nx/nx-gameservers/issues/325)

## Why

Item enchant is the most used item command, and an embedded host still runs it around its engine instead of through the client's packets. The scenario of attribute enchant proved the path; item enchant is the second command on it.

## What Changes

- `EnchantItemScenario` in `l2-protocol-game-p557-mapper` and `EnchantItemOutcome` in `l2-protocol-game-scenario`.
- Seven packet records in `l2-protocol-game-p557-packet`: the use of the target and support slots, the enchant request and their four answers.
- Release `protocols/v2.2.0`.

## Impact

- **`EnchantItemCommand` and its result:** unchanged on the wire.
- **Existing artifacts:** only additions, the signatures of the scenario contract do not change.
- **`docs/specs/009-commands/enchant-item.md`:** its execution rules change with the host's delivery, not here.

## Out of scope

- Running the scenario: checks before the start, the app fee, item rows, the spend check after a refusal, closing the enchant window.
- The packet form of a particular client build: a cancel before the first packet, the fail reward request, pauses. A headless host adds it with a capture of failed attempts ([l2nx/nx-pulse#45](https://github.com/l2nx/nx-pulse/issues/45)).
- `CheckEnchantItemCommand`, multi enchant, protocol `p140`.
