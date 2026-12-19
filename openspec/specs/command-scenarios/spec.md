# command-scenarios Specification

## Purpose

How a platform command becomes an exchange of client packets: one scenario per command and protocol, run the same way by a host inside the server and by a headless client outside it.

## Requirements

### Requirement: A scenario says what is next

A scenario SHALL answer its start, every received packet and the end of replies with exactly one step: send packets, wait, done with an outcome, refused with a reason of the command, or unanswered. It MUST NOT open a connection, start a thread or measure time.

#### Scenario: A packet that is not its own

- **WHEN** a packet the scenario does not expect arrives between its replies
- **THEN** the step is to wait

### Requirement: Attribute enchant uses the stone, then enchants

The 557 scenario of `EnchantItemAttributeCommand` SHALL first use the stone and send the enchant request only after the server lists the item as a possible target.

#### Scenario: The item is listed

- **WHEN** the server answers the use of the stone with a list that holds the item
- **THEN** the scenario sends the enchant request with the item and the command's count

#### Scenario: The item is not listed

- **WHEN** the list does not hold the item
- **THEN** the scenario sends the cancel of the chosen stone, never the enchant of the item, and ends with `STONE_NOT_APPLICABLE` once the cancel is answered or no more replies come

#### Scenario: Silence on the stone

- **WHEN** no reply comes to the use of the stone
- **THEN** the scenario ends with `ACTIONS_DISABLED`

### Requirement: The result decides

The scenario SHALL end as done when the result packet arrives, whatever messages came before it, with the attribute, the power before and after, the successful and failed attempts and the stop reason.

#### Scenario: The cap is met early

- **WHEN** message 2145 arrives and the result with fewer attempts than asked follows
- **THEN** the outcome is done with `LIMIT_REACHED`

#### Scenario: All attempts ran

- **WHEN** the result reports as many attempts as the command asked for
- **THEN** the stop reason is `COUNT_DONE`, also when the last attempt met the cap

#### Scenario: The stones ran out

- **WHEN** the result reports as many attempts as there were stones, fewer than asked
- **THEN** the stop reason is `STONES_EXHAUSTED`, also when the last stone met the cap

#### Scenario: A broken result packet

- **WHEN** the result packet cannot be read
- **THEN** the scenario raises an error instead of reporting a refusal or silence

### Requirement: A refusal is reported only when nothing was spent

After the enchant request the scenario SHALL report a refusal only for a message that this request alone causes; any other end without a result is unanswered, with the likely reason as a hint.

#### Scenario: An open store

- **WHEN** message 2143 answers the enchant request
- **THEN** the scenario ends with `STORE_OR_TRADE_OPEN`

#### Scenario: Cancelled without a result

- **WHEN** message 2145 arrives and no more replies come
- **THEN** the scenario ends as unanswered with the hint `STONE_NOT_APPLICABLE`

#### Scenario: Items spent without a result

- **WHEN** the server says that items disappeared and no result follows
- **THEN** the scenario raises an error: the outcome is unknown

#### Scenario: Silence after the request

- **WHEN** no reply comes to the enchant request
- **THEN** the scenario ends as unanswered without a hint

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

## Decisions

- **A scenario belongs to its protocol, the contract does not.** Another protocol has other packets and steps, but one runner plays all of them.
- **The scenario knows no socket, thread, timer or game rule.** The game rules stay in the server's packet handler; the app fee, idempotency, item rows and the check of the items before the start are the runner's.
- **Silence after the deciding request is unanswered, not a refusal.** A runner inside the server knows its handler ended; one outside may have lost the answer after the spend. An exception after the first packet means an unknown outcome.
- **A chosen stone is never left behind.** The server holds it until a second request comes and meanwhile may refuse a live player a restart or a logout, so an item that is not listed ends in a cancel.
- **`COUNT_DONE` when the cap is met exactly on the last asked attempt** (owner, 2026-12-19), `STONES_EXHAUSTED` when it is met on the last stone: the packets do not tell these cases apart, and a host that computed the cap would bring a game rule back.
- **Item enchant result 2 is unanswered, not a refusal.** Servers send it for a refusal and for an error after the scroll is gone; a runner with the inventory compares the scrolls, one without knows that the outcome is unknown.
- **A reset is told by message 1517, not by the level:** a reset and a decrease can end on the same one. A destroyed item after that message is an unknown outcome, because some servers answer a reset with the code of a destroyed item.
- **The enchant window stays open after the attempt, as with the client.** Closing it is the runner's: a cancel in the scenario would bring an online player one more result packet.
- **No mark on the request that spends** (owner, 2026-12-19). It would only let a runner that lost the server before that request say that nothing was spent; without it the answer is a cautious unknown outcome, and nothing is spent twice either way.

## Out of scope

- Running a scenario: loading the character, queueing packets, catching replies.
- `CheckEnchantItemAttributeCommand`: the protocol does not disclose the cap or the chance.
- `CheckEnchantItemCommand` and multi enchant.
- The packet form of a particular client build (a cancel before the first packet, the fail reward request, pauses): a headless host adds it with a capture of failed attempts.
