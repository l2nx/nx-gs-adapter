# 029 — character class state sync (per-class roster, active class on runtime)

**Date:** 2026-07-27
**Related specs:**

- nx-gameservers `docs/specs/009-characters.md` (§4.3) — platform side: the
  `gs_character_classes` table, the active-class projection on `gs_characters`, the REST contract.
- nx-social `docs/specs/031-character-classes-via-gameservers.md` — bot moves off direct DB reads.
- nx-cube `docs/specs/004-character-classes-cube/spec.md` — cube rename.
- Class vocabulary and `CharacterClassRef`: [`022`](022-class-canonicalization.md); delivery of the ref:
  [`044`](044-chronicle-agnostic-contract-delivery.md).

## Summary

A character's class state travels on two channels. db-sync carries the full roster in `CharacterDbDto.classes`: one
`CharacterClassDbDto` per class the character has (`classId`, `kind` `MAIN` / `SUB`, `level`, `exp`, `sp`), plus the
active class as `CharacterDbDto.classId` and the base class as `baseClassId`. runtime-sync carries the active class of
the tick: `CharacterRuntimeDto.classId` with its `level`, `exp` and `sp`, so a class switch is visible at once. Every
class field is a `CharacterClassRef` (token + tier), because one profession token can span several tiers
([`022`](022-class-canonicalization.md) §2.4).

`exp` / `sp` on db-sync are unhashed ride-alongs: fresh as of the source's last store, never a trigger of their own.
The failure path: a source class id the host cannot map produces no roster entry (WARN); a character whose hash never
changes after rollout gets `exp` / `sp` only through a force-resync.

## Problem

The wire used to carry a character's class state partially and asymmetrically: the main class flat on the character, a
subclass list of `(classId, level)` without `exp` / `sp`, and runtime `exp` with no class identity. A consumer could
not show a per-class roster or tell which class the runtime experience belonged to, and assembling the roster was left
to every consumer with build-specific rules (some forks store the main class in the subclass table too).

## Wire shape: one roster, not "base + subclasses"

```java
public final class CharacterClassDbDto {
    private final CharacterClassRef classId;             // NOT NULL on the wire — token + tier
    private final CharacterClassKind kind;               // NOT NULL on the wire — MAIN | SUB
    private final @Nullable Integer level;
    private final @Nullable Long exp;
    private final @Nullable Long sp;
}
```

`CharacterDbDto.getClasses()` returns the **full** roster including the main class. `CharacterDbDto.classId` is the
active class and `baseClassId` the base class, both nullable `CharacterClassRef`. `EntityMapping.mapEntity`
receives both the primary row and the child rows, so the schema provider assembles the roster itself: the `MAIN` entry
from the character row (base class, level, exp, sp), the `SUB` entries from the subclass rows. Every ref is what the
host's id → `CharacterClassRef` mapping returned ([`022`](022-class-canonicalization.md) §3).

**Why the roster and not flat base fields + a subclass list:**

- **Fork normalization belongs to the adapter.** Classic L2J keeps only subclasses in the subclass table
  (`class_index > 0`), but forks exist that also store the base class there as `class_index = 0`. Under the
  flat-plus-list shape such a fork emits the main class twice and every consumer has to de-duplicate it. Under the
  roster shape the provider collapses it and the wire stays build-agnostic.
- **Dual class extends by enum value, not by contract change.** A later chronicle's dual class is another
  `CharacterClassKind`; the provider decides how its source represents it, and no consumer is touched.
- The platform table is a 1:1 mirror of the wire — the ingestor writes what arrived instead of re-deriving a roster.

`exp` / `sp` are **not** flat on `CharacterDbDto` — they exist only inside roster entries. The pre-existing flat
`level` (base class, hashed) stays: it is consumed and breaking it buys nothing; it overlaps with the `MAIN` entry's
`level` by construction.

`active` is deliberately **not** on the roster entry. The active class is given by `CharacterDbDto.classId`; a second representation would be a second source of truth that can disagree with the first.

`class_index` stays unread — the platform addresses a class by its `CharacterClassRef`, not by the engine's slot
index.

`CharacterClassKind` (`MAIN`, `SUB`) sits next to `CharacterClass` / `CharacterClassRef` / `CharacterClassTier` /
`CharacterClassType`. The
existing `CharacterClassType` is the unrelated FIGHTER/MYSTIC division, hence the distinct name.

