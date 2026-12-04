# Commands - session

> Owner: @n1rmata. Issue: [l2nx/nx-gs-adapter#80](https://github.com/l2nx/nx-gs-adapter/issues/80). Design approved
> 2026-12-04.
>
> **Related:** `nx-pulse/docs/specs/001-headless-sessions/session.md` (the first executor, headless sessions),
> `nx-gameservers/docs/specs/043-sessions/spec.md` §13 (REST, own-scope, snapshot reconcile),
> [`spec.md`](spec.md) (rail: `OwnerVerified`, `initiator`, `COMMAND_EXPIRED`), [`offline-fishing.md`](offline-fishing.md)
> (the start/stop pattern these commands follow).

## Summary

The player app starts and stops a character's game session and syncs the characters of a game account through three
transport-agnostic commands: `StartSessionCommand`, `StopSessionCommand`, `SyncAccountCharactersCommand`. The first
executor is nx-pulse, a virtual adapter that holds a real game client for tenants without an integration (sessions
with `SessionSource.HEADLESS`). An in-JVM adapter answers `UNSUPPORTED_COMMAND` until a core implements them; the
contract stays the same when it does.

Main path: the platform sends `SyncAccountCharacters` once after the player entered the account password in the app,
the executor publishes the account's characters on db-sync and replies with their ids; the player picks a character
and the platform sends `StartSession`; the executor puts the character into the world, publishes presence with the
new `sessionId` and replies. `StopSession` ends that session by its id. Failure path: a refused start or sync replies
with a reason from `AppSessionRefusalReason`; a session that drops later ends with a presence `LogoutReason`.

```mermaid
sequenceDiagram
    participant P as platform
    participant A as adapter (nx-pulse)
    P->>A: SyncAccountCharactersCommand (login, credential)
    A-->>P: CharacterDbDto rows, reply characterIds
    P->>A: StartSessionCommand (characterId, credential)
    A-->>P: presence online (sessionId), reply sessionId
    P->>A: StopSessionCommand (sessionId)
    A-->>P: presence offline STOPPED, reply stopped
```

## Requirements

- R1. `StartSessionCommand`, `StopSessionCommand` and `SyncAccountCharactersCommand` MUST ship as `NxCommand`s routed by
  their simple names, with results `StartSessionResult`, `StopSessionResult`, `SyncAccountCharactersResult`.
- R2. All three are owner-scoped (`OwnerVerified`, [`spec.md`](spec.md) R28) and carry `initiator` (R30); `deadline` per
  R23.
- R3. `StartSessionCommand`: `characterId` (`long`, required), `credential` (`SessionCredential?`), `deadline`,
  `idempotencyKey` (`UUID`, required; a repeat replays the first outcome, the executor never logs in twice). Result:
  `sessionId` (`UUID`), sent once the character is in the world; the same id is the `sessionId` of the presence
  events of that session. No `activity` field: which activity a session starts with is a product decision not taken;
  an optional field may be added later, additively.
- R4. `StopSessionCommand`: `sessionId` (`UUID`, required), `deadline`, `idempotencyKey`. Result: `stopped`
  (`boolean`); a session that is unknown or already closed is the success `{stopped: false}`. A host that cannot end
  that kind of session refuses `INVALID_STATE`. The session end on presence is `LogoutReason.STOPPED`.
- R5. `SyncAccountCharactersCommand`: `login` (`String`, required, the game account login, lowercased), `credential`
  (`SessionCredential?`), `deadline`. Result: `characterIds` (`List<Long>`), the complete list of the account's
  characters on the server; the executor publishes a `CharacterDbDto` for each before replying. A `credential` whose
  `login` differs from `login` is refused `VALIDATION_FAILED`: the reply is read as this account's list. The platform treats
  characters of the account missing from the list as deleted.
- R6. `SessionCredential {login, sealedCredential}`: the account login and the opaque sealed credential the app got from
  `POST /pulse/v1/login`. Needed by an adapter that logs in as a client; an in-JVM adapter ignores it. It is a secret:
  `toString` never prints `sealedCredential`, the platform never stores it in its command audit.
- R7. New `AppSessionRefusalReason` values: `INVALID_CREDENTIALS` (the account refused the password, the app drops the
  stored credential; status `FORBIDDEN`), `INVALID_SEALED_CREDENTIAL` (the credential cannot be opened;
  `VALIDATION_FAILED`), `ACCOUNT_IN_GAME` (the login server refused because the account is in game; `INVALID_STATE`),
  `IN_COMBAT` (the game server refused the logout; `INVALID_STATE`, the session goes on), `ACCOUNT_OWNED_BY_OTHER` (the
  password is right, but the platform holds the account as another user's by a stronger source; `FORBIDDEN`). Reused: `ALREADY_ACTIVE`
  (session limit). A character absent from the account is `NOT_FOUND` without a reason; an infrastructure failure is
  `UNAVAILABLE` without a reason.
- R8. An adapter without a handler answers `UNSUPPORTED_COMMAND` (adapter-emitted, as for any unknown type).

## Decisions

- **No `CheckSessionCommand` for now** (owner, 2026-12-04): the R31 check of [`spec.md`](spec.md) is not taken for
  these commands; one can be added later without breaking the contract.
- **Transport-agnostic names** (owner, 2026-12-04): the command names the action on the platform's entity (a session,
  a row of the session journal), not the transport. Rejected: `StartHeadlessSession` and friends (transport in the
  name); `EnterWorld` / `LeaveWorld` (a client protocol step, not the entity).
- **`credential` optional** (owner, 2026-12-04): the sealed credential lives only on the player's device and travels
  with each login; adapters that do not log in as a client ignore it. Rejected: storing it server-side (the platform
  never stores game passwords in any form it can open alone).
- **No coupling to `activity`** (owner, 2026-12-04): start has no activity, stop addresses the session by id. Which
  sessions can be stopped and with which activity a session starts are product decisions left open.
- **A separate account-scoped sync** (owner, 2026-12-04). Rejected: `ResyncEntities` / `ResyncRows` with a credential
  (db-sync engine operations for staff, no account scope); start without a character and a later select (a state and
  a command only one transport needs). The `Sync*` naming follows l2nx/nx-gs-adapter#79.

## Out of scope

- In-JVM implementation (a character in the world without a client, an `activity` value for it): core work, not
  scheduled.
- Renaming `Resync*` to `Sync*`: l2nx/nx-gs-adapter#79.

## Open questions

None.
