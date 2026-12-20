# Design

The contract, the reasons and their statuses are in the main change. Here: the exchange.

## Set equipped

| What came after `CUseItem` | Ends with |
| --- | --- |
| `SInventoryUpdate` | keeps the ids of every changed item; done when the replies end and the last change of the named item has the wanted `equipped` and is not a removal |
| no update in the wanted state and no more replies | unanswered, with the hint of the last message of the closed list |

## Use

The runner gives the scenario the count of the item read just before the packet, from the inventory or the mirror, and the ids of the item's skills cast on use, from the engine or the catalog: servers name the skill, not the item, when the skill holds the reuse. Neither is a field of the command.

| What came after `CUseItem` | Ends with |
| --- | --- |
| `SInventoryUpdate` where the named item is `REMOVED` or its count is below the given one | done |
| an update of the item with the same or a higher count | waits |
| a reuse message (2303, 2304, 2305) whose parameter is this item's template or one of its skills cast on use | `REUSE_DELAY` |
| no more replies | unanswered, with the hint of the last message of the closed list |

## Messages

| Message | Hint |
| --- | --- |
| 1065 (a store is open), 1471 (fishing) | `CHARACTER_BUSY` |
| 113, 148, 1507, 1508, 1509, 1518, 1685, 1902, 2453, 4237 | `CONDITIONS_NOT_MET` |
| a reuse message about something else, any other message | none, the step is to wait |

Each id is checked against the client's message table; 2453 is a cloak without the full armor set.

## Decisions

- **The spend is the outcome.** The item is taken when the cast starts or when it succeeds, depending on the item, so a headless runner waits at least the cast time of `SMagicSkillUse`. A cast the player breaks afterwards is the game's rule.
- **Silence is not yet a refusal on either host.** During a hit or a cast a server postpones the equip, and a use whose skill takes the item. A runner that can see this state waits for the end before it answers; refusing up front would lock out a character that hunts all the time.
- **A message is a hint, not an answer.** Most of them name no item and combat sends them all the time. Only a reuse message with this item's template or skill settles the command.
- **The scenario reports no remaining time.** For a reuse shared by a group the message carries the time of the item alone, zero or less. A host that knows the real value adds `reuseRemainingMs` itself; others leave it out.
- **The runner checks the state before the start.** The packet toggles: sent for an item already in the wanted state it would undo it.
- **An update about another item is not an answer.** Auto-used shots and potions change the inventory in the same moment.
- **The flags are nullable.** `null` is a host that does not know; a runner treats it as `false`.

## Threat model

No new trust boundary: the runner must refuse an item whose template is not `usable`, since the server opens, reads or puts on whatever it is given.

## Open questions

None.
