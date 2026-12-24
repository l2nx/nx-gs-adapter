# app/mail-command Specification

## Purpose

What a player does with the mail of their character from the platform: send, accept, return, cancel, delete, read. The
contract requires only what a game client sees, so a host inside the server and a headless client fill it the same way.
Game rules belong to the server; a refusal names a reason and means that nothing was spent; a spend without a proven
result is an unknown outcome. `SendMailCommand`, a system mail, is not part of it.

Parent: `app/mail`

## Requirements

### Requirement: Command family

The api SHALL ship `SendPlayerMailCommand`, `AcceptMailCommand`, `ReturnMailCommand`, `CancelMailCommand`,
`DeleteMailCommand` and `ReadMailCommand` in `api.kafka.commands.mail`, owner-scoped, with `long characterId` naming the
character that acts. The first four carry `ownerVerified`, `deadline` and `idempotencyKey`; delete and read change only a
flag and are idempotent without them.

#### Scenario: A host without mail

- **WHEN** a host with no handler receives one of them
- **THEN** it answers `UNSUPPORTED_COMMAND`

### Requirement: Mail reference

A command on an existing mail and every lifecycle event SHALL name it by `MailRef {long mailId, Instant expiresAt}`. The
id MUST stay the same for the whole life of the mail and MAY be reused after it. `MailRef` SHALL own the only comparison:
Unix seconds of `expiresAt`, capped at the maximum of `int`.

#### Scenario: The id belongs to a newer mail

- **WHEN** the live mail under `mailId` has another expiry
- **THEN** the host answers `MAIL_NOT_FOUND` and sends no packet

#### Scenario: Expiry after 2038

- **WHEN** one side holds the real expiry and the other the capped one of a packet
- **THEN** the two are equal

### Requirement: Send payload

`SendPlayerMailCommand` SHALL carry `receiverName`, nullable `receiverCharacterId`, `title`, nullable `body`, `items`
(`PlayerMailItem {long itemId, long itemTemplateId, long count}`), nullable `adena` and nullable `codAdena`. `items` hold no
adena stack, no duplicate id and only positive counts; a host SHALL refuse a list its game would silently empty before any
packet. The result SHALL carry `mailId` and the nullable `gameFee` and `appFee`.

#### Scenario: The name moved to another character

- **WHEN** `receiverCharacterId` is set, the host can resolve names, and the name belongs to another character
- **THEN** the host answers `RECEIVER_NOT_FOUND`

#### Scenario: A host that sees only names

- **WHEN** the host cannot check the id
- **THEN** it ignores the id

### Requirement: Accept payload

`AcceptMailCommand` SHALL carry `mail`, nullable `codAdena` (the cash on delivery the player agreed to, `null` for none)
and nullable `acceptedGameFee`. The host SHALL refuse before any packet when the mail asks another amount, or when the
game's fee is above the consent. The result SHALL carry the received items and the nullable fees.

#### Scenario: Another amount

- **WHEN** the live mail asks a cash on delivery other than `codAdena`
- **THEN** the host answers `COD_CHANGED` with the live amount and nothing is charged

#### Scenario: Fee above the consent

- **WHEN** the game charges a fee and `acceptedGameFee` is absent or lower
- **THEN** the host answers `GAME_FEE_REQUIRED` with the fee under `gameFee`

### Requirement: Return, cancel and delete

`ReturnMailCommand` and `CancelMailCommand` SHALL carry `mail`; `DeleteMailCommand` SHALL carry `mail` and
`MailDeletionSide side`. A host SHALL decide before the packet what the game answers with silence: a system mail or one
without attachments is `MAIL_NOT_RETURNABLE`, a delete with attachments is `MAIL_HAS_ATTACHMENTS`, a mail this side already
deleted is `OK`. In a returned mail the character is always the receiver. Delete and read answer `OK` only after the stored
flag was read back.

#### Scenario: Cancel after the receiver took the items

- **WHEN** the attachments are gone
- **THEN** the host answers `MAIL_ALREADY_ACCEPTED`

### Requirement: Outcome

