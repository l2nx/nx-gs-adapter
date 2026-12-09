# Character snapshot and PvP kill classification

> Owner: @n1rmata
> Status: the api side (R1-R7) is implemented in the breaking api release of
> [l2nx/nx-gs-adapter#76](https://github.com/l2nx/nx-gs-adapter/issues/76) ([`044`](044-chronicle-agnostic-contract-delivery.md)); the host emission (R8) is on prod since the 2026-12-03 game
> server restart; the headless source (R9) is open. The nested `party` / `commandChannel` (R10) are implemented, not
> released: they ship in the breaking api release of the `npc` family ([`014`](014-events-npc.md),
> [l2nx/nx-platform#120](https://github.com/l2nx/nx-platform/issues/120)).
> Issue: [l2nx/nx-gameservers#236](https://github.com/l2nx/nx-gameservers/issues/236).
> Counterparts: `nx-gameservers/docs/specs/096-pvp-kills.md` (storage `gs.pvp_kills`),
> `nx-pulse/docs/specs/001-headless-sessions/protocol-essence-557.md` §9.4 (headless mapping),
> `nx-l2/docs/public/en/glossary.md` (`character-snapshot`, `clan-snapshot`, `alliance-snapshot`, `party-snapshot`,
> `command-channel-snapshot`, `pvp-kill`).

## Summary

`CharacterSnapshot` is the state of a character at the moment of an event, the way `ItemSnapshot`
([`042`](042-item-snapshot.md)) is for an item: id, name, level, class, reputation, PvP flag, position, reflection,
a `PartySnapshot` and a `CommandChannelSnapshot` (group id and its leader) and a `ClanSnapshot` (id, name, nested
`AllianceSnapshot`). What the character did and where it
happened stay in the event around it. The first carrier is `CharacterDeathEvent` ([`019`](019-death-status-ratings-events.md)
R1): the victim in `character`, the killer character in `killer`, plus how the server counted the kill (`PvpKillType`)
and where it happened (`PvpKillContext`). A host fills every field it has; a headless source (nx-pulse) fills what its
packets show and sends `null` for the rest. The platform stores kills of a character by a character
(nx-gameservers 096). The other carrier is `NpcDeathEvent` ([`014`](014-events-npc.md)): its killer, participants and
drop owner are snapshots too.

```mermaid
flowchart TB
    H[host death path] --> E[CharacterDeathEvent]
    P[nx-pulse: Die, UserInfo, CharInfo] --> E
    E --> S[character + killer: CharacterSnapshot]
    E --> K[pvpKillType + pvpKillContext]
    E --> G[nx-gameservers: gs.pvp_kills]
    E --> N[nx-social: death push]
    D[NpcDeathEvent: killer, participants, dropOwner] --> S
```

## Problem

Statistics need who killed whom, when and where, with the clan, alliance, party and command channel of both sides at
that moment. The session result gives killer-victim pairs only at the session end and without the time; a character id
alone resolves to today's clan, and a disbanded clan or a deleted character leaves only a bare id, which the host
`IdFactory` may hand to another object later.

## Requirements

**Must:**

- [done] R1. The api MUST ship `domain.character.CharacterSnapshot`: immutable, Java 8, with a builder, Gson
  `-parameters` names: `long characterId` (required), `@Nullable String name`, `@Nullable Integer level`,
  `@Nullable CharacterClassRef clazz`, `@Nullable Integer reputation` (signed), `@Nullable Boolean pvpFlag`,
  `@Nullable Integer x`, `@Nullable Integer y`, `@Nullable Integer z`, `@Nullable Long reflectionId` (`null` = open
  world), `@Nullable PartySnapshot party`, `@Nullable CommandChannelSnapshot commandChannel` (R10),
  `@Nullable ClanSnapshot clan` (`null` = no clan or unknown to the source).
- [done] R2. The api MUST ship `domain.clan.ClanSnapshot` (`long clanId`, `@Nullable String name`,
  `@Nullable AllianceSnapshot alliance`; `null` = no alliance) and `domain.alliance.AllianceSnapshot`
  (`long allianceId`, `@Nullable String name`).
- [done] R3. `null` in a snapshot field means "the source does not know", never "erase": the snapshot is a fact, not a
  sync row. A blank name becomes `null` in the constructor (null over blank); an id (`characterId`, `clanId`,
  `allianceId`) of zero or below is rejected, as in `ItemSnapshot`.
- [done] R4. `CharacterDeathEvent` MUST carry `CharacterSnapshot character` (the victim, replaces `characterId`),
  `@Nullable CharacterSnapshot killer` (only with `killerType = CHARACTER`; a kill by a pet or summon carries the
  owner), `@Nullable Long killerNpcId` (only with `killerType = NPC`; replaces `killerId`), `@Nullable PvpKillType
pvpKillType` and `@Nullable PvpKillContext pvpKillContext` ([`019`](019-death-status-ratings-events.md) R1).
- [done] R5. Closed enums next to the event (`kafka.events.character.model`), constant name on the wire:
  - `PvpKillType`: `PVP` (flagged victim, clan war, victim with negative reputation), `PK` (victim without a flag and
    with non-negative reputation). `null`: the server did not count the kill (olympiad, duel, siege, PvP zone, cursed
    weapon, other server rules) or the source does not know.
  - `PvpKillContext`: `OPEN_WORLD`, `SIEGE`, `OLYMPIAD`, `DUEL`, `PVP_ZONE` (arena and other PvP zones), `EVENT`
    (TvT, CTF and other events). `null`: the source does not know.
- [done] R6. Invariants a consumer checks: `killer != null` ⇔ `killerType = CHARACTER`; `killerNpcId != null` ⇔
  `killerType = NPC`; `pvpKillType` and `pvpKillContext` only with `killer`; `killer.characterId !=
character.characterId`.
- [done] R7. The partition key of `CharacterDeathEvent` is `character.characterId` (8-byte big-endian), the same as
  for `CharacterPresenceEvent`.
- [done] R8. A host MUST take the type and the context from its own PvP / PK decision for the same death (the rule
  that grows its pvp and pk counters), and build both snapshots on the game thread at the moment of death; party and
  command channel ids are the same UUIDs in every event that carries a snapshot (R10). A host without stable party or command channel ids
  sends `null`.
- [todo] R9. A headless source publishes its own character's death (killer `null` while the `Die` packet carries none)
  and a kill by its own character (victim from `CharInfo`, type from the grown pvp or pk counter, context `null`); one
  event per death when both sides are its sessions (`nx-pulse` §9.4).
- [done] R10. The flat `@Nullable UUID partyId` and `@Nullable UUID commandChannelId` MUST be replaced by nested
  objects, in the pattern of `clan: ClanSnapshot`:
  - `domain.party.PartySnapshot { UUID partyId, @Nullable Long leaderCharacterId }`;
  - `domain.command.channel.CommandChannelSnapshot { UUID commandChannelId, @Nullable Long leaderCharacterId }`.

  `partyId` / `commandChannelId` is required: the host's UUIDv7 of the group, minted when the group forms, stable across leader changes, new
  after a disband or a restart. `leaderCharacterId` is the group's leader at the moment of the event (`null` =
  unknown); whether the character itself leads is `leaderCharacterId == characterId`. A `leaderCharacterId` of zero
  or below is rejected (R3). `party` / `commandChannel` `null`: not in a group, or unknown to the source. Breaking:
  the old fields go in the same api release; the host fills the objects in every event that carries a snapshot; the
  platform's PvP-kill reader (nx-gameservers) reads both forms with its own legacy mapping until every game server of
  the tenant has restarted on the new host; nx-pulse moves in the same release.

## Decisions

1. **A death, not a separate kill event** (owner, 2026-12-02): a PvP kill is a death whose killer is a character;
   after #76 the death event covers every death. Rejected: a `PlayerKillEvent` next to the death (two facts about one
   thing, and a headless source must not own DTOs of its own).
2. **Snapshots, not ids** (owner, 2026-12-02): the clan and alliance names keep history after a clan is disbanded and
   its object id reused; the character name survives a rename or a deletion. The alliance is nested in the clan, so an
   alliance without a clan cannot be expressed.
3. **`killer` + `killerNpcId` instead of #76 `killerId`** (owner, 2026-12-02): with a killer snapshot, a
   `killerId` would hold the character id a second time with an invariant between them.
4. **Type and context are two fields** (owner, 2026-12-02): an event or a fun PvP zone counts PvP, and statistics
   still need to exclude it; one enum cannot say both.
5. **Position in the snapshot** (owner, 2026-12-02): each side has its own position (an archer stands far from the
   victim); the event has no separate location.
6. **Package per entity** (owner, 2026-12-02): `domain.alliance` is new: `alliance` is its own entity in the
   glossary, not a part of `clan`.
7. **Canon names**: `reflectionId`, not `instanceId` (an instanced zone is a `reflection`); `clazz` for a
   `CharacterClassRef`, as on commands and olympiad events. Existing divergences stay until their contract is touched:
   `classId` holding a `CharacterClassRef` on `CharacterDbDto` / `CharacterRuntimeDto`; `CharacterDeathEvent.killerNpcId`
   (an NPC template id, canon `killerNpcTemplateId` as on `NpcDeathEvent`).
8. **Party and command channel are objects with their leader** (owner, 2026-12-09): the leader is a property of the
   group, not of the character, and a group synced in full later (members, loot rules) extends the same object without
   changing its meaning. Rejected: `@Nullable Boolean partyLeader` / `commandChannelLeader` on the snapshot next to the
   flat ids (leadership as a character state; the group could not grow); leader flags only on the NPC death
   participant (leadership known to one event only, as on the removed `RaidActor`).
9. **Group id fields named after the entity: `partyId`, `commandChannelId`** (owner, 2026-12-09), as the neighbours
   `ClanSnapshot.clanId` and `AllianceSnapshot.allianceId`. Rejected: a bare `id` (the only snapshot that would differ).
   The platform's own `GroupSnapshotDto {id, leaderCharacterId}` (nx-libs `common`) is a separate wire, already
   shipped, and stays as is.

## Non-goals

- Assist and damage attribution on a character: the host tracks damage only on NPCs; a tracker of its own is a
  separate task on request.
- Party and command channel members and loot rules, HP / CP, equipment, pvp / pk counters in the snapshot: no
  consumer; adding a nullable field later breaks nothing.
- Other carriers of the snapshot (olympiad, chat): moved when their contract is touched. NPC death actors moved with
  the `npc` family ([`014`](014-events-npc.md)).

## Open questions

None.