## db-sync: exp/sp as unhashed ride-alongs

`exp` and `sp` are read in `mapRow` on both sources **without touching `hashedColumns()`**:

| source                         | columns read in `mapRow` | added to hash |
| ------------------------------ | ------------------------ | ------------- |
| character row (primary source) | `exp`, `sp` — base class | no            |
| subclass rows (child source)   | `exp`, `sp`              | no            |

Phase 2 of the engine issues `SELECT * FROM <table> WHERE <fk> IN (...)`, so `mapRow` can read any column regardless
of whether it participates in the Phase 1 CRC:

- **No new traffic.** Online time and gear score are already hashed, so an online character already emits a CDC event
  on every full store (logout + periodic autosave); `exp` / `sp` ride that event. Freshness is "as of last autosave" —
  minutes, not ticks.
- **No snapshot invalidation.** `hashedColumns()` is unchanged, so the CRC snapshot survives a deploy and no full
  resync storm happens. The flip side: an offline character whose hash never changes never receives `exp` / `sp` on
  its own; a one-off force-resync of the `character` entity fills them in.

The class ref (token + tier) is derived from the already-hashed class id columns, so the tier adds no hashed column.

Adding `exp` to the hash is not an option: it ticks on every kill, the per-tick UPDATE storm the adapter avoids by not
modeling volatile columns. Javadoc on `CharacterClassDbDto.getExp()` / `.getSp()` states that the value is an unhashed
ride-along whose freshness is bounded by the source's store cadence.

## runtime-sync: active class identity

`CharacterRuntimeDto` carries, all hashed:

```java
@Nullable CharacterClassRef getClassId();      // active class, token + tier
@Nullable Integer getLevel();                  // active class level
@Nullable Long getSp();                        // active class SP
```

`exp` means the active class's experience (absolute total). Hashing the class identity, `level` and `sp` costs
nothing: `exp` is already in the tick hash and changes far more often. With the class on the wire the platform routes a
runtime tick to the right per-class row instead of guessing from the last db-sync snapshot.

## Schema provider (host)

- Primary source `mapRow` — read `exp` / `sp`; hashed columns unchanged.
- Subclass child source `mapRow` — read `exp` / `sp`; hashed columns stay the class id and level.
- Entity mapping — assemble the roster: `MAIN` entry from the character row, one `SUB` entry per subclass row, each
  with its ref from the id → `CharacterClassRef` mapping. A class id that does not resolve gets no entry (WARN).
- Runtime mapping — `classId` (ref), `level`, `sp`; the hash mixes them.

## Decisions

- **One roster with `kind`, not base fields + a subclass list** (above).
- **`exp` / `sp` unhashed** (above): no storm, no snapshot invalidation.
- **Every class field is a `CharacterClassRef`** (owner, 2026-12-02, Q21,
  [`044`](044-chronicle-agnostic-contract-delivery.md)): one profession token can span several tiers
  ([`022`](022-class-canonicalization.md) §2.1), so the token alone no longer fixes the class; `baseClassId` gets the
  ref too. Rejected: separate `classTier` / `tier` fields next to the tokens (the first draft; a second field to keep in
  step on every carrier). The type change of `classId` / `baseClassId` is a wire break: the platform reads the old
  string form until the gate of [`044`](044-chronicle-agnostic-contract-delivery.md) §2.
- **No `active` flag on a roster entry** (above).
- **The `subclasses` → `classes` rename shipped as two adapter releases** (a `@Deprecated` window, then removal). It
  predates the repo rule "one breaking release, straddle on the platform" (root `CLAUDE.md`) and is its precedent of
  the older shape; `CharacterSubclassDbDto` and `getSubclasses()` are gone.

## Out of scope

- `class_index` (engine slot) on the wire: the platform addresses a class by its `CharacterClassRef`.
- Flat `exp` / `sp` on `CharacterDbDto`.

## Open questions

None.

## Tests

- `CharacterDbDtoTest` — `classes`, `classId` and `baseClassId` refs round-trip through builder / `toBuilder` /
  `equals` / `hashCode` / `toString`; the list stays unmodifiable.
- `CharacterClassDbDtoTest` — round-trip of the ref; `classId` and `kind` required.
- `CharacterClassRefTest` — `clazz` and `tier` required; equality by both.
- `CharacterRuntimeDto` test — the class fields round-trip; `hash(...)` changes when the token or the tier of
  `classId`, `level` or `sp` change.
