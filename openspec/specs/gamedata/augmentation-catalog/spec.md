# gamedata/augmentation-catalog Specification

## Purpose

The build-agnostic augmentation catalog on the gd-sync stream: the entities `itemoption`, `lifestone` and
`augmentationtargetgroup`, their DTOs (`kafka.sync.gd.itemoption`, `kafka.sync.gd.augmentation.*`,
`kafka.sync.gd.StatModifier`) and enums (`domain.item.ItemSkillType`, `LifeStoneGrade`, `ItemOptionQuality`), and the
item subtype `LIFE_STONE` the registry gives a life stone's item template. The host computes every probability with its
own roll code and checks applicability with the check its refine packet uses; the platform stores the result and never
repeats the engine's algorithm. The module mechanics (burst protocol, readiness, `null` vs empty snapshot) are in
`docs/specs/030-gamedata-sync/spec.md`; the naming rules N1-N10 of `docs/specs/030-gamedata-sync/skill-contract.md`
apply unchanged.

Parent: `gamedata/augmentation-outcome`

## Requirements

### Requirement: Augmentation entities

The gd-sync stream SHALL carry three entities, each a full snapshot with one record per aggregate: `itemoption` (pk
`ItemOption.id`, `ItemOptionProvider`), `lifestone` (pk `LifeStone.itemTemplateId`, `LifeStoneProvider`) and
`augmentationtargetgroup` (pk `AugmentationTargetGroup.id`, `AugmentationTargetGroupProvider`). All pks are numeric.

#### Scenario: Unknown entity on an older consumer

- **WHEN** a host sends `lifestone` to a consumer that does not route it
- **THEN** the consumer skips the entity and the rest of the stream is unaffected

### Requirement: Complete aggregates

Nested lists of a record SHALL be the complete set of its aggregate, so the consumer replaces its rows with them. A
`LifeStone` is one record with all its outcomes; no per-record size guard applies.

#### Scenario: Outcome removed by the engine

- **WHEN** a stone's next snapshot lacks an outcome it had
- **THEN** the consumer drops that outcome with the record's replacement

### Requirement: Catalog packages

The types SHALL sit under `app.l2nx.gs.adapter.api.`: `kafka.sync.gd` (`StatModifier`, shared with `skill`),
`kafka.sync.gd.itemoption` (`ItemOption`, `ItemOptionSkill`), `kafka.sync.gd.augmentation.lifestone` (`LifeStone`,
`AugmentationOutcome`), `kafka.sync.gd.augmentation.targetgroup` (`AugmentationTargetGroup`), `domain.item` (the
enums), `spi.provider` (the three providers).

#### Scenario: Enchant options

- **WHEN** an enchant feature references an option id
- **THEN** it reads the same `itemoption` catalog, which sits outside `augmentation`

### Requirement: Item option

`ItemOption` SHALL carry `id` (`int`, one id space for augmentation and enchant options), `statModifiers`
(`List<StatModifier>`, empty when none) and `skills` (`List<ItemOptionSkill>`, empty when none). An option with no
bonus is still sent: other data references its id. `itemoption` sends every option the engine loaded, enchant options
included.

#### Scenario: Option without a bonus

- **WHEN** the engine defines an option with no stats and no skills
- **THEN** it is sent with two empty lists

### Requirement: Item option skill

`ItemOptionSkill` SHALL carry `skillId`, `skillLevel`, `type` (`ItemSkillType`, nullable when the engine token has no
exact meaning), `typeRaw` (`String`, never empty) and `chancePercent` (`Double`, `0 < p <= 100`, present exactly for the
chance events). `EQUIPPED` is a granted skill; with an event type the skill is cast with `chancePercent` on that event.

#### Scenario: Chance without a chance event

- **WHEN** a builder gets `type = EQUIPPED` with a `chancePercent`
- **THEN** it rejects the option skill

#### Scenario: Unknown type

- **WHEN** a consumer reads a `type` it does not know
- **THEN** it reads `null`, keeps the option, and `typeRaw` tells what it was

### Requirement: Option skill validation

The builder SHALL check the pairing of type and chance and reject `EQUIPPED_ENCHANT` (the option has no threshold
field). The constructor SHALL check only `typeRaw` and the range, so a zero chance is rejected and a type unknown to the
consumer does not reject the option.

#### Scenario: Zero chance

