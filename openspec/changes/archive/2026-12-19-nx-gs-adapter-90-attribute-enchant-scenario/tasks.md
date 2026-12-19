## 1. Packets (`protocols/game/p557/packet`)

- [x] 1.1 `CUseItem` (`0x19`: `d` objectId, `d` ctrl) and `CExChooseInventoryAttributeItem` (`0xD0:0x32`: `d` objectId, `q` count), opcodes, golden tests
- [x] 1.2 `SExChooseInventoryAttributeItem` (`0xFE:0x63`: `d` stone template, `q` stone count, six `d` attribute flags, `d` level, `d` size, `d` objectId each) and `SExAttributeEnchantResult` (`0xFE:0x62`: `d` result, `c` weapon, `h` attribute, `h` power before, `h` power after, `h` successes, `h` failures), opcodes, golden tests, a list size beyond the body is refused

## 2. Scenario contract (`protocols/game/scenario`)

- [x] 2.1 Module, `Scenario`, `Step`
- [x] 2.2 `EnchantItemAttributeOutcome`

## 3. Mapper (`protocols/game/p557/mapper`)

- [x] 3.1 Module on `packet`, `scenario` and `nx-gs-adapter-api`
- [x] 3.2 `EnchantItemAttributeScenario`; tests for every row of the design's tables, foreign packets between the replies, 2145 before a result, each stop reason, a broken result packet

## 4. Release and docs

- [x] 4.1 `publish.yml`: the two modules in the `protocols` release; version `2.1.0`
- [x] 4.2 `README.md`, `CLAUDE.md`, `docs/public/{en,ru}/overview.md`
