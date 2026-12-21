## ADDED Requirements

### Requirement: Shop scenarios open the opener, then click

`OpenShopScenario` and `BuyFromShopScenario` (p557) SHALL start by sending the opener: the Community Board home request
for `COMMUNITY_BOARD`, the talk to the NPC the host targeted for `NPC`. Each click is sent as the bypass of that
clickable of the dialog that answered the step before, through `html-dialogs`.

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
