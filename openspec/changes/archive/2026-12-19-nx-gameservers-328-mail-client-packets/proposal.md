# Player mail through the client's packets

## Why

Main change: `nx-gameservers` change `nx-gameservers-328-mail-client-packets` (decisions in its `design.md`), issue
[l2nx/nx-gameservers#328](https://github.com/l2nx/nx-gameservers/issues/328). The player mail commands and the mail events
require facts only an embedded host knows: ids of other characters, the content of an unopened mail, one host's text
limits. There is no command to return, cancel or delete a mail.

## What Changes

- **BREAKING:** `SendPlayerMailCommand`, `AcceptMailCommand`, `ReadMailCommand` and their results, the six mail events and
  `MailSettings` change shape.
- New `ReturnMailCommand`, `CancelMailCommand`, `DeleteMailCommand`; one `MailRefusalReason` for the family.
- Mail packets and scenarios of protocol 557.

## Impact

- `nx-gs-adapter-api` (with a migration guide section), `l2-protocol-game-p557-packet` and `-mapper`.
- `docs/specs/009-commands/send-player-mail.md`, `accept-mail.md` and `read-mail.md` move into the new capability;
  `catalog.md`, `041-settings-sync.md` and the public docs follow.
- The embedded host. Consumers of the events: nx-gameservers, nx-social, nx-alerts.

## Out of scope

- `SendMailCommand`: a system mail is not a player's action.
- Running the scenarios outside the game server: needs a traffic record of the action, failures included.
