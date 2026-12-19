# Design

## Contract

```java
/** level is null iff the item was destroyed; received holds the crystals */
public record EnchantItemOutcome(
        @Nullable EnchantFailureOutcome failureOutcome, @Nullable Integer enchantLevel, List<ReceivedItem> received) {}
```

`failureOutcome` is `null` on a success, as in `EnchantItemResult`. The signatures of `Scenario` and `Step` do not change; the Javadoc of `Unanswered` says that a runner inside the server refuses only when nothing was spent, for every scenario.

## Packets

| Record | Opcode | Body |
| --- | --- | --- |
| `CExTryToPutEnchantTargetItem` | `0xD0:0x49` | `d` item |
| `CExTryToPutEnchantSupportItem` | `0xD0:0x4A` | `d` support item, `d` item |
| `CRequestEnchantItem` | `0x5F` | `d` item, `c` 0 |
| `SChooseInventoryItem` | `0x7C` | `d` scroll template |
| `SExPutEnchantTargetItemResult` | `0xFE:0x82` | `d` item, 0 when refused |
| `SExPutEnchantSupportItemResult` | `0xFE:0x83` | `d` support item, 0 when refused |
| `SEnchantResult` | `0x87` | `d` result, `d` crystal template, `q` crystal count, `d` reward template, `q` reward count, `d` level |

A capture of the stock client confirms all but the two support item packets and every failure in `SEnchantResult`: those layouts come from reference servers, and their golden tests say so in the name.

## Exchange

| Step | Sends | Goes on when |
| --- | --- | --- |
| 1 | `CUseItem(scroll)` | `SChooseInventoryItem` with the scroll's template |
| 2 | `CExTryToPutEnchantTargetItem(item)` | `SExPutEnchantTargetItemResult` with the item |
| 3, only with a support item | `CExTryToPutEnchantSupportItem(support, item)` | `SExPutEnchantSupportItemResult` with the support item |
| 4 | `CRequestEnchantItem(item)` | |

An answer about another scroll, item or support item is not the scenario's: it waits on.

### Before the request

| What came | Ends with |
| --- | --- |
| message 1065 (a store is open) in step 1 | `Refused(STORE_OR_TRADE_OPEN)` |
| message 2188 (an enchant is in progress) in step 1 | `Refused(CHARACTER_BUSY)` |
| 0 in the answer of step 2 after message 424 (the scroll does not fit) | `Refused(SCROLL_NOT_APPLICABLE)` |
| 0 in the answer of step 2 without it | `Refused(ACTIONS_DISABLED)` |
| 0 in the answer of step 3 | `Refused(SCROLL_NOT_APPLICABLE)` |
| no more replies | `Refused(ACTIONS_DISABLED)` |

### After the request

| What came | Ends with |
| --- | --- |
| result 0 | success, the packet's level, lower than before for a cursed scroll |
| result 1 | `DESTROY`, the crystals in `received` |
| result 4 | `DESTROY`, nothing received |
| result 6 after message 1517 | `RESET`, the packet's level |
| result 6, level below `expectedEnchantLevel` | `DECREASE`, the packet's level |
| result 6, level equal to it | `RETAIN` |
| result 2 | `Unanswered(hint)` |
| message 1688 (a store is open) | `Refused(STORE_OR_TRADE_OPEN)` |
| no more replies | `Unanswered(hint)` |
| another result, result 1 or 4 after message 1517, a kept item above `expectedEnchantLevel`, an unreadable packet | an exception: the outcome is unknown |

The hint comes from message 355 (`SCROLL_NOT_APPLICABLE`) or 351 (`MATERIAL_NOT_FOUND`); without them there is none.

## Decisions

- **No mark on the request that spends** (owner, 2026-12-19). It would only let a runner that lost the server before that request say that nothing was spent; without it the answer is a cautious unknown outcome, and nothing is spent twice either way.
- **Result 2 after the request is `Unanswered`, not a refusal.** Servers send it for a refusal and for an error after the scroll is gone. A runner with the inventory compares the scrolls; one without knows that the outcome is unknown.
- **A destroyed item after the reset message is an unknown outcome.** Some servers answer a reset with result 1 while the item is still there; `DESTROY` would be a guess.
- **`RESET` by the message, not by the level.** A reset and a decrease can end on the same level.
- **The reward pair of `SEnchantResult` is read, not reported.** Servers may only announce it; the runner sees what the character got in the inventory.
- **The window stays open after the attempt, as with the client.** Closing it is the runner's: an embedded host clears its own state, a headless one sends its client's cancel. Rejected: a cancel in the scenario, its answer is another `SEnchantResult` an online player would see.
- **No parameter for client builds yet.** The only known form with extra packets has no capture of a failure; adding a parameter later breaks nobody.

## Threat model

No new trust boundary. The scenario builds packets from checked ids of the command and reads packets of a game server; a malformed one raises a decode error. The server uses whatever item it is given, so the runner checks before the start that the scroll is an enchant scroll, as for the attribute stone.

## Open questions

None.
