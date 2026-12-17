## 1. API

- [x] 1.1 `AugmentationCandidateRow.rolledAt` (`Instant`, required), whole seconds, builder, equals; tests (the SPI row is not on the wire)
- [x] 1.2 `NxAugmentationCandidates.pruneOld(Duration)`, drop `RETENTION`
- [x] 1.3 `RollItemAugmentationResult.candidateExpiresAt` (required exactly with `CANDIDATE`) and `AugmentationCandidate.expiresAt`; validation and Gson tests
- [x] 1.4 `ItemAugmentationRules.candidateTtl()` (`Duration`)

## 2. Core

- [x] 2.1 App settings catalog key `app.character.item-augmentation.candidate-ttl-seconds` (30..3600, default 300), reference file, `AppSettingsFileTest`
- [x] 2.2 `JdbcAugmentationCandidates`: write the row's `rolledAt`, return it from `find`, `pruneOld(age)`; integration tests

## 3. Docs

- [x] 3.1 `docs/public/{en,ru}/configuration.md` key row, `migration.md` section for the new api/core versions
