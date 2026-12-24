# app/augmentation-command Specification

## Purpose

Three commands let a player augment an item of their character from the app with a life stone, as the game client
does: `CheckRollItemAugmentationCommand` lists the item and life stone pairs the engine accepts now, with the materials
and the `gameFee` of one roll; `RollItemAugmentationCommand` rolls once; `ApplyItemAugmentationCommand` applies the
pending candidate. Builds differ in the roll on an augmented item: High Five refuses it, Essence and 557 have the browse
mode, where the roll keeps the item's augmentation and yields an `augmentation-candidate` the player applies or rolls
again. Embedded hosts keep the candidate in the adapter's store; headless hosts (nx-pulse) keep it in the game session.
Every refusal comes before anything is spent; the engine decides every rule, roll and price. This capability holds the
contract and the rules every host follows; each host's own spec holds its mechanics and links here.

Parent: `app/augmentation`

## Requirements

### Requirement: Command family

The api SHALL ship `RollItemAugmentationCommand`, `CheckRollItemAugmentationCommand` and `ApplyItemAugmentationCommand`
as `NxCommand`s in package `api.kafka.commands.item.augmentation`, routed by simple name, with results
`<Command>Result`, and `ItemAugmentationRefusal` beside them. The augmentation value is `domain.item.ItemAugmentation`.
Every class is a plain Java 8 class with `equals`, `hashCode` and `toString`; a class with three or more fields has a
builder.

#### Scenario: Routing by simple name

- **WHEN** the platform sends a `RollItemAugmentationCommand`
- **THEN** its `Message-Type` is `RollItemAugmentationCommand` and a host without a handler answers `UNSUPPORTED_COMMAND`

### Requirement: Model types

The package `api.kafka.commands.item.augmentation.model` SHALL hold `ItemAugmentationRefusalReason`,
`AugmentationRollOutcome`, `AugmentationRollEntry`, `AugmentationCandidate` and `AugmentationMaterial`.
`ItemAugmentationRefusal` SHALL name the extension keys `REASON`, `APP_FEE = "appFee"` and `GAME_FEE = "gameFee"`.

#### Scenario: Fee refusal extensions

- **WHEN** a host refuses a roll for a fee
- **THEN** the required fees travel under `appFee` and `gameFee` as `Fee` objects, never as flat numbers

### Requirement: Owner scope

All three commands SHALL implement `OwnerVerified` and be owner-scoped: the player is `initiator.userId`. The
owner-verification list of the command catalog names them.

#### Scenario: Staff initiator

- **WHEN** a consumer receives an augmentation command whose initiator is not a user
- **THEN** it refuses it as every owner-scoped command

### Requirement: Roll payload

`RollItemAugmentationCommand` SHALL carry `characterId`, `itemId`, `itemTemplateId`, `lifeStoneItemId`,
`lifeStoneItemTemplateId` (all `long`), `acceptedGameFee` (`Fee`, nullable: the `gameFee` the player agreed to, `null`
when the app showed none), `ownerVerified` (`boolean`, absent reads `false`), `deadline` (`Instant`), `idempotencyKey`
(`UUID`, stable across retries) and `initiator`.

#### Scenario: Template seen by the app

- **WHEN** the item's template is not `itemTemplateId`, or the stone's is not `lifeStoneItemTemplateId`
- **THEN** the host answers `ITEM_NOT_FOUND` or `MATERIAL_NOT_FOUND` respectively

### Requirement: Payload validation

The constructors SHALL reject a non-positive id, `itemId = lifeStoneItemId`, and a `null` `deadline`,
`idempotencyKey` or `initiator`. The host re-validates, since Gson bypasses the constructor, and answers
`VALIDATION_FAILED` without a reason.

#### Scenario: Same instance as item and stone

- **WHEN** a payload names one instance as both `itemId` and `lifeStoneItemId`
- **THEN** the constructor rejects it and a host receiving it answers `VALIDATION_FAILED`

