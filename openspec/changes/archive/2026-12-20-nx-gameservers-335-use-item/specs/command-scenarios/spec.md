## ADDED Requirements

### Requirement: Equip ends with the item's new state

The 557 scenario of `SetItemEquippedCommand` SHALL send one use of the item and end as done when the replies end and the last change of the named item shows it in the wanted state, with the ids of every item changed.

#### Scenario: The change is taken back

- **WHEN** the item is put on and a later update shows it off again, or the item is removed instead of taken off
- **THEN** the scenario ends as unanswered

#### Scenario: A weapon replaces another

- **WHEN** the update lists the named weapon as worn and the old one as not worn
- **THEN** the outcome holds both ids

#### Scenario: An update about another item

- **WHEN** an update does not list the named item
- **THEN** the step is to wait

#### Scenario: Silence

- **WHEN** no more replies come
- **THEN** the scenario ends as unanswered

### Requirement: Use ends with the spend

The 557 scenario of `UseItemCommand` SHALL send one use of the item and end as done when the server removes the named item or shows a count below the one the runner gave.

#### Scenario: One piece spent

- **WHEN** the update lists the named item with a lower count
- **THEN** the scenario ends as done

#### Scenario: Reuse

- **WHEN** a reuse message names the template of the item or a skill it casts on use
- **THEN** the scenario ends with `REUSE_DELAY`

#### Scenario: The same count

- **WHEN** an update lists the named item with an unchanged count
- **THEN** the step is to wait

#### Scenario: Silence

- **WHEN** no more replies come
- **THEN** the scenario ends as unanswered
