## Purpose

Commands with which a player of the app puts an item on, takes it off or uses a consumable, run the same way by an embedded host and by a headless client.

## ADDED Requirements

### Requirement: Equip names the wanted state

`SetItemEquippedCommand` SHALL carry the wanted state. A host MUST answer `OK` without sending a packet when the item is already in it.

#### Scenario: Already worn

- **WHEN** the command asks to put on an item that is worn
- **THEN** the host answers `OK` and the item stays on

### Requirement: The answer carries the named item

An `OK` answer SHALL carry the row of the named item, also when nothing had to change, or its id among the deleted ones.

#### Scenario: Nothing to change

- **WHEN** the item is already in the wanted state
- **THEN** the answer carries its current row

### Requirement: Use takes one piece of a usable item

A host SHALL refuse `UseItemCommand` with `ITEM_NOT_APPLICABLE` before any packet unless the item's template is `usable`.

#### Scenario: A box

- **WHEN** the command names an item that opens a box
- **THEN** the answer is `ITEM_NOT_APPLICABLE` and the item is kept

### Requirement: A refusal means nothing was spent

Every refusal except `OUTCOME_UNKNOWN` MUST mean that the item was not spent. After `OUTCOME_UNKNOWN` the command is never run again.

#### Scenario: A lost answer

- **WHEN** the item may be spent and no outcome is known
- **THEN** the answer is `OUTCOME_UNKNOWN`

#### Scenario: The server postpones the action

- **WHEN** the command comes during a hit or a cast and the server acts only after it
- **THEN** the host waits for the end before it answers, and no refusal is followed by the spend or the change

### Requirement: The template says whether an item can be used

`ItemTemplate.usable` SHALL be `true` only for an item that is neither equippable nor a quest item, whose use takes one
piece of this very item, and whose skills cast on use all affect only the character that uses it. Otherwise it is `false`,
and `null` when the host does not know.

#### Scenario: A host without the rule

- **WHEN** a host does not fill the field
- **THEN** the template is published with `usable` absent

#### Scenario: No skill

- **WHEN** the item has no skill cast on use, or a skill without effects
- **THEN** `usable` is `false`

#### Scenario: An item that is not spent

- **WHEN** its use takes nothing, or takes another item
- **THEN** `usable` is `false`

### Requirement: Only listed effects make an item usable

Every effect of a `usable` item MUST be in this list: buff; restore of HP, MP or CP, at once or over time; removal of effects; SP, experience, vitality, fame, recommendations, PC points; karma and PK count; protection from the losses of a death; noblesse blessing; reset of an instance entry limit; hair and face.

#### Scenario: An unknown effect

- **WHEN** one effect of the item is not in the list, such as a reward, a teleport, a summon, a transformation or a taught skill
- **THEN** `usable` is `false`

### Requirement: The template says whether a character can wear an item

`ItemTemplate.equippable` SHALL be `true` when the client's use of the item puts it on the character, `null` when the host does not know. Arrows, bolts, lures, skins applied by an activator and anything only a pet can wear, in whatever slot, are `false`.

#### Scenario: A hair accessory typed as other

- **WHEN** an item that is neither weapon nor armor is worn in a hair slot
- **THEN** `equippable` is `true`
