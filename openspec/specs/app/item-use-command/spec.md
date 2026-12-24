# app/item-use-command Specification

## Purpose

Commands with which a player of the app puts an item on, takes it off or uses a consumable, run the same way by an embedded host and by a headless client.

Parent: `app/item`

## Requirements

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

## Decisions

- **Two commands over one packet.** The client's packet toggles, so a use sent from an outdated screen would take off what the player wanted to put on. The equip command names the wanted state.
- **The host judges `equippable` and `usable`, not the platform.** Neither the slot nor the handler name tells: some boxes, teleports and potions share one handler, and pet equipment lies in ordinary slots.
- **A closed list of effects.** An unknown effect keeps an item closed: a missing button is better than an opened box.
- **A usable item is one that is spent.** An item that works without being spent gives no outcome in the packets, and a repeat would apply it again.
- **Silence during a hit or a cast is not a refusal.** Servers postpone the action, so a host waits for it. Refusing up front would lock out a character that hunts all the time.

## Out of scope

- Boxes and multisells opened by an item: they need an answer that tells what came out.
- Items that need a target, use by a pet, several pieces per command.

## Threat model

The server opens, reads or puts on whatever item it is given, so a host refuses an item whose flag is not `true` before any packet. The item lock is not asked, as in the game client.
