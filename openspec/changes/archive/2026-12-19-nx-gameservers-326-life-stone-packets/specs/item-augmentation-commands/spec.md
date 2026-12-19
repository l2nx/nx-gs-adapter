## ADDED Requirements

### Requirement: Acting character of an embedded host

An embedded host SHALL run the roll and the apply as the client's own packets, in the server's packet handlers: between
the packets of a character in the game whose client speaks the protocol of the scenario, or on a character out of the
game loaded for the one command. A client of another protocol is `CHARACTER_ONLINE`; the lock held by another command is
`CHARACTER_BUSY`. The check answers in every state in which the roll runs.

#### Scenario: Character in the game

- **WHEN** a roll arrives for a character in the game with a client of the scenario's protocol
- **THEN** the roll runs between the player's packets, and the player does not get the window's result packets

#### Scenario: Character out of the game

- **WHEN** a roll arrives for a character out of the game
- **THEN** the character is loaded without being placed in the world, the roll runs, the character is stored and discarded

### Requirement: Trading or fishing character

While the character trades (a store or an exchange, in the game or offline) or fishes (in the game, the pause between
casts included, or in an app session), an embedded host SHALL answer the roll, the apply and the check with
`CHARACTER_BUSY` before any packet. The store, the exchange and the fishing go on.

#### Scenario: Offline store

- **WHEN** the character runs an offline store
- **THEN** every augmentation command answers `CHARACTER_BUSY`

#### Scenario: Open exchange

- **WHEN** a roll arrives while the player exchanges items with another player
- **THEN** it answers `CHARACTER_BUSY` and the exchange stays open

#### Scenario: Fishing

- **WHEN** a command arrives while the character fishes in the game or in an app session
- **THEN** it answers `CHARACTER_BUSY` and the fishing goes on

### Requirement: Candidate of the client's window

The candidate the player holds in the client's own window SHALL survive the app: while it can still be applied, a roll
from the app answers `CHARACTER_BUSY` before any packet. The app's candidate is never left in the character's memory:
after every roll and apply, a failed one included, it is only in the store.

#### Scenario: Candidate in the window

- **WHEN** the player rolled a candidate in the client and sends a roll from the app
- **THEN** the app roll answers `CHARACTER_BUSY`, nothing is spent, and the window's candidate still applies

#### Scenario: Handler failure

- **WHEN** the packet handler fails in the middle of a roll from the app
- **THEN** the answer is `OUTCOME_UNKNOWN` and the client cannot apply the options of that roll

### Requirement: Candidate row validity

An embedded host SHALL judge a stored row by one rule for check and apply, under the inventory lock: the character still
holds the item `item_id` of template `item_template_id`, the item's augmentation equals the row's previous options, and
the candidate lifetime has not passed since `rolledAt`. Any other row is stale. A row is written only for a finished
roll, so its presence proves the payment.

#### Scenario: Stale row

- **WHEN** a check or an apply finds a stale row
- **THEN** the check does not return it and stays read-only, and the apply deletes it (a next roll or `pruneOld` removes
  it too)

#### Scenario: Candidate hours later

- **WHEN** an apply names a candidate older than the lifetime, after any number of logins, restarts or repeated commands
- **THEN** it answers `CANDIDATE_CHANGED`

#### Scenario: Item left and came back

- **WHEN** the item moved to another character and back with its augmentation unchanged
- **THEN** the row is valid and the candidate still applies

#### Scenario: Object id reused

- **WHEN** the item was destroyed and a new item of another template got its object id
- **THEN** the row is stale, the check shows no candidate and the apply answers `CANDIDATE_CHANGED`

### Requirement: Roll record order

An embedded host SHALL record each roll under its `idempotencyKey` in this order: the receipt claim in its own
transaction; the packets, in which the engine deletes the previous candidate right before the spend; the `put` of the new
candidate for a `CANDIDATE` outcome; the `appFee`; the receipt `OK`.

#### Scenario: Candidate not stored