- **WHEN** an option skill carries `chancePercent = 0`
- **THEN** the constructor rejects it: an event that never fires is not sent

### Requirement: Stat modifier of an option

`StatModifier` SHALL follow the skill contract §2.6 and N7. An option whose bonus the engine expresses as effects maps
them by the `STAT_MODIFIER` membership rule; a stat with no exact canonical meaning is `stat = null` with `statRaw`
kept.

#### Scenario: Non-canonical stat

- **WHEN** an option raises a stat the vocabulary has no exact token for
- **THEN** the modifier carries `stat = null` and the engine token in `statRaw`

### Requirement: Life stone

`LifeStone` SHALL carry `itemTemplateId` (`int`), `grade` (`LifeStoneGrade`, nullable), `gradeRaw` (`String`, nullable
only when the engine has no grade), `level` and `minCharacterLevel` (`Integer`, nullable), `augmentationTargetGroupIds`
(`List<Integer>`, no repeats: every group whose items the engine accepts with the stone) and `outcomes`
(`List<AugmentationOutcome>`, every outcome with a non-zero probability).

#### Scenario: Group without outcomes

- **WHEN** the engine accepts the stone on a group but rolls nothing for it
- **THEN** the group is listed without outcomes: a roll on it yields no option, which the engine refuses before any
  spend

### Requirement: Life stone invariants

The `LifeStone` constructor SHALL reject `grade != null` with `gradeRaw = null`, an outcome referencing an unlisted
group, a repeated `(augmentationTargetGroupId, slot, itemOptionId)`, and chances of one `(group, slot)` above 100 beyond
`LifeStone.CHANCE_SUM_TOLERANCE_PERCENT` (`1e-6`). A consumer re-checking the sum uses the same tolerance.

#### Scenario: Slot sum over 100

- **WHEN** the outcomes of one group and slot add up to 100.5
- **THEN** the constructor rejects the stone and the provider skips it with a logged reason

### Requirement: Augmentation outcome

`AugmentationOutcome` SHALL carry `augmentationTargetGroupId`, `slot` (`1` = low 16 bits, `2` = high 16 bits of the
augmentation word), `itemOptionId` and `chancePercent` (`double`, final, `0 < p <= 100`). `chancePercent` is the
marginal of one slot; marginals of different slots are not independent.

#### Scenario: Any-slot chance

- **WHEN** a consumer wants the chance of an option in any slot
- **THEN** it cannot derive it from the marginals, since a roll may decide both slots together

### Requirement: Augmentation target group

`AugmentationTargetGroup` SHALL carry `id` (`int`, the host key, stable across snapshots) and `itemTemplateIds`
(`List<Integer>`): the templates that enter the roll the same way, so a stone yields the same outcomes for every member.
The wire carries no kind of the group; the consumer derives it from the member templates.

#### Scenario: Group kind

- **WHEN** a consumer needs to know whether a group holds weapons or jewelry
- **THEN** it reads the member templates in its item catalog

### Requirement: Group membership

Group members SHALL be the templates that pass the engine's template-level applicability check, the predicate the
refine packet calls; per-instance conditions (already augmented, equipped) are not part of the catalog. A target type
the server switched off is neither listed on a stone nor sent as a group.

#### Scenario: Target type off

- **WHEN** a server's configuration disables jewelry augmentation
- **THEN** no jewelry group is sent and no stone lists one

### Requirement: Enum evolution

The catalog enums SHALL evolve append-only: a consumer reads an unknown constant as `null`; a constant is renamed or
removed only in a breaking api release.

#### Scenario: New constant

- **WHEN** a host sends a `LifeStoneGrade` an older consumer does not know
- **THEN** the consumer reads `null` and keeps the stone

### Requirement: Option skill types

An engine option SHALL use the `ItemSkillType` constants `EQUIPPED`, `ON_PHYSICAL_HIT`, `ON_MAGIC_SKILL_CAST` and
`ON_NORMAL_ATTACK_CRITICAL_HIT` (vocabulary in `docs/specs/030-gamedata-sync/spec.md` §8.1); a build whose options use
another constant sends it as is.

#### Scenario: Essence cast on equip

- **WHEN** an Essence option casts a skill on equip
- **THEN** the host sends the matching constant of §8.1

### Requirement: Life stone grades

`LifeStoneGrade` SHALL be `NONE` (the plain stone), `MID`, `HIGH`, `TOP`, `JEWELRY`, `GREAT`. `grade = null` is not
`NONE`: it means no canonical grade. Lower stone tiers of other lines are added with the first provider that sends them.

