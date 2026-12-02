# Commands - change character class

> Owner: @n1rmata
>
> Counterparts: `nx-gameservers/docs/specs/` (platform endpoint `POST /gameservers/v1/commands/characters/change-class`,
> permission, audit; [nx-gameservers#229](https://github.com/l2nx/nx-gameservers/issues/229)), and the reference
> host's own mapping doc.

## Summary

`ChangeCharacterClassCommand` switches the active class of a character that is out of the game to another class it
owns (its base class or one of its subclasses), so the next app action (offline fishing, a store) runs with that
class. The host loads the out-of-game character without placing it in the world, runs its engine's own active-class
switch, stores the character and lets the new state reach the platform (R1-R5). A character in the game or in an app
session is refused (`CHARACTER_ONLINE`): the player stops the session, changes the class, starts again. Refusals carry
a closed reason code (R6); a retry with the same `idempotencyKey` answers the recorded result (R5). The feature is per
server: `app.character.class-change.enabled`, off by default (R7).

```mermaid
flowchart TB
    cmd["ChangeCharacterClassCommand"] --> gates{"deadline, enabled, receipt, gates"}
    gates -->|refused| problem["CommandProblem + reason"]
    gates -->|passed| load["host loads the out-of-game character under its offline lock"]
    load --> sw["engine's active-class switch"]
    sw --> store["store; runtime row once (online = false)"]
    store --> result["ChangeCharacterClassResult, recorded in the receipt"]
```

## Problem

A player without access to the game client wants the character to play another of its classes in the app, for
example to fish with the subclass that has the fishing skills or the right level. In the game the player changes the
active class at a village master or through the server's own board; from the app there is no way to do it, so the
player is stuck with the class the character logged out with.

The class change itself is the game's own action: the app must not invent a cheaper or broader one. The command
reproduces the game's gates for a character that is out of the world and changes nothing the game would not change.

Terms follow the L2NX glossary: `class` (a character's class), `subclass` (an additional class a character owns next
to its base class), `active-class` (the class the character plays now, base or one of its subclasses), `class-change`
(the action: a change of the active class). Not to be confused with a replacement of the base class itself, a
different, host-specific action this command does not cover.

## Requirements

> Siblings: [`spec.md`](spec.md) (rail: `OwnerVerified`, `COMMAND_EXPIRED`, R29 ban check, R30 initiator),
> [`catalog.md`](catalog.md) (wire entry), [`revive-character.md`](revive-character.md) (the model of a
> character-acting command with receipts), [`../029-character-class-state-sync.md`](../029-character-class-state-sync.md)
> (the class roster on the wire), [`../040-command-receipts.md`](../040-command-receipts.md).

**Must:**

- [done] R1. `ChangeCharacterClassCommand` MUST ship as an `NxCommand` in package
  `api.kafka.commands.character.clazz.change` (`class` is a Java keyword; `clazz` as in `domain.character.clazz`),
  routed by its simple name, with result type `ChangeCharacterClassResult`. It implements `OwnerVerified` and is owner-scoped
  ([`spec.md`](spec.md) R28, R30).
- [done] R2. `ChangeCharacterClassCommand` payload. The protection, dedup and idempotency fields are the canonical
  ones of every command that changes the game world ([`offline-fishing.md`](offline-fishing.md) R2):

  | Field            | Type                | Required | Notes                                                                                                     |
  | ---------------- | ------------------- | -------- | --------------------------------------------------------------------------------------------------------- |
  | `characterId`    | `long`              | yes      | Character whose active class changes                                                                      |
  | `clazz`          | `CharacterClassRef` | yes      | Target class, token + tier, a class the character owns (its base class or a subclass); no numeric id (R3) |
  | `ownerVerified`  | `boolean`           | no       | See R28 in [`spec.md`](spec.md); absent reads as `false`                                                  |
  | `deadline`       | `Instant`           | yes      | Checked first; past it the host replies `COMMAND_EXPIRED` before touching anything                        |
  | `idempotencyKey` | `UUID`              | yes      | Business identity of the change, stable across retries                                                    |

  Like every command it carries the required `initiator` (`CommandInitiator`, [`spec.md`](spec.md) R30); the player's
  master account is `initiator.userId`, so the command has no `masterAccountId` field. The constructor rejects a non-positive
  `characterId` and a `null` `clazz`, `deadline` or `idempotencyKey`; Gson bypasses the constructor (and reads an
  unknown class token as `null`), so the host re-validates (`VALIDATION_FAILED`).

- [todo] R3. The target is a class, never a numeric id or a slot. `clazz` is a `CharacterClassRef` (token + tier,
  [`022`](../022-class-canonicalization.md) §2.4): the same ref the character's class roster carries
  ([`029`](../029-character-class-state-sync.md)), so the platform sends what its roster shows; the tier is part of
  the identity because one profession token can span several tiers. The field is `clazz` because `class` is a Java
  keyword, as in the olympiad events. The host maps the ref to its engine's numeric class id and from there to the slot that holds it (an index of the subclass table, a
  dual-class slot); neither the numeric id nor the slot is on the wire.
- [todo] R4. `ChangeCharacterClassResult`: `previousClass` (`CharacterClassRef`, the active class before the change),
  `clazz` (`CharacterClassRef`, the active class now) and `level` (`int`, the level of the new active class).
- [done] R5. Idempotency. The host records the outcome under `idempotencyKey` in the command receipts store
  ([`040`](../040-command-receipts.md)); a retry with the same key answers the recorded result and changes nothing
  again. Without that a retry after success would see the target class active and answer `ALREADY_ACTIVE`.
- [done] R6. Refusals carry a reason code under `ClassChangeRefusal.REASON` in `CommandProblem.extensions`, from the
  closed enum `ClassChangeRefusalReason` (table below). It is a separate enum from `AppSessionRefusalReason` and
  `ReviveRefusalReason`: a class change is neither a session nor a revive and shares only some codes with them.
- [done] R7. App settings key (catalog in [`038`](../038-app-offline-sessions.md#app-settings-file), public table in
  `docs/public/{en,ru}/configuration.md`):

| Key                                  | Type    | Default | Meaning                                                           |
| ------------------------------------ | ------- | ------- | ----------------------------------------------------------------- |
| `app.character.class-change.enabled` | boolean | `false` | Class change from the app on this server; off: `FEATURE_DISABLED` |

  The snapshot carries it as `character.classChange.enabled`; the group `character.classChange` is `null` from a host
  whose adapter predates it, which the platform reads as "no class change on this server". Off by default like every
  feature that acts on the world.

- [host rule] R8. The change MUST be the engine's own active-class switch, run on the character loaded out of the
  world: the host loads the out-of-game character under its mutation lock for offline characters, runs the switch,
  stores the character and discards the loaded object, never placing it in the world. The host MUST NOT write the
  class columns directly: the engine's switch also restores what belongs to the class (skills, effects saved per
  class, hennas, HP / MP / CP caps, equipment rules of the class), and a column write would have to
  repeat that knowledge and drift with every engine change. Where the engine's switch touches the world (nearby
  players, party, packets to a client, summons), the host runs only its world-free core for the out-of-game character,
  shared with the in-game path instead of a second copy of it.
