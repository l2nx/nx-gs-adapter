# Clan log events

> Owner: @n1rmata
>
> Counterparts: `nx-gameservers/docs/specs/098-clan-log.md` (storage, character log copy, API),
> `nx-pulse/docs/specs/005-clan-and-residence-observation.md` (client-side source). Epic:
> [nx-platform#114](https://github.com/l2nx/nx-platform/issues/114), part 2:
> [nx-gameservers#273](https://github.com/l2nx/nx-gameservers/issues/273).

## Summary

`ClanLogEvent` is a discrete fact in a clan's history: created, disbanded, a member joined or left, the leader or
level changed, a subunit appeared, the clan joined an alliance, a war was declared or ended, a residence was won or
lost. One event belongs to one clan's log; a fact about two clans (a war) is two events, one per clan.

The event rides the `clan` family, topic `<tenant>.gs.events.clan`, the one topic of the clan event domain:
further clan event types join it and are told apart by `Message-Type`. The partition key is `clanId`, so one clan's
history stays in order across every event type.

People and other clans in an event are snapshots at the moment of the event (`CharacterSnapshot`,
`ClanSnapshot`, `AllianceSnapshot`, spec 045), not references: a log entry stays true after a rename.

```mermaid
flowchart TB
    G[game-server host<br/>hooks on clan actions] -->|ClanLogEvent key=clanId| T[(gs.events.clan)]
    P[client-side source<br/>member list and system messages<br/>dedup of its own repeats] -->|ClanLogEvent| T
    T --> C[platform: clan log<br/>+ character log copy of joins and leaves]
```

Wire shape in §2, the type vocabulary in §3.

## 1. Problem

A clan's history is nowhere: who joined and when, who kicked whom, who declared war on whom and how it ended, when
the leader changed. The current state rides the clan sync (spec 047), the history does not.

## 2. Wire contract

```text
ClanLogEvent {
  eventId        UUID, required      UUIDv7: idempotency key and the occurrence time
  clanId         long, required      partition key (8-byte big-endian)
  type           String, required    ClanLogType token
  character      CharacterSnapshot?  who the fact is about
  actor          CharacterSnapshot?  who did it, when the source knows
  opponentClan   ClanSnapshot?       the other clan of a war
  alliance       AllianceSnapshot?   the alliance joined or left
  metadata       Map<String,String>? scalars only, keys ClanLogMetadataKey
}
```

POJO with builder, Java 8, like `CharacterLogEvent` (spec 031). `eventId` and `type` are checked in the
constructor; `metadata` is copied and frozen.

## 3. Type vocabulary

`ClanLogType` is an open vocabulary enum with `fromToken` (`Vocabularies.fromToken`): a host MAY send a token this
api lacks, a consumer keeps the event and treats the type as unknown.

| type                     | character              | actor         | other fields                                                           |
| ------------------------ | ---------------------- | ------------- | ---------------------------------------------------------------------- |
| `CLAN_CREATED`           | founder                |               |                                                                        |
| `CLAN_DISBANDED`         |                        | who disbanded |                                                                        |
| `MEMBER_JOINED`          | the new member         | who admitted  | `subunit`                                                              |
| `MEMBER_LEFT`            | the member             | who kicked    | `reason`: `LEFT`, `KICKED` (no actor: removed by the server), `GRADUATED` (academy), `CHARACTER_DELETED` |
| `MEMBER_SUBUNIT_CHANGED` | the member             | who moved     | `fromSubunit`, `toSubunit`                                             |
| `LEADER_CHANGED`         | the new leader         | who initiated |                                                                        |
| `LEVEL_CHANGED`          |                        |               | `level`                                                                |
| `SUBUNIT_CREATED`        | the subunit's leader   | who created   | `subunit`, `name`                                                      |
| `SUBUNIT_LEADER_CHANGED` | the new subunit leader | who appointed | `subunit`                                                              |
| `ALLIANCE_JOINED`        |                        |               | `alliance`                                                             |
| `ALLIANCE_LEFT`          |                        |               | `alliance`                                                             |
| `WAR_DECLARED`           |                        | who declared  | `opponentClan`: this clan declared                                     |
| `WAR_DECLARED_AGAINST`   |                        |               | `opponentClan`: declared on this clan                                  |
| `WAR_STARTED`            |                        |               | `opponentClan`: the war became mutual                                  |
| `WAR_ENDED`              |                        |               | `opponentClan`, `reason`: `SURRENDER`, `PEACE`, `EXPIRED`, `DISBANDED` |
| `RESIDENCE_ACQUIRED`     |                        |               | `residenceType`, `residenceId`                                         |
| `RESIDENCE_LOST`         |                        |               | `residenceType`, `residenceId`                                         |

Every column is optional on the wire: a source fills what it knows. `subunit`, `fromSubunit`, `toSubunit` are
`ClanSubunitType` names (spec 047); `reason` values are the enums `ClanMemberLeaveReason` and `ClanWarEndReason`;
`residenceType` is a `ResidenceType` name, `residenceId` the residence id of spec 018. `ClanLogMetadataKey` is the
enum of the metadata keys.

## 4. Requirements

**Must:**

- [done] R1. `nx-gs-adapter-api` ships `kafka.events.clan.ClanLogEvent` with the shape of §2, and the enums
  `ClanLogType`, `ClanLogMetadataKey`, `ClanMemberLeaveReason`, `ClanWarEndReason` in its `model/`.
- [done] R2. `EventTypeRegistry` registers `ClanLogEvent` under family `clan`, partition key `clanId`. The platform
  returns `clan → <tenant>.gs.events.clan` in `/connect`.
- [done] R3. A fact about two clans is two events, one in each clan's log: a war declared by A on B is
  `WAR_DECLARED` in A's log and `WAR_DECLARED_AGAINST` in B's.
- [done] R4. `character` and `actor` are snapshots at the moment of the event, `CharacterSnapshot.clan` filled as on
  every other carrier (no special nulling for the clan log). `null` fields mean "unknown" (spec 045).
- [done] R5. A source sends an event whose `character` it cannot identify by id not at all:
  `CharacterSnapshot.characterId` is required, and a character name is never an identifier.
- [done] R6. A source that observes one fact several times (a client-side source with several sessions in one
  clan) sends it once; consumers deduplicate only on `eventId`.

**Non-goals:**

- Backfill: the log starts at rollout.
- Clan war state: [nx-gameservers#278](https://github.com/l2nx/nx-gameservers/issues/278); the log carries only the
  history of wars.

## 5. Decisions

- **Typed snapshots for people and clans, metadata for scalars.** Rejected: ids and names as metadata strings
  (untyped, and a rename would rewrite history).
- **One event per clan for a two-clan fact.** Each clan's history is complete without a join. Rejected: one event
  with both sides (the consumer would have to fan it out).
- **No previous leader on `LEADER_CHANGED`.** The chain of `LEADER_CHANGED` events gives it; `actor` names who
  initiated the change when that is known.
- **Joins and leaves are emitted once, as clan log events.** The platform writes their copy into the character log
  itself (spec 098), so the two logs cannot disagree. Rejected: the host emitting `CharacterLogEvent` as well.
- **One topic per event domain** (owner, 2026-12-07): the clan log is the first type of family `clan`, not a family
  of its own. The character log family move follows the same rule:
  [#83](https://github.com/l2nx/nx-gs-adapter/issues/83).

## 6. Open questions

None.
