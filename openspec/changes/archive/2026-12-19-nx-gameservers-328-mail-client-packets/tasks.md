## 1. Contract

- [x] 1.1 `MailRef`, the six commands, `AcceptMailResult`, `MailRefusal`, `MailRefusalReason`; constructor and Gson tests
- [x] 1.2 `MailSentEvent` with `MailParty`, `MailContent`, `MailType`; `MailRef` in the other five events; nullable ids in `MailItemMovement` and in the item snapshot of a mail line; partition key unchanged
- [x] 1.3 `MailSettings`: nullable fees, `maxTitleLength`, `maxBodyLength`, `maxAttachments`

## 2. Protocol 557

- [x] 2.1 Mail client and server packets, layouts checked against the packet map and the handlers of the host
- [x] 2.2 Six scenarios with tests for every end

## 3. Docs

- [x] 3.1 Migration guide (en, ru), `nx-gs-adapter-api.md`, `catalog.md`, `041-settings-sync.md`, owner-verification list
- [x] 3.2 Legacy `send-player-mail.md`, `accept-mail.md`, `read-mail.md` removed, links repointed