A refusal SHALL mean that nothing was spent or moved. After a refusal or silence of the game the host SHALL compare the
mail, its attachments and the character's items, by template and count, with the state before the packet: unchanged is a
refusal, changed or not provable is `OUTCOME_UNKNOWN`, which is never executed again under the same key.

#### Scenario: A dropped packet

- **WHEN** the server dropped the packet before its handler
- **THEN** the host answers `CHARACTER_BUSY`

#### Scenario: The server stopped in the middle

- **WHEN** the server stops after the packet and before the result is stored
- **THEN** a repeat of the key answers `OUTCOME_UNKNOWN`

### Requirement: One execution per key

Send, accept, return and cancel SHALL run at most once per `idempotencyKey`. The host checks the deadline, then the key,
and records the key durably before the packet. A repeat of a finished command returns its stored result. A repeat of one
whose end was not recorded is `OUTCOME_UNKNOWN`; nothing is run or refunded again without a proof.

#### Scenario: The server stopped after the packet

- **WHEN** the key is recorded without a result, and the command comes again
- **THEN** the host answers `OUTCOME_UNKNOWN` and sends no packet

### Requirement: Fees of a mail command

`gameFee` SHALL be what the game itself charged, never the larger consent. `appFee` is the host's own fee for send and
accept: the host checks before the packet that the character can pay it on top of the game's costs, and charges it only
after the action succeeded.

#### Scenario: The application fee is not covered

- **WHEN** the character can pay the game but not the application fee on top
- **THEN** the host answers `INSUFFICIENT_FEE` with `appFee` and sends no packet

### Requirement: Refusal reasons

The family SHALL share one enum `MailRefusalReason` and one `MailRefusal` with the extension keys. A reason SHALL always
travel with one `CommandStatus`, named in the enum's javadoc.

#### Scenario: An unknown token

- **WHEN** a consumer of an older api meets a reason it does not know on a command that spends or moves
- **THEN** it treats the outcome as unknown, never as a refusal

### Requirement: Reasons about the request and the parties

`NOT_FOUND` SHALL carry `MAIL_NOT_FOUND` and `RECEIVER_NOT_FOUND`; `FORBIDDEN`: `CHARACTER_BANNED`, `CHARACTER_JAILED`,
`ITEM_LOCKED`, `TRANSACTIONS_FORBIDDEN`, `RECEIVER_BLOCKED_SENDER`, `RECEIVER_GM_ONLY`; `VALIDATION_FAILED`: `SELF_SEND`,
`COD_REQUIRES_ITEMS`, `TOO_MANY_ATTACHMENTS`, `TEXT_TOO_LONG`, `ITEM_NOT_MAILABLE`.

#### Scenario: An item that cannot be mailed

- **WHEN** the host knows which item the game refused
- **THEN** the refusal carries its id under `itemId`

### Requirement: Reasons about the state of the mail

`INVALID_STATE` SHALL carry `NO_ATTACHMENTS`, `MAIL_ALREADY_ACCEPTED`, `MAIL_HAS_ATTACHMENTS`, `MAIL_NOT_RETURNABLE`,
`COD_CHANGED` and `MAILBOX_FULL`.

#### Scenario: A full mailbox

- **WHEN** the host knows whose mailbox is full
- **THEN** `MAILBOX_FULL` carries it under `side`, which is absent when unknown

### Requirement: Reasons about the character

`INVALID_STATE` SHALL also carry `NOT_ENOUGH_ADENA`, `ADENA_OVERFLOW`, `INVENTORY_FULL`, `INSUFFICIENT_FEE`,
`GAME_FEE_REQUIRED`, `NOT_IN_PEACE_ZONE`, `LEVEL_TOO_LOW`, `STORE_OPEN`, `TRADE_OPEN`, `ACTIONS_DISABLED`,
`CHARACTER_BUSY`, `RECEIVE_FORBIDDEN`, `MAIL_DISABLED` and `FEATURE_DISABLED`.

#### Scenario: Numbers of a refusal

- **WHEN** a refusal depends on an amount the host knows
- **THEN** it carries `requiredAdena` and `availableAdena`, `requiredSlots` and `freeSlots`, `gameFee`, `appFee` or `codAdena`

### Requirement: Pause between mails

