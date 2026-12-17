## Context

The shared decisions of the feature (command names, browse semantics, fees, pickers, glossary terms) are in the main
change `nx-gameservers/openspec/changes/nx-gameservers-309-item-augmentation/design.md`. This file holds the
adapter-only decisions and the lasting decisions of the augmentation gd-sync contract migrated from
`docs/specs/030-gamedata-sync/augmentation-contract.md`, so they reach the living spec at archive.

## Decisions

### Candidate store

- **Adapter-owned table, not host storage.** The candidate of an embedded host must survive the daily game server
  restart: the life stone, the materials and the fees are already spent when it exists. An adapter-owned table gives
  every host and every tenant the store ready, as `l2nx_command_receipts` does. Rejected: a host table through the host's
  own changelog (every tenant rebuilds the same store); host memory (a restart wipes a paid candidate); the roll receipt
  alone (a receipt cannot answer "which roll of this character is the latest").
- **One row per character, not per item.** The engine keeps one pending variation per player and every roll clears it,
  refused rolls included; a per-item store would let the app hold candidates the client cannot. Keyed by character, a
  roll on any item replaces the row by construction.
- **The row binds the item's template and the stone's template.** Object ids are reused after an item is destroyed, so
  the template makes validity exact; the stone's template is stored now because a build such as Essence keeps the
  mineral with the augmentation, and a column added later would be a second db-migrations bump for every host.
- **Write before the spend, settle after.** The receipt claim runs in its own transaction (040), so the candidate cannot
  join it; it is written in its own transaction after the claim and before anything is spent, and the apply requires the
  roll receipt `OK`, so an unpaid row is never applicable. A crash after the spend always finds the row. Rejected:
  writing the row with the receipt `OK` (a crash between the spend and `OK` leaves a paid roll with no candidate).
- **A failed roll loses the previous candidate**, as a new roll does in the client; the store does not restore it.
  Refund follows the enchant and attribute families: a failure before the spend charges nothing.
- **Stale rows die, valid rows survive a mismatched apply.** One validity rule serves check and apply; a stale row is
  deleted, a valid one is kept when the apply carries another candidate (an old screen or a second device), as the
  engine keeps its pending variation on an option mismatch. `deleteIfRollKey` keeps a newer row safe from an older
  roll's failure path.
- **Retention 30 days from `rolled_at`**, as receipts, but never while the roll receipt is open, so the resolver can
  still settle it.

### Wire shape

- **Java 8 classes with builders**, as every command of the family `item.*`; no records, no Lombok.
- **`AugmentationRollOutcome` is an enum, not a boolean**, so a build with another roll mode adds a value by the usual
  api, platform, host order instead of a breaking change. A build that replaces in place already fits as `APPLIED`
  with `previousAugmentation` set.
- **The candidate is a top-level field of the check result**, not a field of each entry: an entry exists per fitting
  stone, and a player who spent the last stone must still see and apply the candidate.
- **Entries are filtered by applicability, not affordability**, so every build gives the same list; the cost is shown
  and the roll refuses what the character cannot pay.
- **Materials are a list of `AugmentationMaterial`**, not a gemstone pair: High Five spends gemstones by grade, Essence
  spends the `VariationFee` item, some builds spend none.
- **`gameFee` is any charge of the engine for the roll, nullable**: High Five takes none, Essence takes adena on every
  roll, other builds take adena on a re-roll only. Consent compares the item template and the count.
- **`ItemAugmentation` is unchanged.** Options are reported compacted in order, an augmentation with no option as
  none, so the primitive `option1Id` holds for every build.
- **No `RESTORE_IN_PROGRESS` in the refusal enum.** The enchant and attribute enums have none. A host that gates
  commands on its world restore answers a transport-level `INVALID_STATE` rejection with that code, retryable, outside
  the enum.
- **An empty draw is a refusal.** The engine refuses a draw with no option before its spend, so the roll result's
  `augmentation` is never `null`; the host answers `LIFE_STONE_NOT_APPLICABLE`.

### Headless hosts

- **Two check sources.** The server's answers to the client's confirm requests where the protocol has them (High
  Five); the inventory mirror with the build's cost data where it does not (557).
- **Closed until the cost data exists.** Without the per-pair materials and `gameFee` the player cannot consent to a
  price, and Essence charges on a clean item too, so all three commands answer `UNSUPPORTED_COMMAND`, clean items
  included.
- **The cost data is catalog data.** It comes later as an additive nullable per-target-group cost on `LifeStone`
  (gd-sync), its own change in nx-pulse onboarding stage 7; no cost table in nx-pulse code. Issue: [l2nx/nx-pulse#48](https://github.com/l2nx/nx-pulse/issues/48).

### Migrated from the augmentation gd-sync contract (decisions as they stood)

- **Three entities, not one** (`itemoption`, `lifestone`, `augmentationtargetgroup`): `SNAPSHOT_COMPLETE` + `count`
  and the stale-row delete by `syncId` work per entity.
- **The host computes every probability with its own roll code** and checks applicability with the same check its
  refine packet uses; the platform stores the result and never repeats the algorithm, because roll algorithms differ
  between builds and a platform copy breaks silently.
- **The option catalog sits outside `augmentation`**: enchanting references the same option ids.
- **The group carries no kind on the wire**: the consumer derives it from the member templates through its item
  catalog, so the wire does not duplicate the catalog.
- **`grade = null` is not `NONE`**: `NONE` is the plain stone, `null` is "no canonical grade".
- **`LIFE_STONE` comes only from the registry** (new): the item-template provider asks the same registry object the
  `lifestone` provider reads, as `ATTRIBUTE_STONE` and the enchant subtypes do, so the registry and the subtype cannot
  disagree.

## Out of scope

- A third option slot (`option3Id` on `ItemAugmentation`, a slot above 2 in the catalog): no build in sight fills one;
  it comes additively with the first build that does.

## Threat model

Attacker and scope as in the main change. Here: the store is written only by the host process, and a candidate is never
taken from the wire; apply compares the command's candidate with the host's own row.

## Open questions
