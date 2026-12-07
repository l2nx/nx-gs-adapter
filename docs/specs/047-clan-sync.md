# Clan sync: composition, subunits, members

> Owner: @n1rmata
>
> Counterparts: `nx-gameservers/docs/specs/097-clan-composition.md` (platform storage and API),
> `nx-pulse/docs/specs/005-clan-and-residence-observation.md` (client-side source). Epic:
> [nx-platform#114](https://github.com/l2nx/nx-platform/issues/114), part 1:
> [nx-gameservers#272](https://github.com/l2nx/nx-gameservers/issues/272).

## Summary

The `clan` db-sync entity carries the whole composition of a clan: its own fields, its subunits and its members,
each with the subunit they serve in. Membership belongs to the clan: `CharacterDbDto` no longer carries `clanId`,
so one fact has one writer.

Two kinds of source fill the same DTO. A game-server host knows every member and sends the complete list
(`membersComplete = true`): the consumer replaces the clan's composition with it. A client-side source (a headless
client) sees only members whose character id it learned in game and sends a partial list (`membersComplete =
false`) plus the ids it saw leave (`leftCharacterIds`): the consumer upserts and removes only those.

```mermaid
flowchart TB
    H[game-server host<br/>knows every member] -->|ClanDbDto membersComplete=true| T[(gs.sync.db.clan)]
    P[client-side source<br/>members seen in game] -->|ClanDbDto membersComplete=false<br/>+ leftCharacterIds| T
    T --> C{consumer}
    C -->|complete| R[replace the clan's members]
    C -->|partial| U[upsert listed, remove leftCharacterIds]
```

Wire shape in §2, semantics in §3, the breaking release in §5.

## 1. Problem

The platform knows a clan's name, level, leader, alliance, skills and crest, and learns membership only from
`CharacterDbDto.clanId`. It does not know the clan's subunits (royal guards, orders of knights, academy), which
subunit a member serves in, or the clan's reputation. A tenant without a game-server host (a client-side source)
cannot fill membership at all, because it never sees the character rows of other players.

## 2. Wire contract

```text
ClanDbDto {
  id                  long, required
  name                String, required, non-blank
  level               int, required
  leaderCharacterId   Long?            may be missing from members
  allianceId          Long?
  reputation          Integer?
  crest               byte[]?          PNG
  skills              List<ClanSkillDbDto>?
  subunits            List<ClanSubunitDbDto>?      MAIN is never listed
  members             List<ClanMemberDbDto>?
  membersComplete     boolean
  leftCharacterIds    List<Long>?      partial-list sources only
}

ClanSkillDbDto    { skillId int, level int }
ClanSubunitDbDto  { type ClanSubunitType required, name String?, leaderCharacterId Long? }
ClanMemberDbDto   { characterId long required, characterName String required,
                    level Integer?, characterClass CharacterClassRef?, subunit ClanSubunitType required }

AllianceDbDto     { id, name non-blank, crest byte[]? }

enum ClanSubunitType { MAIN, ACADEMY, ROYAL_GUARD_1, ROYAL_GUARD_2,
                       ORDER_OF_KNIGHTS_1, ORDER_OF_KNIGHTS_2, ORDER_OF_KNIGHTS_3, ORDER_OF_KNIGHTS_4 }
```

`ClanSubunitType` is closed; the constant name travels on the wire. Hosts of both lines map their engine's
pledge type to it: `MAIN` = 0, `ACADEMY` = -1, `ROYAL_GUARD_1` = 100, `ROYAL_GUARD_2` = 200,
`ORDER_OF_KNIGHTS_1` = 1001, `ORDER_OF_KNIGHTS_2` = 1002, `ORDER_OF_KNIGHTS_3` = 2001, `ORDER_OF_KNIGHTS_4` = 2002.
The number is engine data and never crosses the wire, like the numeric class id (spec 022).

## 3. Requirements

**Must:**

- [done] R1. `ClanDbDto` carries the shape of §2. Renamed against the old shape: `icon` → `crest`, `allyId` →
  `allianceId`, `leaderId` → `leaderCharacterId`; `ClanSkillDbDto.id` → `skillId`; `level` becomes required.
  New: `reputation`, `subunits`, `members`, `membersComplete`, `leftCharacterIds`.
- [done] R2. `AllianceDbDto.icon` is renamed to `crest`.
- [done] R3. `CharacterDbDto.clanId` is removed: membership travels only in the clan sync.
- [done] R4. `membersComplete = true` means `members` is the clan's whole composition: a consumer replaces the
  stored members of the clan with it, and `leftCharacterIds` is `null`. A source lists the leader among the
  members, and a consumer accepts a clan whose `leaderCharacterId` is missing from `members` (a source may read the
  clan row and its members apart).
- [done] R5. `membersComplete = false` means `members` is the part the source knows: a consumer upserts the listed
  members, removes the ids in `leftCharacterIds` from this clan and touches no other stored member.
- [done] R6. A member is identified by `characterId` only. `characterName` is the display name at the time of the
  read, never a key: names change.
- [done] R7. `level` and `characterClass` of a member are optional. A host that also runs character sync leaves
  them `null`, so a level-up does not resync the whole clan: character sync owns those values. A source without
  character sync fills them, so the consumer can create a character it has not seen yet. `null` means "unknown",
  never "erase".
- [done] R8. `subunits` lists the clan's created subunits except `MAIN`, which every clan has implicitly. `name`
  and `leaderCharacterId` follow the null semantics of R7.
- [done] R9. A null `members` (a source that does not sync membership) leaves the stored members untouched; an
  empty list with `membersComplete = true` means the clan has no members left.

**Non-goals:**

- The rank of a member and the clan's privileges: [nx-gameservers#279](https://github.com/l2nx/nx-gameservers/issues/279).
  A rank is meaningless without the privilege masks it selects, so both ship together.
- Clan wars: [nx-gameservers#278](https://github.com/l2nx/nx-gameservers/issues/278). War history rides the clan
  log (spec 048) meanwhile.
- Mentor and sponsor, the clan emblem, alliance penalties, clan experience of later chronicles.

## 4. Decisions

- **Membership belongs to the clan, not the character.** The subunit is known only from the clan side, and a
  client-side source sees a clan's member list, never other players' character rows. Rejected: keep
  `CharacterDbDto.clanId` and add the subunit there (a client-side source could not fill it); both channels
  writing membership (two writers of one fact drift apart, worst while one channel lags).
- **A member without a known character id is not sent.** A game client receives a member's object id only while
  the member is online. Keying by name was rejected by the owner: players rename characters freely.
- **Completeness is a flag, not two DTOs.** A host's list is complete, a client-side source's is not; without the
  flag either a partial list deletes live members or a complete one cannot remove those who left. Rejected: an enum
  scope (two values, no third will appear).
- **Departures of a partial source travel as `leftCharacterIds` in the same DTO**, so the whole membership fact
  stays in one stream. Rejected: membership changes as character events.
- **The subunit is a closed enum named by meaning**, not the engine number: both lines use the same eight units,
  and a consumer must not learn engine numbers.
- **Clan rank is not synced in v1** (owner, 2026-12-07): it comes with clan privileges.

## 5. Delivery: breaking release

One api release ships §2 and removes the old fields (`icon`, `allyId`, `leaderId`, `ClanSkillDbDto.id`,
`AllianceDbDto.icon`, `CharacterDbDto.clanId`) with no `@Deprecated` copy, per the repository's breaking-change
rule. Hosts switch in their next release. The platform reads the old shape with its own legacy mapping until every
game server of the tenant has restarted on the new host; until then membership written from the old
`CharacterDbDto.clanId` has no subunit (platform spec 097 handles that window).

The host's clan mapping (spec 003 R10 shows the reference mapping) reads members and subunits as child sources of
the clan; the engine change detection covers child tables, so a member joining, leaving or changing subunit emits a
clan event.

## 6. Open questions

None.