- **WHEN** the roll ran and the `put` fails
- **THEN** the answer is `OUTCOME_UNKNOWN`, the receipt stays open, an alert is logged and no `appFee` is charged

### Requirement: Unknown outcome after a claim

A crash or a spend without a result after the claim SHALL leave the receipt open and answer `OUTCOME_UNKNOWN`; the
command never runs again and the host does not derive its outcome from item rows. Rows only cast doubt: an outcome
whose augmentation did not reach the item's row is unknown too. An open receipt holds no other command of the character.

#### Scenario: Crash after the spend

- **WHEN** the host crashed between the spend and the receipt `OK` and the platform resends the command
- **THEN** the answer is `OUTCOME_UNKNOWN` and nothing is rolled

#### Scenario: Augmentation not stored

- **WHEN** the game reports an apply as done and the item's row does not carry the candidate
- **THEN** the answer is `OUTCOME_UNKNOWN` and the candidate stays stored

## MODIFIED Requirements

### Requirement: Candidate retention

`pruneOld(age)` SHALL delete rows whose `rolled_at` is older than `age` and whose roll receipt is settled or gone; a
row whose roll receipt is still open is kept for whoever settles that roll. An embedded host prunes with the server's
candidate lifetime.

#### Scenario: Expired candidate

- **WHEN** a row's `rolled_at` is older than the age, its roll receipt is `OK` and the prune ran
- **THEN** the row is gone and a later apply answers `CANDIDATE_CHANGED`

#### Scenario: Roll still held open

- **WHEN** a row is older than the age and its roll receipt is still open
- **THEN** the prune keeps it

### Requirement: Refusal reason enum

Refusals SHALL carry a reason under `ItemAugmentationRefusal.REASON` from the closed enum
`ItemAugmentationRefusalReason`: `ITEM_NOT_FOUND`, `MATERIAL_NOT_FOUND`, `NOT_ENOUGH_MATERIALS`,
`LIFE_STONE_NOT_APPLICABLE`, `ALREADY_AUGMENTED`, `GAME_FEE_REQUIRED`, `INSUFFICIENT_FEE`, `CANDIDATE_CHANGED`,
`CHARACTER_ONLINE`, `NO_HEADLESS_SESSION`, `STORE_OR_TRADE_OPEN`, `ACTIONS_DISABLED`, `ITEM_LOCKED`, `FEATURE_DISABLED`,
`CHARACTER_BANNED`, `CHARACTER_JAILED`, `CHARACTER_BUSY`, `OUTCOME_UNKNOWN`.

#### Scenario: Engine refuses the pair

- **WHEN** the engine's pre-roll check refuses the pair (grade, item kind, character level, shadow or time-limited item)
- **THEN** the roll answers `LIFE_STONE_NOT_APPLICABLE`

#### Scenario: Life stone gone

- **WHEN** the character no longer holds the life stone of a roll
- **THEN** the roll answers `MATERIAL_NOT_FOUND`, which names the life stone as in the enchant family

#### Scenario: Engine refuses the character

- **WHEN** a trade or store is open, or the character cannot act
- **THEN** the roll or apply answers `CHARACTER_BUSY` or `ACTIONS_DISABLED`

### Requirement: One candidate per character

Every host SHALL keep at most one candidate per character: any roll of the character, on any item, from the client or
the app, replaces or clears it, so only the latest one can be applied. A roll refused before its spend keeps the stored
candidate of an embedded host; a headless host drops its copy with every roll request, as the server does. Nothing
restores a candidate lost to a roll that failed after the spend began.

#### Scenario: Roll on another item

- **WHEN** a roll on item X gives a candidate and then a roll runs on item Y
- **THEN** the candidate of X is gone and its apply answers `CANDIDATE_CHANGED`

#### Scenario: Client roll after an app roll

- **WHEN** the player rolls in the app, logs in, rolls any item in the client and logs out
- **THEN** the app candidate is gone and its apply answers `CANDIDATE_CHANGED`