- [host rule] R9. The new state MUST reach the platform. The class roster and the active class travel by db-sync
  ([`029`](../029-character-class-state-sync.md)) from the stored rows. The runtime state that depends on the class
  (HP / MP / CP caps, the effects of the class, stats) is published once after the change with `online = false`, so the
  character's detail does not show the old class's values until the next login. No adapter API is added for it: the
  host makes the character part of its runtime publication once.
- [host rule] R10. No fee and no cooldown of the host. The game's own class change is free; its flood protection is
  bound to a game client and does not apply to a command without one, and the "class change" debuff some engines put on
  a skill-driven change is not part of a village-master or board change. Repeats are held by the platform's rate limit
  and by the receipt (R5).

### Reason codes

The gates are the generic L2 class-change rules: the character owns the target class, the class is not already
active and the character is alive. The engine's in-game class-change paths that work away from an NPC require a peace
zone, so the command requires one too: the host checks the zone at the character's stored logout location (the
character is never spawned). For a character out of the world the states that exist only in it (combat, a cast, a duel, a summon, a lock of
the character, a transformation, an olympiad registration, which logout removes) cannot hold and are not checked.

| Reason              | When                                                                                                                      | Status                          |
| ------------------- | ------------------------------------------------------------------------------------------------------------------------- | ------------------------------- |
| `FEATURE_DISABLED`  | `app.character.class-change.enabled = false`                                                                              | `INVALID_STATE`                 |
| `COMMAND_EXPIRED`   | `deadline` passed                                                                                                         | rail ([`spec.md`](spec.md) R23) |
| `CHARACTER_ONLINE`  | The character is in the world with a client, or has an open app session (running or waiting for its post-restart restore) | `INVALID_STATE`                 |
| `CHARACTER_BANNED`  | Active game-login ban ([`spec.md`](spec.md) R29)                                                                          | `FORBIDDEN`                     |
| `CHARACTER_JAILED`  | Jailed                                                                                                                    | `FORBIDDEN`                     |
| `DEAD`              | The character is dead; a revive comes first ([`revive-character.md`](revive-character.md))                                | `INVALID_STATE`                 |
| `CLASS_NOT_OWNED`   | The character has no class `clazz` (neither its base class nor a subclass)                                                | `VALIDATION_FAILED`             |
| `ALREADY_ACTIVE`    | `clazz` is the active class already                                                                                       | `INVALID_STATE`                 |
| `NOT_IN_PEACE_ZONE` | The character's stored logout location is not in a peace zone                                                             | `INVALID_STATE`                 |