### Requirement: Roll result

`RollItemAugmentationResult` SHALL carry `outcome` (`AugmentationRollOutcome`), `previousAugmentation`
(`ItemAugmentation`, nullable: the item's augmentation before the roll), `augmentation` (`ItemAugmentation`: what the
roll drew), `appFee` and `gameFee` (`Fee`, nullable: what was charged), and the item rows of the roll. The constructor
rejects a `null` `outcome`, `augmentation` or list.

#### Scenario: Roll on a clean item

- **WHEN** a roll runs on an item without an augmentation
- **THEN** `outcome = APPLIED`, `previousAugmentation = null`, and the item row carries `augmentation`

#### Scenario: Roll on an augmented item with the browse mode

- **WHEN** a roll runs on an augmented item on a build with the browse mode
- **THEN** `outcome = CANDIDATE`, the item row keeps `previousAugmentation`, and `augmentation` is the candidate

### Requirement: Empty draw

A roll whose draw yields no option SHALL be refused with `LIFE_STONE_NOT_APPLICABLE` before anything is spent, as the
engine refuses it before its own spend; a host never answers a successful roll without an augmentation.

#### Scenario: Group without outcomes

- **WHEN** the engine's draw for the pair yields no option
- **THEN** the roll answers `LIFE_STONE_NOT_APPLICABLE` and nothing is spent

### Requirement: Item rows of a result

The roll result SHALL carry `items` (`List<ItemDbDto>`: the rows after the roll of every item it changed or created,
the stone, material and fee remainders included), `deletedItemIds` (`List<Long>`: exhausted stacks), `received`
(`List<ReceivedItem>`, normally empty) and `observedAt` (host time of the rows). The rows are the ones db-sync
publishes; the platform orders them against CDC by `observedAt`.

#### Scenario: Last stone used

- **WHEN** the roll spends the last life stone of its stack
- **THEN** the stone's instance id is in `deletedItemIds`

### Requirement: Roll outcome

`AugmentationRollOutcome` SHALL be a closed list: `APPLIED` (the drawn augmentation is on the item) and `CANDIDATE`
(it waits for the apply, the item keeps its augmentation). Which one a roll gives is the engine's: a build without the
browse mode refuses a roll on an augmented item with `ALREADY_AUGMENTED`; a build whose re-roll replaces the
augmentation at once answers `APPLIED` with `previousAugmentation` set. A new roll mode is a new value, by the api,
platform, host order.

#### Scenario: Build without the browse mode

- **WHEN** a High Five host receives a roll for an augmented item
- **THEN** it refuses with `ALREADY_AUGMENTED` before anything is spent

#### Scenario: Build that replaces in place

- **WHEN** a build whose re-roll replaces the augmentation rolls an augmented item
- **THEN** the outcome is `APPLIED`, `previousAugmentation` is the replaced one, and there is no candidate to apply

### Requirement: Unknown tokens at a consumer

A consumer that reads an `outcome` or a refusal reason it does not know SHALL treat the answer as `OUTCOME_UNKNOWN`.

#### Scenario: Unknown outcome at a consumer

- **WHEN** a consumer reads an `outcome` constant newer than its api
- **THEN** it treats the result as `OUTCOME_UNKNOWN` and never resends the command

### Requirement: Check payload

`CheckRollItemAugmentationCommand` SHALL carry `characterId`, `lifeStoneItemId` with `lifeStoneItemTemplateId` (`Long`,
both or none), `itemId` with `itemTemplateId` (`Long`, both or none), `ownerVerified` (`false` from the platform),
`deadline` and `initiator`, with at least one pair set. It is read-only for the game: no `idempotencyKey`, nothing
spent, no receipt.

#### Scenario: Neither pair

- **WHEN** a check carries neither the stone nor the item pair
- **THEN** the constructor rejects it and a host answers `VALIDATION_FAILED`

### Requirement: Check entries

