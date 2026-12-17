## 1. api (`nx-gs-adapter-api`)

- [x] 1.1 Package `kafka.commands.item.augmentation`: `RollItemAugmentationCommand` / `Result`, `CheckRollItemAugmentationCommand` / `Result` (`entries`, top-level `candidate`), `ApplyItemAugmentationCommand` / `Result`, `ItemAugmentationRefusal`; `model/`: `ItemAugmentationRefusalReason`, `AugmentationRollOutcome`, `AugmentationRollEntry`, `AugmentationCandidate`, `AugmentationMaterial`; constructor validation and unit tests (JSON round trip, rejected payloads)
- [x] 1.2 `kafka.sync.settings.app.ItemAugmentationSettings` (`enabled`, `rollFee`) as the nullable `character.itemAugmentation` group on `CharacterSettings`; `ItemAugmentationRules` with `rollFee()` on `CharacterRules.itemAugmentation()`
- [x] 1.3 `NxAugmentationCandidates` capability (`put`, `find(characterId)`, `delete`, `deleteIfRollKey`, `pruneOld`) and its row type, `NxAdapter.augmentationCandidates()`
- [x] 1.4 `EtcItemType.LIFE_STONE` and `LifeStone#etcItemType()`; `ItemAugmentation` Javadoc: options compacted in order, no option = `null`; tests
- [x] 1.5 `nx-gs-adapter-api/CLAUDE.md` package map: the augmentation command family, the candidate store, the subtype

## 2. core (`nx-gs-adapter-core`)

- [x] 2.1 Key catalog: `app.character.item-augmentation.enabled`, `app.character.item-augmentation.roll-fee.{enabled,item-template-id,item-template-count}`; reference file `l2nx-app.properties` (`AppSettingsFileTest`)
- [x] 2.2 Settings publisher fills `character.itemAugmentation`; tests
- [x] 2.3 Candidate store implementation over `l2nx_augmentation_candidates` (the receipts store pattern: `Connection` methods, throws before `migrateSchema()`, upsert by character, `deleteIfRollKey`, 30-day `pruneOld` that keeps rows of open roll receipts; the host calls it next to the receipts `pruneOld`); tests on PostgreSQL, MariaDB and MySQL

## 3. db-migrations (`nx-gs-db-migrations`)

- [x] 3.1 Formatted SQL changeset creating `l2nx_augmentation_candidates` (key `character_id`, columns of the spec, index on `rolled_at`), a `dbms:` changeset per engine family where they differ, included from `changelog.xml`; migration test on every engine

## 4. Docs

- [x] 4.1 `docs/public/{en,ru}/configuration.md`: the four keys (`DocsCoverageTest`)
- [x] 4.2 `docs/public/{en,ru}/migration.md`: the api, core and db-migrations versions together, the new commands, `LIFE_STONE` and its order (platform before host), the new table
- [x] 4.3 `docs/public/{en,ru}/modules/nx-gs-adapter-api.md`: section "Augmenting an item" (the three commands, browse mode, refusals), `rollFee` in the fee lists, the `NxAugmentationCandidates` host capability, `LIFE_STONE`; EN and RU together
- [x] 4.4 Index rows: `docs/specs/009-commands/catalog.md` (commands, owner-verification list, `requestNow` table, api release changes), `docs/specs/038-app-offline-sessions.md` (keys, R33), `docs/specs/041-settings-sync.md` (group), `docs/CLAUDE.md`, root `CLAUDE.md`
