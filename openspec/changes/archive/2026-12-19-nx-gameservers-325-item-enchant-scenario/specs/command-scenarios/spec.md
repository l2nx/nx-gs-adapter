## ADDED Requirements

### Requirement: Item enchant fills the window, then enchants

The 557 scenario of `EnchantItemCommand` SHALL use the scroll, put the item, put the support item when the command names one, and send the enchant request only after the server accepted each of them.

#### Scenario: No support item

- **WHEN** the server accepts the item and the command names no support item
- **THEN** the scenario sends the enchant request

#### Scenario: A support item

- **WHEN** the server accepts the item and then the support item the command names
- **THEN** the scenario sends the enchant request

#### Scenario: The item or the support item is refused

- **WHEN** the server answers with 0 instead of the item after message 424, or instead of the support item
- **THEN** the scenario ends with `SCROLL_NOT_APPLICABLE` and never sends the enchant request

#### Scenario: The character cannot act

- **WHEN** the server answers with 0 instead of the item and no message 424 came
- **THEN** the scenario ends with `ACTIONS_DISABLED` and never sends the enchant request

#### Scenario: An answer about another item

- **WHEN** an answer names a scroll, an item or a support item the command does not
- **THEN** the step is to wait

#### Scenario: The character is enchanting already

- **WHEN** message 2188 answers the use of the scroll
- **THEN** the scenario ends with `CHARACTER_BUSY`

#### Scenario: Silence before the request

- **WHEN** no reply comes before the enchant request is sent
- **THEN** the scenario ends with `ACTIONS_DISABLED`

### Requirement: The enchant result tells the outcome

After the enchant request the scenario SHALL end as done with the failure outcome, the level and the crystals the result packet and its messages tell. A result it does not know or that contradicts the level or the messages MUST raise an error, never a guess.

#### Scenario: Success

- **WHEN** the result is 0
- **THEN** the outcome is a success with the level of the packet, also when it is lower than before

#### Scenario: The item is destroyed

- **WHEN** the result is 1 or 4
- **THEN** the outcome is `DESTROY` without a level, with the crystals the packet names or with none

#### Scenario: The item is kept

- **WHEN** the result is 6
- **THEN** the outcome is `RESET` after message 1517, otherwise `DECREASE` for a lower level and `RETAIN` for the same one

#### Scenario: An ambiguous end

- **WHEN** the result is 2, or no result comes
- **THEN** the scenario ends as unanswered, with the likely reason as a hint when a message gives one

#### Scenario: An unknown result

- **WHEN** the result has another code, the item is destroyed after message 1517, or a failure raised the level
- **THEN** the scenario raises an error: the outcome is unknown