`CheckRollItemAugmentationResult` SHALL carry `entries`: the pairs the engine's own pre-roll check accepts now, every
item of the character the stone fits (stone set), every life stone stack of the character that fits the item (item
set), or at most the one pair (both set). `entries` is empty when nothing fits, never `null`.

#### Scenario: Item picked, stones listed

- **WHEN** the check carries only the item pair
- **THEN** the entries are every life stone stack of the character the engine accepts for that item now

### Requirement: Entries filtered by applicability

Check entries SHALL be filtered by applicability only (item, stone, character level and state), never by
affordability: materials and `gameFee` show the cost, and a roll the character cannot pay answers
`NOT_ENOUGH_MATERIALS` or `INSUFFICIENT_FEE`.

#### Scenario: Pair the character cannot afford

- **WHEN** the character holds the stone but not the materials of one roll
- **THEN** the pair is an entry with its `materials`, and a roll of it answers `NOT_ENOUGH_MATERIALS`

### Requirement: Check on a missing item or stone

As the attribute check does, a check SHALL answer an item the character does not have (or whose template is not
`itemTemplateId`) with empty `entries` and no candidate, and a stone the character does not have (or whose template is
not `lifeStoneItemTemplateId`, or that is no life stone) with `MATERIAL_NOT_FOUND`.

#### Scenario: Pair that does not fit

- **WHEN** the check carries both pairs and the engine refuses the pair, or the item is not the character's
- **THEN** `entries` is empty and no refusal is sent

#### Scenario: Stone gone

- **WHEN** the check carries a stone pair the character no longer holds
- **THEN** the host answers `MATERIAL_NOT_FOUND`

### Requirement: Check entry shape

`AugmentationRollEntry` SHALL carry `itemId`, `itemTemplateId`, `lifeStoneItemId`, `lifeStoneItemTemplateId`,
`materials` (`List<AugmentationMaterial>`, empty when none), `gameFee` (`Fee`, nullable: the engine's charge for one
roll, `null` when none), `outcome` (what a roll of the pair gives) and `augmentation` (`ItemAugmentation`, nullable: on
the item now). No entry carries an outcome chance.

#### Scenario: Essence fee item

- **WHEN** an Essence host checks a pair whose variation fee asks for an item and adena
- **THEN** the item is one `AugmentationMaterial` and the adena is the entry's `gameFee`

### Requirement: Check candidate

`CheckRollItemAugmentationResult` SHALL carry `candidate` (`AugmentationCandidate`, nullable): the character's valid candidate, in
either check mode and whatever life stones the character holds; otherwise `null`. `AugmentationCandidate` carries `itemId`, `itemTemplateId`, `previousAugmentation`
(`ItemAugmentation`, nullable) and `augmentation` (`ItemAugmentation`: the pending one).

#### Scenario: Pending candidate shown again without stones

- **WHEN** the roll that made a valid candidate spent the character's last life stone and the app reopens the item
- **THEN** `entries` is empty and `candidate` carries the pending augmentation, so the app restores the browse view
  without its own copy

### Requirement: Augmentation material

`AugmentationMaterial` SHALL carry `itemTemplateId` and `itemTemplateCount` (`long`, positive): one item a roll spends
besides the life stone. It is not a fee: fees travel as `Fee` under `appFee` / `gameFee`.

#### Scenario: High Five gemstones

- **WHEN** a High Five host checks a pair on a grade that spends gemstones
- **THEN** the gemstone template and its count are one `AugmentationMaterial`

### Requirement: Apply payload and result

`ApplyItemAugmentationCommand` SHALL carry `characterId`, `itemId`, `itemTemplateId`, `candidate` (`ItemAugmentation`
the player saw), `ownerVerified`, `deadline`, `idempotencyKey` and `initiator`, validated as the roll.
`ApplyItemAugmentationResult` SHALL carry `previousAugmentation`, `augmentation` (equal to `candidate`), `items` and
`observedAt`. Apply charges no fee.

#### Scenario: Candidate applied

