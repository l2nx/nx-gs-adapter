# adapter/command-scenario Specification

## Purpose

How a platform command becomes an exchange of client packets: one scenario per command and protocol, run the same way by a host inside the server and by a headless client outside it.

Parent: `adapter/command`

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

### Requirement: Mail send finds its mail in the sent list

The 557 scenario of `SendPlayerMailCommand` SHALL request the sent list, send the mail and, after a successful reply,
request the list again; the result is the only entry whose id and expiry are absent from the first list and whose receiver
equals the command's, ignoring case. The scenario SHALL take the id of the adena stack from its runner.

#### Scenario: Sent

- **WHEN** the reply is successful and the second list holds one new matching entry
- **THEN** the scenario ends as done with its id

#### Scenario: No single new entry

- **WHEN** the reply is successful and no entry or more than one matches
- **THEN** the scenario raises an error: the outcome is unknown

#### Scenario: A bad item message before success

- **WHEN** the message about an unsendable item and then a successful reply arrive
- **THEN** the scenario raises an error: the mail may lack an item

#### Scenario: Not sent

- **WHEN** the reply is unsuccessful, or a message the request alone causes arrives without a reply
- **THEN** the scenario ends as refused with the reason of the message, or as unanswered without one

#### Scenario: The first list fails

- **WHEN** the first list does not come or cannot be read
- **THEN** the mail is not sent and the scenario ends as unanswered

### Requirement: Mail actions end with the state change of their mail

The 557 scenarios of accept, return, cancel, delete and read SHALL send one request and end as done with the post state
change that names the command's mail: attachments taken or read with the received message, returned, deleted, read.

#### Scenario: Another mail

- **WHEN** the state change names another mail
- **THEN** the step is to wait

#### Scenario: Refused with a message

- **WHEN** a message of the action's refusals arrives and no state change follows
- **THEN** the scenario ends with the reason of that message

#### Scenario: The character cannot act

- **WHEN** the action-failed packet arrives
- **THEN** the scenario ends with `ACTIONS_DISABLED`

#### Scenario: A message with several meanings

- **WHEN** the message has more than one cause (a bad item or too little adena, a zone or a jail, either mailbox)
- **THEN** the scenario ends as unanswered with the likely reason as a hint, and the runner names it

#### Scenario: Silence

- **WHEN** no reply comes
- **THEN** the scenario ends as unanswered without a hint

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

### Requirement: Shop scenarios open the opener, then click

`OpenShopScenario` and `BuyFromShopScenario` (p557) SHALL start by sending the opener: the Community Board home request
for `COMMUNITY_BOARD`, the talk to the NPC the host targeted for `NPC`. Each click is sent as the bypass of that
clickable of the dialog that answered the step before, through `app/html-dialog`.

#### Scenario: The board answers

- **WHEN** the board home answers with a board page
- **THEN** the scenario plays the first click on that page, or ends with the page when the path is empty

#### Scenario: Pages of the board

- **WHEN** the board sends its page in several board packets
- **THEN** the scenario reads the page once all its parts arrived

### Requirement: Shop scenarios read the shop the server sends

The scenarios SHALL end the path on the server's multisell list or buy list: a multisell sent in pages is read until
its last page; an entry's points ingredients and products, sent by the client protocol as reserved item ids, become
`pointsType`.

#### Scenario: A multisell of three pages

- **WHEN** the multisell list comes as three pages
- **THEN** the shop holds the entries of all three

#### Scenario: What the contract cannot carry

- **WHEN** an entry asks for or gives experience or SP, asks for nothing, or is a free product of a buy list
- **THEN** the shop is read without that entry

#### Scenario: A page and a shop for one click

- **WHEN** the server answers a click with a dialog and a shop
- **THEN** the shop is the answer

#### Scenario: A buy list

- **WHEN** the server answers with its buy list
- **THEN** every entry carries the product and the adena price with the tax

### Requirement: The purchase packet and its answer

`BuyFromShopScenario` SHALL send, after the entry check, the multisell choose of `entryId` and `amount` or the buy
list request of the product and `amount`, and end, once the replies are over, done when the server confirmed the
purchase, with what the inventory changes show as taken and given; refused with the reason of the server's message when
nothing was taken; unanswered when nothing came. Items taken without a confirmation MUST raise an error.

#### Scenario: Bought

- **WHEN** the server confirms the purchase: the products added, or the full item list after a multisell
- **THEN** the outcome is done with what was taken and given, points of the price included

#### Scenario: Taken without a confirmation

- **WHEN** the inventory shows an ingredient taken and nothing confirms the purchase, a buy list that gave no product
  included
- **THEN** the scenario raises an error: the outcome is unknown

#### Scenario: Not enough adena

- **WHEN** the server answers the purchase packet with its message about missing adena or items
- **THEN** the outcome is `NOT_ENOUGH_ITEMS`

#### Scenario: Nothing after the purchase

- **WHEN** no reply comes to the purchase packet
- **THEN** the scenario ends as unanswered without a hint, and the runner names the reason or answers an unknown outcome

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

- **A life stone roll is settled by the end of the replies.** The server sends the options before it spends and takes them back with an empty result when the spend fails.
- **Equip is judged by the last change of the item, use by its count.** A server may take an item off right after it was put on; an update with the same count is no spend, so the runner gives the count read before the packet.
- **For an equip or a use a message is a hint,** because most of them name no item. Only a reuse message with the item or a skill it casts settles the command. No remaining time is reported: for a reuse shared by a group the message carries a wrong one.
- **An open store, a trade and fishing are `CHARACTER_BUSY`** in every item scenario (owner, 2026-12-19). The mail
  scenarios tell `STORE_OPEN` and `TRADE_OPEN` apart (approved with the mail contract, 2026-12-19): mail has a window of
  its own for each, and works from an offline store.
- **A shop purchase is settled by the inventory, not by a closed window.** A server that sold the last piece of a buy list to
  another buyer still closes the list as after a purchase, with the price taken: without the product that is an unknown
  outcome. A multisell may give no item at all (points, an empty roll), so there the full item list confirms it.
- **The runner checks each click through the scenario's predicate**, right before it is sent: which bypasses an app may use is
  a rule of the server's build, and the protocol does not know it.

## Out of scope

- Running a scenario: loading the character, queueing packets, catching replies.
- `CheckEnchantItemAttributeCommand`: the protocol does not disclose the cap or the chance.
- `CheckEnchantItemCommand` and multi enchant.
- The packet form of a particular client build (a cancel before the first packet, the fail reward request, pauses): a headless host adds it with a capture of failed attempts.
