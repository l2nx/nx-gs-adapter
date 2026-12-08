# Character cast (`CharacterRuntimeDto.cast`)

> Owner: @n1rmataqq. Issue: [l2nx/nx-gameservers#287](https://github.com/l2nx/nx-gameservers/issues/287) (epic
> [l2nx/nx-pulse#1](https://github.com/l2nx/nx-pulse/issues/1)). Design approved 2026-12-08.
>
> Counterparts: `nx-pulse/docs/specs/001-headless-sessions/teleport.md` (producer: the cast of its own character),
> `nx-gameservers/docs/specs/100-character-teleport/spec.md` (runtime hot state, `CharacterDetailedDto`, the character
> stream). Parent: [`006-runtime-sync.md`](006-runtime-sync.md) R10. First user:
> [`009-commands/teleport-character.md`](009-commands/teleport-character.md).

## Summary

`CharacterRuntimeDto` gains `cast` (`CharacterCast { skillId, skillLevel, startedAt, endsAt }`): the skill the
character is casting, as the game started it, while the cast lasts. The platform pushes it to the app, which draws a progress
bar from `startedAt` to `endsAt`. The host carries the cast on every runtime row while it lasts and `null` once it
ended; `null` clears the stored cast, and a cast whose `endsAt` is in the past is over in any case. How a cast ended (completed, cancelled, interrupted) is not in this field: the command that started it answers that. `null`
means no cast is running or the host does not report casts. The field is generic: the teleport cast is its first user, auto-hunt and other
casts reuse it.

```mermaid
flowchart TB
    g["game: the character starts a cast"] --> h["host: cast = skill, startedAt, endsAt"]
    h --> r["runtime row of the character"]
    r --> p["platform hot state, character stream"]
    p --> a["app: progress until endsAt"]
```

## Problem

A teleport takes a cast of a few seconds before the character moves. Without the cast the app shows nothing between
the tap and the reply. The game data's cast time gives no real start and depends on the tenant's game data being
complete; the real cast, as the game announces it, has both.

## Requirements

- [planned] R1. `CharacterRuntimeDto` MUST carry `@Nullable CharacterCast cast`, appended at the end of the canonical
  constructor (the no-overload rule of [`028`](028-character-inventory-capacity.md)).
- [planned] R2. `CharacterCast` (package `kafka.sync.runtime.character.model`) MUST carry `int skillId`,
  `int skillLevel`, `Instant startedAt`, `Instant endsAt`, all required; `skillId` and `skillLevel` positive; `endsAt >= startedAt`. `(skillId,
skillLevel)` joins the gd-sync skill catalog (name, icon). `startedAt` is when the game started the cast, `endsAt`
  when it completes if nothing breaks it (start plus the cast time the game announced).
- [planned] R3. Semantics:
  - a cast whose `endsAt` is not in the past is running; a cast whose `endsAt` is in the past is over;
  - the host puts the current cast on every runtime row while it lasts and `null` after it ended (completed,
    cancelled, interrupted); a new cast replaces the old one. The outcome of a cast started by a command is that
    command's reply;
  - `null` on a state-carrying row clears: the consumer drops what it stored, as for `effects`
    ([`036`](036-character-effects.md) R1); a host that does not report casts always sends `null`;
  - `null` on an offline tombstone = no state; a character out of the world casts nothing.
- [planned] R4. Only the character's own casts: casts of other creatures the host sees are never reported here.
- [planned] R5. The host SHOULD include `skillId`, `skillLevel` and `startedAt` in the runtime hash, so a new cast of
  the same skill republishes the row.

## Decisions

- **The real cast, not game data** (owner, 2026-12-08). Rejected: the cast time from the gd-sync skill catalog (no
  real start; depends on the tenant's catalog).
- **`null` clears** (review verdict, 2026-12-08): the host sends `null` once the cast ended, the consumer drops the
  stored cast, as for `effects`. Was: no clearing, the last cast stays until the next one (the owner's first design);
  changed so one rule holds in every repo and the platform's hot-state codec, which deletes a field that comes as
  `null`. Rejected: a dedicated clearing message on completion, cancel or
  interruption (extra traffic and a second source of the outcome, which the command reply already carries).
- **A field of the character row, not an entity** (as `effects`, [`036`](036-character-effects.md)): a cast has no
  identity of its own and always travels with the character.

## Out of scope

- Casts of creatures other than the character (pets, summons, NPCs).
- The cast outcome: the command reply carries it.

## Versioning

- `nx-gs-adapter-api`: additive minor release (with the teleport commands).
- Embedded hosts: no change required; they leave `cast` `null` until they report it.
- `nx-gameservers`: hot state and stream before the producer; `nx-pulse`: producer.

## Open questions

None.

## Links

- [`006-runtime-sync.md`](006-runtime-sync.md), [`036-character-effects.md`](036-character-effects.md)
- [`009-commands/teleport-character.md`](009-commands/teleport-character.md)