- **WHEN** the character's valid candidate equals `candidate`
- **THEN** the item carries `candidate`, `previousAugmentation` is the old one, and the candidate is gone

#### Scenario: Candidate replaced meanwhile

- **WHEN** another roll replaced the candidate after the player saw it
- **THEN** the host refuses with `CANDIDATE_CHANGED`, nothing changes on the item, and the newer candidate stays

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

### Requirement: Refusal statuses

The reasons SHALL map to statuses: `ITEM_NOT_FOUND`, `MATERIAL_NOT_FOUND` are `NOT_FOUND`; `ITEM_LOCKED`,
`CHARACTER_BANNED`, `CHARACTER_JAILED` are `FORBIDDEN`; `OUTCOME_UNKNOWN` is `INTERNAL_ERROR` and final; every other
reason is `INVALID_STATE`. A missing character is `NOT_FOUND` without a reason. `COMMAND_EXPIRED`, `VALIDATION_FAILED`,
`UNSUPPORTED_COMMAND` and `UNAVAILABLE` (transient, retryable) come from the command transport, not from this enum.

#### Scenario: Unknown outcome

- **WHEN** a host answers `OUTCOME_UNKNOWN`
- **THEN** the platform never resends the command

### Requirement: Transport rejections while the world is not restored

A host MAY answer an `INVALID_STATE` transport rejection with a code outside `ItemAugmentationRefusalReason` (such as
`RESTORE_IN_PROGRESS`) while its world is not restored, before anything is spent. Consumers SHALL treat such a
rejection as retryable; the refusal enum does not change.

#### Scenario: Command during the world restore

- **WHEN** a roll arrives while the host is still restoring its world
- **THEN** the host may answer `INVALID_STATE` with code `RESTORE_IN_PROGRESS`, nothing is spent, and the consumer may
  retry later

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

### Requirement: Candidate store table

The adapter SHALL own `l2nx_augmentation_candidates` (`nx-gs-db-migrations`, formatted SQL, a `dbms:` changeset per
engine family where they differ), one row per character: `character_id` (key), `item_id`, `item_template_id`,
`life_stone_item_template_id` (the stone of the roll, which a build such as Essence keeps with the augmentation),
`previous_option1_id`, `previous_option2_id` (nullable), `option1_id`, `option2_id` (nullable), `roll_key` (the roll's
`idempotencyKey`) and `rolled_at`.

#### Scenario: Fresh database

- **WHEN** a game server migrates its schema on start
- **THEN** the table exists on PostgreSQL, MariaDB and MySQL alike

### Requirement: Candidate store API

The host SHALL reach the table only through `NxAdapter.augmentationCandidates()` (`NxAugmentationCandidates`):
`put(Connection, candidate)` (upsert by character), `find(characterId)` (one read), `delete(Connection, characterId)`,
`deleteIfRollKey(Connection, characterId, rollKey)` (deletes only the row of that roll) and `pruneOld(age)`. Methods taking
a `Connection` join the host's transaction. The store holds no game rule.

#### Scenario: Second roll replaces the first

- **WHEN** a host stores a candidate for a character that already has one
- **THEN** the row holds the new candidate and its `roll_key`; the earlier candidate is gone

#### Scenario: Failure path of an older roll

- **WHEN** a host settles a failed roll with `deleteIfRollKey` after a newer roll replaced the row
- **THEN** the newer row stays

### Requirement: Candidate store before migration

Every call of `NxAugmentationCandidates` SHALL throw until `migrateSchema()` succeeded in this JVM; there is no no-op
store, and a host test uses a fake.

#### Scenario: Store before migration

- **WHEN** a host calls the store before `migrateSchema()` succeeded
- **THEN** the call throws; it is never a silent no-op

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

### Requirement: Apply against the stored candidate

