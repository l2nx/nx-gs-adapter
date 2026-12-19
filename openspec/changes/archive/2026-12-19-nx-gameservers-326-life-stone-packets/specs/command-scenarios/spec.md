## ADDED Requirements

### Requirement: Life stone roll ends with the replies

The 557 scenario of `RollItemAugmentationCommand` SHALL send one roll request with the item and the life stone, keep the options the result packet carries and end as done only when no more replies come: the server sends the result before it spends.

#### Scenario: A roll

- **WHEN** a successful result arrives and no more replies come
- **THEN** the scenario ends as done with the options of the result

#### Scenario: A result taken back

- **WHEN** an unsuccessful result follows a successful one
- **THEN** the scenario raises an error: the outcome is unknown

#### Scenario: A third option

- **WHEN** a successful result carries a third option or no first option and no second one
- **THEN** the scenario raises an error: the contract has no place for it

#### Scenario: Refused with a message

- **WHEN** an unsuccessful result follows message 1972, 1975 or 1977 (store, trade, fishing), 1974, 1976 or 1978 (dead, paralyzed, sitting), or 279 (not enough adena)
- **THEN** the scenario ends with `CHARACTER_BUSY`, `ACTIONS_DISABLED` or `INSUFFICIENT_FEE` respectively

#### Scenario: Refused without a message

- **WHEN** an unsuccessful result arrives with none of these messages before it, or no result comes
- **THEN** the scenario ends as unanswered without a hint

### Requirement: Life stone apply is settled by its answer

The 557 scenario of `ApplyItemAugmentationCommand` SHALL send one apply request with the item and the options of the command's candidate and end with the first answer to it.

#### Scenario: Applied

- **WHEN** a successful answer names the item and the candidate's options
- **THEN** the scenario ends as done with the candidate

#### Scenario: An answer about another item

- **WHEN** a successful answer names another item
- **THEN** the step is to wait

#### Scenario: Refused with a message

- **WHEN** an unsuccessful answer follows one of the messages of the roll's refusals
- **THEN** the scenario ends with the reason the roll gives for that message

#### Scenario: Refused without a message

- **WHEN** an unsuccessful answer comes with none of these messages before it, or no answer comes
- **THEN** the scenario ends as unanswered without a hint

## MODIFIED Requirements

### Requirement: A refusal is reported only when nothing was spent

After the enchant request the scenario SHALL report a refusal only for a message that this request alone causes; any other end without a result is unanswered, with the likely reason as a hint. An open store is `CHARACTER_BUSY` at every step, also for the use of the stone or the scroll and for item enchant.

#### Scenario: An open store

- **WHEN** message 2143 answers the enchant request
- **THEN** the scenario ends with `CHARACTER_BUSY`

#### Scenario: Cancelled without a result

- **WHEN** message 2145 arrives and no more replies come
- **THEN** the scenario ends as unanswered with the hint `STONE_NOT_APPLICABLE`

#### Scenario: Items spent without a result

- **WHEN** the server says that items disappeared and no result follows
- **THEN** the scenario raises an error: the outcome is unknown

#### Scenario: Silence after the request

- **WHEN** no reply comes to the enchant request
- **THEN** the scenario ends as unanswered without a hint
