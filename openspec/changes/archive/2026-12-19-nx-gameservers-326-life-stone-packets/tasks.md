## 1. Packets (`protocols/game/p557/packet`)

- [x] 1.1 `CRequestRefine` (`D0:3E`), `CExApplyVariationOption` (`D0:24B`), opcodes, golden tests
- [x] 1.2 `SExVariationResult` (`FE:57`), `SExApplyVariationOption` (`FE:309`), opcodes, golden tests

## 2. Mapper (`protocols/game/p557/mapper`)

- [x] 2.1 `RollItemAugmentationScenario` with tests for every scenario of the delta
- [x] 2.2 `ApplyItemAugmentationScenario` with tests for every scenario of the delta
- [x] 2.3 An open store is `CHARACTER_BUSY` in `EnchantItemScenario` and `EnchantItemAttributeScenario`

## 3. Docs and version

- [x] 3.1 Javadoc of the augmentation commands and refusal reasons, `CLAUDE.md`, `docs/public/{en,ru}/` where they state the old behaviour; protocols version `2.3.0`