An embedded host's apply SHALL answer `CANDIDATE_CHANGED` when there is no valid row, and also when its `candidate`
differs from a valid row, which it keeps: an old screen or a second device never destroys a paid candidate. A refusal
for the character's state (sitting, a store or trade open, an item lock, actions disabled, busy) never deletes a row.

#### Scenario: Apply with an older candidate

- **WHEN** the player rolled C1 and then C2, and an apply carries C1
- **THEN** the host answers `CANDIDATE_CHANGED` and C2 still applies

#### Scenario: Refused for the character's state

- **WHEN** an apply of a valid candidate is refused with `ITEM_LOCKED`
- **THEN** the row stays and a later apply can succeed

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

### Requirement: Refusal before spending

Every refusal SHALL come before anything is spent: the data checks, the engine's pre-roll check, the materials and the
fees run under the same inventory lock as the roll, so a racing second command sees the first one's result.

#### Scenario: Double click

- **WHEN** two rolls with two keys arrive for the last stone of a stack
- **THEN** the second runs after the first under the lock and answers `MATERIAL_NOT_FOUND`

#### Scenario: Fee refused before anything is spent

- **WHEN** the character holds the stone and the materials but not the `appFee` of one roll
- **THEN** the host answers `INSUFFICIENT_FEE` with the required `appFee`, and nothing is spent

### Requirement: appFee of the roll

With `app.character.item-augmentation.roll-fee.enabled = true` an embedded host SHALL take the fee for every roll,
whatever it draws, after its outcome is known, and check before the packets that the character can pay it on top of the
life stone, the materials and the `gameFee`. Apply, check and an
outcome the game left unknown charge nothing. A fee item the host does
not know or that is not stackable refuses with `FEATURE_DISABLED` and one ERROR per rules version.

#### Scenario: Roll with the fee on

- **WHEN** the roll fee is 10000 adena and a roll runs
- **THEN** the result's `appFee` is 10000 adena whatever the roll drew

### Requirement: gameFee of the roll

`gameFee` SHALL be the engine's own price of the roll, never counted as an `appFee`. It is charged only when
`acceptedGameFee` names the same item template and a count not below it; otherwise the roll answers `GAME_FEE_REQUIRED`
with the required `gameFee`, nothing spent.

#### Scenario: Re-roll with a gameFee

- **WHEN** a roll on an augmented item costs 95000 adena by the engine and `acceptedGameFee` is 95000 adena
- **THEN** the roll runs and the result's `gameFee` is 95000 adena

#### Scenario: gameFee raised

- **WHEN** the engine's `gameFee` is above `acceptedGameFee`
- **THEN** the host answers `GAME_FEE_REQUIRED` with the required `gameFee`, nothing spent

#### Scenario: Other fee item

- **WHEN** `acceptedGameFee` names another item template than the engine's `gameFee`, whatever its count
- **THEN** the host answers `GAME_FEE_REQUIRED` with the required `gameFee`, nothing spent

### Requirement: Apply write order

An embedded host SHALL record each apply under its `idempotencyKey`: the receipt claim, the augmentation write, then the
row delete and the receipt `OK`.

#### Scenario: Apply settled

- **WHEN** an apply of a valid candidate completes
- **THEN** the item carries the candidate, the row is gone and the receipt is `OK`

### Requirement: Failed roll and retry

A roll refused with nothing spent SHALL settle its receipt `FAILED`. A retry with the same key answers the recorded
result.

#### Scenario: Retry of a finished roll

- **WHEN** the platform resends a roll whose receipt is `OK`
- **THEN** the host answers the recorded result, its candidate expiry included, and rolls nothing

### Requirement: Deadline

The deadline SHALL be checked only before the host acts. Once the roll or the apply may have started the host answers
the real outcome even past the deadline, never `COMMAND_EXPIRED`.

#### Scenario: Late answer

- **WHEN** the deadline passes while the roll runs
- **THEN** the host answers the roll's real result

### Requirement: Headless host