#### Scenario: Stone of a line without grades

- **WHEN** a host's build has no life stone grades
- **THEN** it sends `grade = null` and `gradeRaw = null`

### Requirement: Option quality

`ItemOptionQuality` SHALL be `YELLOW`, `BLUE`, `PURPLE`, `RED`, the tooltip colour of an option, lowest first. No DTO
carries it yet; a host that later sends option quality uses these tokens.

#### Scenario: Quality from the client patch

- **WHEN** the platform needs an option's quality today
- **THEN** it takes it from the client patch, with these tokens

### Requirement: Probabilities from the roll code

A host SHALL compute each `(stone, group, slot)` marginal exactly from its roll code by walking its random draws, never
by sampling; outcomes with probability zero are not sent. A slot whose list gives its remainder to the last entry sums
to 100 unless the list is empty.

#### Scenario: Slot that can stay empty

- **WHEN** a slot's outcomes sum below 100
- **THEN** the engine can leave that slot empty

### Requirement: Provider readiness and isolation

Each provider SHALL return `null` until the host has loaded the data. It builds each aggregate on its own, catches the
constructor's `IllegalArgumentException`, logs the aggregate key with the reason and skips it; a `snapshot()` that
throws aborts the whole snapshot.

#### Scenario: One broken stone

- **WHEN** one stone of the engine violates an invariant
- **THEN** the provider logs and skips it, and the rest of the `lifestone` snapshot is sent

### Requirement: Item augmentation value

`ItemAugmentation` SHALL report the options an item carries compacted in the engine's order: `option1Id` is the first
option present, `option2Id` (nullable) the second. An augmentation with no option is reported as none (`null`), never
as `option1Id = 0`.

#### Scenario: Only the second slot rolled

- **WHEN** the engine left the first slot of an augmentation empty and filled the second
- **THEN** the item reports that option as `option1Id` and `option2Id = null`

#### Scenario: Item without options

- **WHEN** an item carries no augmentation option
- **THEN** the item reports `augmentation = null`

### Requirement: Life stone item subtype

`EtcItemType` SHALL carry `LIFE_STONE` (glossary `item-subtype`, term `life-stone`). A template is `type = ETC` and
`etcItemType = LIFE_STONE` exactly when it has a `lifestone` record on this server; the value comes only from
`LifeStone#etcItemType()`, read by the item-template provider from the registry object the `lifestone` provider reads.

#### Scenario: Registry decides

- **WHEN** the engine types a life stone template as a material and the registry holds it
- **THEN** the item template is sent with `etcItemType = LIFE_STONE`

#### Scenario: Not a life stone on this server

- **WHEN** a template carries a life stone name but the engine's registry does not accept it
- **THEN** it keeps the subtype the host maps from its engine type and the app's picker does not show it

### Requirement: Life stone subtype rollout

A host without the `lifestone` provider SHALL send no `LIFE_STONE`. The value follows the new-value order: api release,
the platform's allowable subtype values, then the host.

#### Scenario: Platform first

- **WHEN** the api with `LIFE_STONE` is released
- **THEN** the platform accepts the value before any host sends it

## Decisions

- **Three entities, not one** (`itemoption`, `lifestone`, `augmentationtargetgroup`): `SNAPSHOT_COMPLETE` + `count`
  and the stale-row delete by `syncId` work per entity.
- **The host computes every probability with its own roll code** and checks applicability with the same check its
  refine packet uses; the platform stores the result and never repeats the algorithm, because roll algorithms differ
  between builds and a platform copy breaks silently.
- **The option catalog sits outside `augmentation`**: enchanting references the same option ids.
- **The group carries no kind on the wire**: the consumer derives it from the member templates through its item
  catalog, so the wire does not duplicate the catalog.
- **`grade = null` is not `NONE`**: `NONE` is the plain stone, `null` is "no canonical grade".
- **`LIFE_STONE` comes only from the registry** (new): the item-template provider asks the same registry object the
  `lifestone` provider reads, as `ATTRIBUTE_STONE` and the enchant subtypes do, so the registry and the subtype cannot
  disagree.

## Out of scope

- A third option slot (`option3Id` on `ItemAugmentation`, a slot above 2 in the catalog): no build in sight fills one;
  it comes additively with the first build that does.
