## ADDED Requirements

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

## MODIFIED Requirements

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

### Requirement: Candidate retention

`pruneOld(age)` SHALL delete rows whose `rolled_at` is older than `age` and whose roll receipt is settled or gone; a
row whose roll receipt is still open is kept, so the resolver can settle that roll. An embedded host prunes with the
server's candidate lifetime.

#### Scenario: Expired candidate

- **WHEN** a row's `rolled_at` is older than the age, its roll receipt is `OK` and the prune ran
- **THEN** the row is gone and a later apply answers `CANDIDATE_CHANGED`

#### Scenario: Roll still held open

- **WHEN** a row is older than the age and its roll receipt is still open
- **THEN** the prune keeps it

### Requirement: Candidate validity

An embedded host SHALL judge a stored row by one rule, shared by check and apply and evaluated under the inventory lock:
the row is valid when its `character_id` is the command's character, the item `item_id` is still in that character's
possession with template `item_template_id`, the item's augmentation equals the row's previous options, the roll
receipt of `roll_key` is `OK`, and the candidate lifetime has not passed since `rolledAt`. A row failing any of these is stale.

#### Scenario: Stale row

- **WHEN** a check or an apply finds a stale row
- **THEN** the check does not return it and stays read-only, and the apply deletes it (a next roll or `pruneOld` removes
  it too)

#### Scenario: Roll receipt still open

- **WHEN** the roll receipt of the row is still open
- **THEN** the character is held and the command is refused before the rule runs, so the row stays

#### Scenario: Item left and came back

- **WHEN** the item moved to another character and back with its augmentation unchanged
- **THEN** the row is valid and the candidate still applies

#### Scenario: Object id reused

- **WHEN** the item was destroyed and a new item of another template got its object id
- **THEN** the row is stale, the check shows no candidate and the apply answers `CANDIDATE_CHANGED`