A headless host (nx-pulse) SHALL run the commands in the character's headless session after its inventory mirror gate:
the roll as the client's refine request, the apply as its apply-variation request in the same session. The check comes
from the server's answers to the client's confirm requests where the protocol has them (High Five), and from the
session's inventory mirror with the build's cost data where it does not (557).

#### Scenario: Confirm answers on High Five

- **WHEN** a headless host on a High Five profile checks a pair
- **THEN** the materials come from the server's answer to the confirm request

### Requirement: Headless candidate

A headless host SHALL keep one candidate copy per session, as the server does: any roll request it sends clears it, and
a refusal for the character's state keeps it. Apply with no headless session answers `NO_HEADLESS_SESSION`; a new
session starts with no candidate, so an apply of a candidate from an earlier session answers `CANDIDATE_CHANGED`.

#### Scenario: Session lost before the apply

- **WHEN** the headless session ended after a roll gave a candidate and a new session started
- **THEN** the apply answers `CANDIDATE_CHANGED`

#### Scenario: No session

- **WHEN** an apply arrives while the character has no headless session
- **THEN** the host answers `NO_HEADLESS_SESSION`

#### Scenario: Apply refused for the character's state

- **WHEN** the server refuses an apply because the character is sitting
- **THEN** the host keeps its candidate copy and answers `ACTIONS_DISABLED`

### Requirement: Headless limits

A headless host SHALL answer `UNSUPPORTED_COMMAND` for all three commands, clean items included, until the life stone catalog
(nx-gamedata, gd-sync) carries the build's per-target-group materials and `gameFee` (stage 7, l2nx/nx-pulse#48); the
build codec carries only the protocol. A session that ends after the roll request reached the game answers
`OUTCOME_UNKNOWN`.

#### Scenario: Headless rail

- **WHEN** a headless host runs an augmentation command
- **THEN** it keeps no outcome store (dedup by `Correlation-Id`), allows one operation per session (`CHARACTER_BUSY`),
  and has no settings switch and no `appFee`

#### Scenario: Profile without the cost data

- **WHEN** the catalog has no materials and `gameFee` for the build of a headless tenant
- **THEN** every augmentation command answers `UNSUPPORTED_COMMAND` and no packet is sent

#### Scenario: Session lost after the request

- **WHEN** the session ends after the roll request reached the game
- **THEN** the host answers `OUTCOME_UNKNOWN`

### Requirement: App settings keys

The app settings file SHALL carry `app.character.item-augmentation.enabled` (boolean, default `false`; off:
`FEATURE_DISABLED`) and the fee triple `app.character.item-augmentation.roll-fee.enabled` (default `false`),
`.item-template-id` and `.item-template-count`; `enabled = true` requires both values.

#### Scenario: Default file

- **WHEN** a server's file does not set the keys
- **THEN** every command answers `FEATURE_DISABLED`

### Requirement: Settings snapshot group

The snapshot SHALL carry the keys as the nullable group `character.itemAugmentation` (`ItemAugmentationSettings
{ enabled, rollFee }`, `rollFee` as `FeeSettings`, always present inside the group). The host reads them as
`ItemAugmentationRules` on `CharacterRules.itemAugmentation()`, `rollFee()` as `FeeRules`.

#### Scenario: Host on an older adapter

- **WHEN** a host's adapter predates the group
- **THEN** the snapshot has `itemAugmentation = null`, read as "no augmentation from the app on this server"

### Requirement: Owner verification

An embedded host SHALL relax only the device-bound item lock with `ownerVerified = true`. The check carries `false` and
spends nothing; a headless host ignores the field.

#### Scenario: Locked item without verification

- **WHEN** the item is under a device-bound lock and the roll carries `ownerVerified = false`
- **THEN** the host answers `ITEM_LOCKED`, nothing spent

### Requirement: Candidate lifetime

A candidate SHALL be applicable only for the server's candidate lifetime after its roll: the app settings key
`app.character.item-augmentation.candidate-ttl-seconds` (integer 30 to 3600, default 300), read by the host as
`ItemAugmentationRules.candidateTtl()`. Each roll is a new candidate with its own roll time, so browsing keeps the
latest candidate alive. The settings snapshot does not carry the key: the replies carry each candidate's expiry.