A host whose game enforces a pause between two mails SHALL answer `RATE_LIMITED` with `MAIL_SEND_TOO_SOON`.

#### Scenario: Two mails in a row

- **WHEN** the game says the previous mail was sent too recently
- **THEN** nothing is spent and the reason is `MAIL_SEND_TOO_SOON`

### Requirement: Mail events carry what is known

`MailSentEvent` SHALL carry `MailRef mail`, nullable `sentAt`, nullable `MailType type`, `returned`, `sender` and
`receiver` (`MailParty` with nullable id and name), nullable `title` and nullable `MailContent content` (`body`,
`attachments`, `codAdena`). `content = null` means not known yet, empty `attachments` means none, `sentAt = null` means the
mail was seen, not its sending, `returned = false` also stands for not known.

#### Scenario: An unopened mail

- **WHEN** a headless host sees a mail only in the list
- **THEN** it sends the event with `content = null`

### Requirement: Sender of a mail event

`type` SHALL tell a system mail from a player's; its sender has no id, and its name is the author the mail was created
with, `null` when it has none, never a placeholder the client shows.

#### Scenario: A returned mail

- **WHEN** a mail came back to its sender
- **THEN** `returned = true` and `type = PLAYER`, whatever sender code the server uses

#### Scenario: A system mail

- **WHEN** the sender is not a character
- **THEN** `type = SYSTEM` and `sender.characterId = null`

### Requirement: A mail event may be repeated with more facts

A host MAY send `MailSentEvent` again for the same mail under a new `eventId`. A consumer SHALL notify about a mail or
count it once per server and `MailRef`.

#### Scenario: Content learned later

- **WHEN** the event of a known mail comes again with its content
- **THEN** the player gets no second notification

### Requirement: Transition events

The other five events SHALL carry `MailRef mail`; ids of characters and the new item id in them are nullable. Every event
SHALL be built before the host frees the mail.

#### Scenario: A deleted row

- **WHEN** deleting a mail removes its row on the host
- **THEN** the event still carries the mail's expiry

### Requirement: Events of every path

A host SHALL publish the event of a transition whichever path caused it: the game client, a command, or the expiry of the
mail. It is published after the change is stored, also when no attachments moved. The same transition announced again
changes nothing for a consumer.

#### Scenario: A mail expires

- **WHEN** the server returns or removes a mail because its time is over
- **THEN** it publishes `MailReturnedEvent`, or `MailDeletedEvent` with the side `RECEIVER`

#### Scenario: Read again

- **WHEN** a mail that is already read is opened again
- **THEN** no event is published

### Requirement: Character sync after a mail command

After a command that moved items or adena the host SHALL request an immediate sync of every character whose inventory
changed; delete and read request none.

#### Scenario: Cash on delivery paid

- **WHEN** an accept paid cash on delivery
- **THEN** the receiver and the sender are both synced

### Requirement: Mail settings

`MailSettings` SHALL carry nullable `feeAdena`, `feeAdenaPerAttachment`, `maxTitleLength`, `maxBodyLength` and
`maxAttachments`; `null` means unknown. A published `gamesettings` without the `mail` group means the build has no mail.

#### Scenario: Only the presence is known

- **WHEN** a host knows that mail works but none of the numbers
- **THEN** it publishes the group with every field `null`

## Decisions

- **The contract asks only what a game client sees**, so a host inside the server and a headless client fill it the same
  way; what a client cannot know is nullable. Rejected: a second contract for headless clients.
- **A mail is named by its id and its expiry.** Servers give the id of a removed mail to a new one; the expiry never
  changes and is in the client's lists. Rejected: an id made by the platform, which no client packet carries.
- **`codAdena` is the player's consent to an amount**, checked before the packet. Rejected: no amount, because the mail
  may not be the one the player saw.
- **Game rules are the server's.** The host adds only the identity of the mail, the consents, its own fee, the deadline and
  the key. Accept does not check the item lock, because the game does not.
- **The old shape was removed in the same release.** A platform that talks to hosts of both releases reads and writes the
  old one with its own mapping.

## Out of scope

- `SendMailCommand`, the system mail: its wire form did not change.
- Reading a mailbox: the platform keeps its own copy from the events.