The `rail` row is a `CommandStatus` the command rail answers with (`spec.md` R23), not a constant of the reason enum.

A missing character is `NOT_FOUND` without a reason code, as for every command. A server that is down never receives
the command: the platform answers before dispatch.

### Edge-flow table

| Situation                                                    | Outcome                                                                                                            |
| ------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------ |
| Out of the game, alive, in a peace zone, owns `clazz`        | Active class changed and stored; result with `previousClass`, `clazz`, `level`                                     |
| Target is a subclass, then a second command back to the base | Each change is a separate command with its own key; level, experience, skills and per-class state follow the class |
| In the game with a client                                    | `CHARACTER_ONLINE`; nothing changes                                                                                |
| App session running or waiting for its restore               | `CHARACTER_ONLINE`; the player stops the session, changes the class, starts again                                  |
| App session start racing the change                          | Serialized by the character's mutation lock: one of them runs first, the other sees its result                     |
| Retry with the same `idempotencyKey` after success           | Recorded result, nothing changes                                                                                   |
| Target class already active (new key)                        | `ALREADY_ACTIVE`                                                                                                   |
| Dead                                                         | `DEAD`                                                                                                             |
| Logged out outside a peace zone                              | `NOT_IN_PEACE_ZONE`                                                                                                |

## Technical design

### Wire shape

Plain Java 8 command and result classes with builders, `equals`, `hashCode`, `toString`, as
`ReviveCharacterCommand`. `ClassChangeRefusal` holds the `REASON` extension key, as `ReviveRefusal`;
`ClassChangeRefusalReason` lives in the package's `model/`. The key and the snapshot group go through the app settings
file and snapshot of [`038`](../038-app-offline-sessions.md): `AppRules.character().classChange().enabled()` for the
host, `CharacterSettings.classChange` (`ClassChangeSettings`, nullable) on the wire.

### Fit for HighFive and Essence

- HighFive: a character owns its base class and up to three subclasses; the active class is one of them, the engine
  keeps a slot index per subclass. The command names the class; the host maps it to the slot.