#### Scenario: App closed with a candidate

- **WHEN** the player rolled a candidate, closed the app and came back after the lifetime
- **THEN** the check shows no candidate and the apply answers `CANDIDATE_CHANGED`

#### Scenario: Browsing

- **WHEN** the player keeps rolling with pauses shorter than the lifetime
- **THEN** the latest candidate applies

#### Scenario: Lifetime out of range

- **WHEN** a file sets `candidate-ttl-seconds` to 10
- **THEN** the whole file is rejected, as for any invalid value

### Requirement: Candidate expiry on the wire

`RollItemAugmentationResult` SHALL carry `candidateExpiresAt` (`Instant`, nullable), present exactly when
`outcome = CANDIDATE`, and `AugmentationCandidate` SHALL carry `expiresAt` (`Instant`, required); both are the
candidate's roll time plus the server's candidate lifetime.

#### Scenario: Roll with a candidate

- **WHEN** a roll answers `CANDIDATE`
- **THEN** `candidateExpiresAt` is set, and a roll answering `APPLIED` carries `null`

#### Scenario: Check after the lifetime

- **WHEN** the app reopens the item after the candidate's `expiresAt`
- **THEN** `candidate` is `null`

### Requirement: Candidate roll time

`AugmentationCandidateRow` SHALL carry `rolledAt` (`Instant`, required, whole seconds: the row drops a fraction, since
`rolled_at` keeps none on MariaDB and MySQL): the host writes its clock at the roll, the store keeps it in `rolled_at`
and `find` returns it.

#### Scenario: Row read back

- **WHEN** a host puts a row and finds it again
- **THEN** `rolledAt` is the value the row was built with, in whole seconds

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

## Decisions

### Candidate store

- **Adapter-owned table, not host storage.** The candidate of an embedded host must survive the daily game server
  restart: the life stone, the materials and the fees are already spent when it exists. An adapter-owned table gives
  every host and every tenant the store ready, as `l2nx_command_receipts` does. Rejected: a host table through the host's
  own changelog (every tenant rebuilds the same store); host memory (a restart wipes a paid candidate); the roll receipt
  alone (a receipt cannot answer "which roll of this character is the latest").
- **One row per character, not per item.** The engine keeps one pending variation per player and every roll replaces or
  clears it; a per-item store would let the app hold candidates the client cannot. Keyed by character, a
  roll on any item replaces the row by construction.
- **The row binds the item's template and the stone's template.** Object ids are reused after an item is destroyed, so
  the template makes validity exact; the stone's template is stored now because a build such as Essence keeps the
  mineral with the augmentation, and a column added later would be a second db-migrations bump for every host.
- **The row is written after the roll and proves the payment** (owner, 2026-12-19). The options are known only from the
  server's reply, so the apply needs no roll receipt. The price: a crash between the spend and the write leaves a paid
  roll with no candidate, answered `OUTCOME_UNKNOWN`. It was: the row before the spend, the receipt deciding. Rejected:
  a hook into the engine before the spend.
- **The previous row goes right before the spend**, in the engine, for the client and the app alike. A refused roll gives
  no new candidate, so it leaves the old one; two paid candidates never exist at once.
- **The app's candidate is never left in the character's memory, the window's one blocks the app roll.** Where a candidate
  lies tells whose it is. Rejected: replacing the window's candidate, which the player has paid for.
- **Stale rows die, valid rows survive a mismatched apply.** One validity rule serves check and apply; a stale row is
  deleted, a valid one is kept when the apply carries another candidate (an old screen or a second device), as the
  engine keeps its pending variation on an option mismatch. `deleteIfRollKey` keeps a newer row safe from the
  apply of an older one.
