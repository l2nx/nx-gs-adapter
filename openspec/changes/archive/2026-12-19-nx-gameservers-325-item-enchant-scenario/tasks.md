## 1. Contract (`protocols/game/scenario`)

- [x] 1.1 `EnchantItemOutcome`

## 2. Packets (`protocols/game/p557/packet`)

- [x] 2.1 `CExTryToPutEnchantTargetItem`, `CExTryToPutEnchantSupportItem`, `CRequestEnchantItem`, opcodes, golden tests
- [x] 2.2 `SChooseInventoryItem`, `SExPutEnchantTargetItemResult`, `SExPutEnchantSupportItemResult`, `SEnchantResult`, opcodes, golden tests

## 3. Mapper (`protocols/game/p557/mapper`)

- [x] 3.1 `EnchantItemScenario`; tests for every row of the design's tables, with and without a support item, answers about other items, foreign packets between the replies

## 4. Docs and version

- [x] 4.1 `README.md`, `CLAUDE.md`, `docs/public/{en,ru}/` where they name the scenarios; version `2.2.0`