#### Scenario: Refused roll

- **WHEN** an embedded host refuses a roll before its spend
- **THEN** the stored candidate still applies until its own lifetime passes

### Requirement: Client roll on an embedded host

The client's roll on an embedded host SHALL delete the character's stored candidate after the engine's checks and right
before the result and the spend, in the engine service the app roll runs too. When the delete fails, the roll is refused
with a system message and the host logs an alert; the roll never proceeds with a stored candidate left behind.

#### Scenario: Store failure

- **WHEN** the store throws on the delete of a client roll
- **THEN** the client roll is refused, nothing is spent, and an alert is logged

### Requirement: Order of checks

An embedded host SHALL check a roll in this order:

1. wire validation, `COMMAND_EXPIRED`, receipt replay, `FEATURE_DISABLED`;
2. the character's lock and presence, trading or fishing, bans;
3. under the inventory lock: the item and the stone, the window's candidate, the engine's pre-roll check, the
   materials, the fees;
4. the deadline again, the receipt claim, then the packets.

#### Scenario: Banned character

- **WHEN** a banned character sends a roll on a server with the feature on
- **THEN** the host answers `CHARACTER_BANNED` and touches no item

### Requirement: One engine path

The roll and the apply SHALL run in the packet handlers of the client's refine and apply-variation requests, with the
engine's own checks, draw and spend. The command adds only what the handler cannot know: the named items, the consent to
the `gameFee`, the fees' affordability, the receipt, the `appFee` and the candidate store. The check calls the same
pre-roll check and material and fee calculation, without a roll.

#### Scenario: Same rules as the client

- **WHEN** the engine refuses a pair in the client window (a shadow item, a level the character lacks)
- **THEN** the check does not list it and a roll answers `LIFE_STONE_NOT_APPLICABLE`

### Requirement: Engine apply inputs

The engine's apply SHALL take the expected candidate and the previous augmentation from the engine's own pending
variation. For a command the host puts that variation there from the valid stored row, with the previous augmentation read
from the item itself, and takes it away after the packet.

#### Scenario: Previous augmentation changed

- **WHEN** the item's augmentation no longer equals the previous augmentation given to the apply
- **THEN** the apply changes nothing, on the client path and the command path alike

### Requirement: appFee of the roll

With `app.character.item-augmentation.roll-fee.enabled = true` an embedded host SHALL take the fee for every roll,
whatever it draws, after its outcome is known, and check before the packets that the character can pay it on top of the
life stone, the materials and the `gameFee`. Apply, check and an
outcome the game left unknown charge nothing. A fee item the host does
not know or that is not stackable refuses with `FEATURE_DISABLED` and one ERROR per rules version.

#### Scenario: Roll with the fee on

- **WHEN** the roll fee is 10000 adena and a roll runs
- **THEN** the result's `appFee` is 10000 adena whatever the roll drew

### Requirement: Failed roll and retry

A roll refused with nothing spent SHALL settle its receipt `FAILED`. A retry with the same key answers the recorded
result.

#### Scenario: Retry of a finished roll

- **WHEN** the platform resends a roll whose receipt is `OK`
- **THEN** the host answers the recorded result, its candidate expiry included, and rolls nothing

## REMOVED Requirements

### Requirement: Candidate validity

**Reason**: the roll receipt no longer decides; replaced by «Candidate row validity».
**Migration**: none, no life stone command ran on a live host.

### Requirement: Embedded host execution

**Reason**: characters in the game are served too; replaced by «Acting character of an embedded host».
**Migration**: none.

### Requirement: Roll write order

**Reason**: the options are known only from the reply; replaced by «Roll record order».
**Migration**: none.

### Requirement: Recovery of a roll

**Reason**: the outcome of a roll is not derived from item rows; replaced by «Unknown outcome after a claim».
**Migration**: none.

### Requirement: Recovery of an apply

**Reason**: as for the roll.
**Migration**: none.
