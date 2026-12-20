## 1. Api

- [x] 1.1 `SetItemEquippedCommand`, `UseItemCommand`, results, `ItemUseRefusalReason`, refusal extension keys; JSON and validation tests on Java 8
- [x] 1.2 `ItemTemplate.equippable`, `ItemTemplate.usable` and tests

## 2. Scenarios

- [x] 2.1 Parameters of `SSystemMsg`, golden tests; the encoded form without parameters does not change
- [x] 2.2 `SetItemEquippedScenario`, tests for every row of the table, an update about another item, a foreign packet
- [x] 2.3 `UseItemScenario`, the same, with an unchanged count and a reuse message of another item

## 3. Docs and versions

- [x] 3.1 `docs/specs/009-commands/catalog.md`, `docs/public/{en,ru}`, `CLAUDE.md`; api `0.170.0`, protocols `2.5.0`