- Essence: the class model adds a dual class next to subclasses; a dual class is one more owned class of the roster
  (another `CharacterClassKind` in [`029`](../029-character-class-state-sync.md)), addressed by its
  `CharacterClassRef` the same way. `CharacterClass` covers every chronicle ([`022`](../022-class-canonicalization.md));
  a class it lacks is a contract gap, closed by an api release that adds the constant.
- Neither line puts the numeric id or the slot on the wire, so a build with another id space or slot layout needs only
  its host mapping.

### Host semantics (summary)

- Order: wire validation → `COMMAND_EXPIRED` (`deadline`, with the receipt lookup) → receipt replay (R5) →
  `FEATURE_DISABLED` → the character's lock (`CHARACTER_ONLINE`, including `NxAppSessions.findActive`, and
  `RESTORE_IN_PROGRESS`) → `CHARACTER_BANNED` / `CHARACTER_JAILED` (R29) → `DEAD` → `CLASS_NOT_OWNED` →
  `ALREADY_ACTIVE` → `NOT_IN_PEACE_ZONE` → switch, store, receipt, runtime publication. The character is loaded out of
  the world under the offline lock.
- The offline lock is the same the app-session start and the revive of an out-of-game character take, so a class
  change never runs on a character that another app action is placing or changing.

## Out of scope

- Replacing the base class itself (a host-specific, usually paid action with its own confirmation): another concept,
  never this command.
- A class change of a character in the game or in an app session: refused, not run in the world. The in-game player
  uses the game's own paths.
- A fee, a cooldown or a confirmation of the host (R10).
- Adding a subclass or removing one: the command switches between classes the character already owns.

## Decisions

- **Engine switch on the out-of-game character** (R8). Rejected: writing the class columns directly (it would repeat
  the engine's knowledge of everything bound to a class and drift silently with every engine change); a host composite
  "stop the session, switch, start again" in one command (it mixes three commands with their own refusals and receipts).
- **Target by `CharacterClassRef`, not by numeric id or slot** (R3): class identity on the wire is token + tier, the
  roster carries the same ref, the id and the slot are engine details, and a dual class fits without a contract change.
  Was: the token alone (`CharacterClass`); changed with the class model of every chronicle (owner, 2026-12-02, Q21,
  [`044`](../044-chronicle-agnostic-contract-delivery.md)), because a token alone does not name a node once it spans
  several tiers. The type change is a wire break; the platform sends the form the host understands until the gate of
  [`044`](../044-chronicle-agnostic-contract-delivery.md) §2 (platform → host order).
- **Refused during an app session** (owner, 2026-11-29): the session's placed character would change class under the
  running action; the player stops, changes, starts.
- **No fee, no cooldown** (R10): the game's own change is free, and the client-bound flood protection cannot apply.
- **Off by default** (R7): every feature that acts on the world is off until the server turns it on.

## Rollout

Ships in the app settings canon release ([`038`](../038-app-offline-sessions.md#rollout) phase 7): the command, its
result and reason enum, the key and the snapshot group are new; an older host does not know the command and replies as
for any unknown command, and its snapshot has no `character.classChange` group, so the platform hides the action. Order
for the new vocabulary: adapter api release, then the platform, then the host. The key is turned on per server in its
`l2nx-app.properties` once the host ships.

## Open questions

None.

## Links

- [`spec.md`](spec.md), [`catalog.md`](catalog.md), [`revive-character.md`](revive-character.md),
  [`offline-fishing.md`](offline-fishing.md)
- [`038-app-offline-sessions.md`](../038-app-offline-sessions.md), [`040-command-receipts.md`](../040-command-receipts.md),
  [`029-character-class-state-sync.md`](../029-character-class-state-sync.md),
  [`022-class-canonicalization.md`](../022-class-canonicalization.md)
- Platform: [nx-gameservers#229](https://github.com/l2nx/nx-gameservers/issues/229)
