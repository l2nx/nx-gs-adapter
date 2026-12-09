# Auto hunt sync (`AutoHuntDbDto`)

> Owner: @n1rmata. Issue: [l2nx/nx-pulse#6](https://github.com/l2nx/nx-pulse/issues/6) (epic
> [l2nx/nx-pulse#1](https://github.com/l2nx/nx-pulse/issues/1)). Design approved 2026-12-09.
>
> Counterparts: `nx-pulse/docs/specs/001-headless-sessions/auto-hunt.md` (producer: the codec of each client build),
> `nx-gameservers/docs/specs/101-character-auto-hunt/spec.md` (consumer: `gs.character_auto_hunt`, `autoHunt` in the
> character's detail and stream). Commands: [`009-commands/auto-hunt.md`](009-commands/auto-hunt.md). Activity and
> usage: [`017-character-runtime-activity.md`](017-character-runtime-activity.md).

## Summary

`AutoHuntDbDto` is one db-sync row with a character's complete auto hunt state as the game holds it: whether the
auto hunt runs (`active`), its settings (`AutoHuntSettings`) and the centre of its hunting zone. It rides the character
topic `<tenant>.gs.sync.db.character` in an ordinary `SyncEvent`, routed by `entityName = "autohunt"`, keyed by
`characterId`; a consumer replaces the character's stored state with it. The app shows the settings from that copy, also
while the character is out of the game, and changes them with the commands of
[`009-commands/auto-hunt.md`](009-commands/auto-hunt.md).

The settings are chronicle concepts, never one build's bytes. The core is what stock Essence auto play has (target
mode, short or long range, respectful hunting) and is always filled; every other concept is nullable, and `null` means
the game server has no such setting. A host fills what its server has; there is no separate capability flag. Which
concepts a build has and how they map to its packets is the host's business (nx-pulse: the build's client profile).

```mermaid
flowchart TB
    g["game: auto hunt state (on entering the world, after every change)"] --> h["host: AutoHuntDbDto, unknown concepts null"]
    h --> ev["SyncEvent autohunt, pk = characterId, on the character topic"]
    ev --> c["consumer: replace the character's auto hunt state"]
```

## Problem

The app must show how a character's auto hunt is set up and whether it runs, and change it. Servers of one chronicle
differ: stock Essence has a handful of settings, a custom build dozens more. The wire must carry one
shape every host can fill without naming a build, and a consumer must tell "the server has no such setting" from
"the setting is off".

## Requirements

- [done] R1. The api MUST carry `AutoHuntDbDto` in package `kafka.sync.db.character` (flat entity package,
  [`034`](034-api-package-layout.md)), `ENTITY_NAME = "autohunt"`, and its model records `AutoHuntSettings` and
  `AutoHuntZoneCenter` in the same package's `model`.
- [done] R2. `AutoHuntDbDto` fields:

  | Field         | Type                  | Required | Notes                                                                                   |
  | ------------- | --------------------- | -------- | --------------------------------------------------------------------------------------- |
  | `characterId` | `long`                | yes      | The sync row key                                                                        |
  | `active`      | `boolean`             | yes      | The auto hunt runs                                                                      |
  | `settings`    | `AutoHuntSettings`    | yes      | R3                                                                                      |
  | `zoneCenter`  | `AutoHuntZoneCenter?` | no       | `x`, `y`, `z` (`int`) of the hunting zone centre; `null` when the game does not tell it |

- [done] R3. `AutoHuntSettings`. Core concepts are required; every other concept is nullable, `null` = the server has
  no such setting (not "off"):

  | Field                 | Type                  | Required | Concept                                                                       |
  | --------------------- | --------------------- | -------- | ----------------------------------------------------------------------------- |
  | `targetMode`          | `AutoHuntTargetMode`  | yes      | Which targets the character picks (R4)                                        |
  | `rangePreset`         | `AutoHuntRangePreset` | yes      | `SHORT` or `LONG` hunting range                                               |
  | `respectfulHunting`   | `boolean`             | yes      | Do not take a target another player attacks                                   |
  | `shortRangeRadius`    | `Integer?`            | no       | Radius of the short range, game units                                         |
  | `longRangeRadius`     | `Integer?`            | no       | Radius of the long range, game units                                          |
  | `retaliatePvp`        | `Boolean?`            | no       | Attack back a player who attacks the character                                |
  | `retaliatePve`        | `Boolean?`            | no       | Attack back a monster that attacks the character from outside the targets     |
  | `zoneLock`            | `Boolean?`            | no       | Never leave the hunting zone                                                  |
  | `bossMode`            | `Boolean?`            | no       | Boss attack mode                                                              |
  | `assistPartyLeader`   | `Boolean?`            | no       | Follow and assist the party leader                                            |
  | `macroSimulation`     | `Boolean?`            | no       | Use skills as fast repeated presses                                           |
  | `zoneCentering`       | `Boolean?`            | no       | Prefer targets near the zone centre and return to it                          |
  | `stayInPlace`         | `Boolean?`            | no       | Do not move to targets                                                        |
  | `aoeMode`             | `AutoHuntAoeMode?`    | no       | When area skills are used (R4)                                                |
  | `aoeTargetLimit`      | `Integer?`            | no       | Minimum targets for an area skill                                             |
  | `selfSkills`          | `Boolean?`            | no       | Use skills on self                                                            |
  | `singleDash`          | `Boolean?`            | no       | One dash towards a target                                                     |
  | `buffWhileWalking`    | `Boolean?`            | no       | Buff while walking                                                            |
  | `stopOnMove`          | `Boolean?`            | no       | Stop the auto hunt when the player moves the character                        |
  | `townMode`            | `Boolean?`            | no       | Auto hunt mode inside towns                                                   |
  | `offlineOnDisconnect` | `Boolean?`            | no       | The game moves the character into offline auto hunt when its connection drops |

- [done] R4. Closed enums (values reviewed by the owner before code; a new value is an api release):
  `AutoHuntTargetMode` = `ANY`, `MONSTER`, `CHARACTER`, `NPC`, `COUNTERATTACK`; `AutoHuntRangePreset` = `SHORT`,
  `LONG`; `AutoHuntAoeMode` = `OFF`, `SKILL_RADIUS`, `ZONE_RADIUS`.
- [todo] R5. A host MUST publish the row whenever the game reports the state: when the character enters the world,
  after every auto hunt command, and when the player changes it in the game. A host whose server has no auto hunt
  publishes no row.
- [todo] R6. A consumer MUST replace the stored state with the row as a whole (no merge of fields): a `null` concept in
  a newer row means the server dropped it.
- [todo] R7. While `active` is `true` the host MUST report the runtime activity `AUTO_HUNT`; when the game moves the
  character into its own offline auto hunt, the activity is `OFFLINE_AUTO_HUNT` (presence and activity per
  [`017`](017-character-runtime-activity.md)). The time left of an offline auto hunt the game limits is the `usage`
  of `OFFLINE_AUTO_HUNT` (`characteractivityusage`, `017` R11), published by a host that observes the character in
  it; a host that does not observe the character after its session ends publishes none.

**Non-goals:**

- Settings that only change the game client's picture (showing the zone circle, its visual style, client skill panels):
  they never reach the wire; a host keeps them as the game holds them.

## Decisions

- **Concepts on the wire, the build's bytes at the host** (owner, 2026-12-09: what is specific to a build lives in its client
  profile, the commands are build-agnostic). Rejected: a DTO per build (the platform would branch by tenant); a key-value map of
  settings (hides the schema, owner's canon against key-value bags).
- **`null` = the server has no such setting, no capability flag.** The state already says what exists; a flag would
  duplicate it and drift. A core concept every Essence auto play has is required, so `null` there is impossible.
- **A setting that is not in the contract is added as a new nullable concept** through a name review, never as a
  build-named field.
- **Full snapshot, wholesale replace**, as the game hands out the full state on every change (a custom build
  sends the whole state on every click). Rejected: per-field updates (a lost update would leave a stale field).
- **Visual-only settings stay out** (owner, 2026-12-09, a build's zone circle style): the app cannot show their effect.

## Out of scope

- Commands that change the state: [`009-commands/auto-hunt.md`](009-commands/auto-hunt.md).
- Auto revive and auto return to a hunting spot after death, farm measurement and reports: separate features, listed
  in the producer's spec `nx-pulse/docs/specs/001-headless-sessions/auto-hunt.md`.

## Open questions

None.