- **A candidate lives one browsing run: `candidate-ttl-seconds` (default 5 minutes) from its roll.** A player who
  leaves with a good candidate in the app could otherwise roll again in the game (window 557) and pick the better of
  two; the lifetime limits the choice to the run in progress. It slides: every roll writes a new row with a new
  `rolledAt`. The host decides on its own clock from the stored `rolledAt`, never from a time the platform sends; an
  expired row answers `CANDIDATE_CHANGED`, so there is no new refusal code. The roll and check replies carry the expiry
  for the app's timer. Rejected: a fixed 30-day retention (left the abuse open), an end on app close (the host cannot
  see the app). `pruneOld(age)` takes the same lifetime and keeps a row whose roll receipt is open.

### Execution on an embedded host

- **The client's packets, not a path of its own** (owner, 2026-12-19). It was: the command called the engine, and a
  resolver settled a crash from item rows, which held the character's mail, stores and transfers meanwhile. Rejected:
  keeping it, a second copy of the engine's order and rules.
- **A character that trades or fishes is refused with `CHARACTER_BUSY`** (owner, 2026-12-19), the same in the game and in
  an app session, as the game itself forbids it. Rejected: running the command without stopping the session.

### Wire shape

- **Java 8 classes with builders**, as every command of the family `item.*`; no records, no Lombok.
- **`AugmentationRollOutcome` is an enum, not a boolean**, so a build with another roll mode adds a value by the usual
  api, platform, host order instead of a breaking change. A build that replaces in place already fits as `APPLIED`
  with `previousAugmentation` set.
- **The candidate is a top-level field of the check result**, not a field of each entry: an entry exists per fitting
  stone, and a player who spent the last stone must still see and apply the candidate.
- **Entries are filtered by applicability, not affordability**, so every build gives the same list; the cost is shown
  and the roll refuses what the character cannot pay.
- **Materials are a list of `AugmentationMaterial`**, not a gemstone pair: High Five spends gemstones by grade, Essence
  spends the `VariationFee` item, some builds spend none.
- **`gameFee` is any charge of the engine for the roll, nullable**: High Five takes none, Essence takes adena on every
  roll, other builds take adena on a re-roll only. Consent compares the item template and the count.
- **`ItemAugmentation` is unchanged.** Options are reported compacted in order, an augmentation with no option as
  none, so the primitive `option1Id` holds for every build.
- **No `RESTORE_IN_PROGRESS` in the refusal enum.** The enchant and attribute enums have none. A host that gates
  commands on its world restore answers a transport-level `INVALID_STATE` rejection with that code, retryable, outside
  the enum.
- **An empty draw is a refusal.** The engine refuses a draw with no option before its spend, so the roll result's
  `augmentation` is never `null`; the host answers `LIFE_STONE_NOT_APPLICABLE`.

### Headless hosts

- **Two check sources.** The server's answers to the client's confirm requests where the protocol has them (High
  Five); the inventory mirror with the build's cost data where it does not (557).
- **Closed until the cost data exists.** Without the per-pair materials and `gameFee` the player cannot consent to a
  price, and Essence charges on a clean item too, so all three commands answer `UNSUPPORTED_COMMAND`, clean items
  included.
- **The cost data is catalog data.** It comes later as an additive nullable per-target-group cost on `LifeStone`
  (gd-sync), its own change in nx-pulse onboarding stage 7; no cost table in nx-pulse code. Issue: [l2nx/nx-pulse#48](https://github.com/l2nx/nx-pulse/issues/48).

## Out of scope

- Removing an augmentation from the app (`RequestRefineCancel`): browsing covers changing an augmentation; removal is
  its own mechanic with its own prices.
- Outcome chances on the command wire or in the app: the owner decided the app shows none (2026-12-17); the gd catalog
  keeps them for other readers.

## Threat model

Attacker and scope: capability `app/augmentation` of nx-gameservers. Here: the store is written only by the host process, and a candidate is never
taken from the wire; apply compares the command's candidate with the host's own row.
