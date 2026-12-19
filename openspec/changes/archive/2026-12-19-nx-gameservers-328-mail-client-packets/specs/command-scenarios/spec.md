## ADDED Requirements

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
