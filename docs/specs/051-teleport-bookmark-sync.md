# Teleport bookmark sync (`TeleportBookmarksDbDto`)

> Owner: @n1rmataqq. Issue: [l2nx/nx-gameservers#287](https://github.com/l2nx/nx-gameservers/issues/287) (epic
> [l2nx/nx-pulse#1](https://github.com/l2nx/nx-pulse/issues/1)). Design approved 2026-12-08.
>
> Counterparts: `nx-pulse/docs/specs/001-headless-sessions/teleport.md` (producer),
> `nx-gameservers/docs/specs/100-character-teleport/spec.md` (consumer: `gs.character_teleport_bookmarks`, `teleportBookmarks` in the character's detail and stream).
> Command: [`009-commands/teleport-character.md`](009-commands/teleport-character.md).

## Summary

`TeleportBookmarksDbDto` is one db-sync row that carries a character's complete list of teleport points saved in the
game (glossary `teleport-bookmark`, the game's "My Teleports") and the list's capacity (`max`, how many points
the character can save). It rides the character topic `<tenant>.gs.sync.db.character` in an ordinary `SyncEvent`,
routed by `entityName = "teleportbookmarks"`, keyed by `characterId`. A consumer replaces the character's stored set
with it. The app lists the points from that copy, also while the character is out of the game, and teleports by their
`id` ([`teleport-character.md`](009-commands/teleport-character.md)).

The producer in v1 is nx-pulse: once the character has entered the world it requests the list as the client does when
the player opens "My Teleports", and forwards every list the server sends afterwards (the server sends the full list
after each save, change, delete and teleport). An embedded host may produce the same row later from its database.

```mermaid
flowchart TB
    gs["game server: full point list (on request, after every change)"] --> p["producer: TeleportBookmarksDbDto"]
    p --> ev["SyncEvent teleportbookmarks, pk = characterId, on the character topic"]
    ev --> c["consumer: replace the character's point set and max"]
```

## Problem

The app must show the points a player saved in the game and name one in a teleport command. A per-point row cannot
say that a point was deleted while the producer was not watching; the game itself always hands out the complete list,
so the wire carries the complete list.

## Requirements

- [planned] R1. The api MUST carry `TeleportBookmarksDbDto` and `TeleportBookmarkDbDto` in package
  `kafka.sync.db.character` (an entity DTO package stays flat, [`034`](034-api-package-layout.md); the character's
  other child rows live there), `ENTITY_NAME = "teleportbookmarks"`.

  `TeleportBookmarksDbDto`:

  | Field         | Type                          | Required | Notes                                                                                                                        |
  | ------------- | ----------------------------- | -------- | ---------------------------------------------------------------------------------------------------------------------------- |
  | `characterId` | `long`                        | yes      | Owner of the list                                                                                                            |
  | `max`         | `int`                         | yes      | How many points the character can save (from the game), `>= 0`; not checked against the list size: the game owns both values |
  | `bookmarks`   | `List<TeleportBookmarkDbDto>` | yes      | The complete list, possibly empty; ids distinct within the list                                                              |

  `TeleportBookmarkDbDto`:

  | Field         | Type      | Required | Notes                                                                                            |
  | ------------- | --------- | -------- | ------------------------------------------------------------------------------------------------ |
  | `id`          | `int`     | yes      | The game's id of the point within the character, `> 0`; the `bookmarkId` of the teleport command |
  | `x`, `y`, `z` | `int`     | yes      | World coordinates of the point                                                                   |
  | `name`        | `String?` | no       | The name the player gave it, verbatim; `null` when the game sends none, never empty              |
  | `icon`        | `int`     | yes      | The client's icon number of the point, verbatim                                                  |
  | `tag`         | `String?` | no       | Short text the client shows over the point's icon; `null` when the player set none, never empty  |

  The constructors reject a `null` list, a `null` element, duplicate ids, a non-positive `id`, a negative `max`, a
  blank `name` and a blank `tag`: the producer turns the game's empty name or tag into `null` at the boundary, so one
  unnamed point never drops the whole set. Which one the client really sends empty is taken from the capture.

- [planned] R2. The row MUST ride `<tenant>.gs.sync.db.character` as `SyncEvent<TeleportBookmarksDbDto>`: `pk` =
  `characterId`, `op` `UPDATED`, `timestampEpochMs` = the moment the producer observed the list. Like
  `CharacterActivityUsagesDto` ([`017`](017-character-runtime-activity.md)), a child of the character rides the
  character topic under the character's key, so it stays ordered with the character's rows.
- [planned] R3. A consumer MUST treat `bookmarks` as the complete list at `timestampEpochMs`: points in the list are
  upserted, the character's stored points absent from it are removed, and `max` replaces the stored capacity. An
  empty list removes every point. A row older than the stored set is ignored. A character with no row has no known points: its server does not report them. A deleted character takes its points
  with it (the consumer's cascade); the producer sends no `DELETED` for this entity.
- [planned] R4. A producer that sees the server only through its client (nx-pulse) MUST publish the list each time the
  game sends it: once after entering the world (the server sends it on its own, without a request) and after every
  change. It sends no request of its own for the list. It MUST NOT poll the list on a timer: the real client does not, and the server would see a pattern no player
  produces.

## Decisions

- **Full set per row, not a row per point** (owner, 2026-12-08): the game always sends the full list, and a full set
  is the only form that removes a point deleted while the producer was away. Modelled on `CharacterActivityUsagesDto`
  and `InventoryDbDto` ([`049`](049-inventory-sync.md)).
- **`max` on the list row** (owner, 2026-12-08; revision 2 renamed it from `slots`, one name on every level): the capacity is a property of the character, not of a point; it
  arrives with the list because the game sends it there.
- **`tag` kept** (owner, 2026-12-08): the client shows it over the point's icon, so the app shows it too; nullable,
  the game's empty string becomes `null`.
- **Sync once on entering the world, then follow the server** (owner, 2026-12-08). Rejected: periodic re-request
  (breaks parity with the client).

## Out of scope

- Icon images: v1 carries the client's icon number only; resolving it to an image is
  [l2nx/nx-gameservers#288](https://github.com/l2nx/nx-gameservers/issues/288).
- Writing points from the app (save, rename, delete): points are managed in the game only.
- The flag item the game spends on saving a point: not used from the app.

## Versioning

- `nx-gs-adapter-api`: additive minor release with both DTOs (together with the teleport commands).
- `nx-gs-adapter-core`, `db-sync` and embedded hosts: no change.
- `nx-gameservers`: ingest of `teleportbookmarks` on the character topic ships before the producer.
- `nx-pulse`: producer.

## Open questions

None.

## Links

- [`009-commands/teleport-character.md`](009-commands/teleport-character.md)
- [`017-character-runtime-activity.md`](017-character-runtime-activity.md), [`049-inventory-sync.md`](049-inventory-sync.md)
