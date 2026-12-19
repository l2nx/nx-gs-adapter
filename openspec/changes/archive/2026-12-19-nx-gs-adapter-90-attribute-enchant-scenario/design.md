# Design

## Contract

```java
public interface Scenario<R, F extends Enum<F>> {
    Step<R, F> start();
    Step<R, F> onPacket(byte[] packet);   // opcode + body, decrypted
    Step<R, F> noMoreReplies();
}

public sealed interface Step<R, F extends Enum<F>> {
    record Send<R, F extends Enum<F>>(List<byte[]> packets) implements Step<R, F> {}
    record Wait<R, F extends Enum<F>>() implements Step<R, F> {}
    record Done<R, F extends Enum<F>>(R outcome) implements Step<R, F> {}
    record Refused<R, F extends Enum<F>>(F reason) implements Step<R, F> {}
    record Unanswered<R, F extends Enum<F>>(@Nullable F hint) implements Step<R, F> {}
}
```

`Done`, `Refused` and `Unanswered` end the scenario; the runner calls nothing after them. One instance serves one command and one thread.

`noMoreReplies` means: an embedded host finished handling what was sent; a headless host waited long enough.

## Attribute enchant, protocol 557

| Step | Sends | Goes on when | Ends when |
| --- | --- | --- | --- |
| 1 | `CUseItem(stone)` | `SExChooseInventoryAttributeItem` lists the item | message 1065; no more replies |
| 1, item not listed | `CExChooseInventoryAttributeItem(-1, 0)`, the cancel | | message 2145; no more replies: `STONE_NOT_APPLICABLE` either way |
| 2 | `CExChooseInventoryAttributeItem(item, count)` | | `SExAttributeEnchantResult`; messages 2143, 2146, 2150; no more replies |

| What came | Step 1 | Step 2 |
| --- | --- | --- |
| message 1065 (a store is open) | `STORE_OR_TRADE_OPEN` | ignored |
| message 2143 (a store is open) | ignored | `STORE_OR_TRADE_OPEN` |
| 2146 (requirement not met), 2150 (another attribute) | ignored | `STONE_NOT_APPLICABLE` |
| 2145 (cancelled), then no result | ignored | `Unanswered(STONE_NOT_APPLICABLE)` |
| 301 or 302 (items disappeared), then no result | ignored | an exception: the outcome is unknown |
| 351 (not enough items), then no result | ignored | `Unanswered(MATERIAL_NOT_FOUND)` |
| `ActionFail`, then nothing else | `ACTIONS_DISABLED` | `Unanswered(ACTIONS_DISABLED)` |
| nothing | `ACTIONS_DISABLED` | `Unanswered(null)` |

`stopReason` comes from the numbers, with `attempts = successCount + failCount` and `stones` from `SExChooseInventoryAttributeItem`:

1. `attempts < min(count, stones)`: `LIMIT_REACHED`
2. `attempts = count`: `COUNT_DONE`
3. otherwise: `STONES_EXHAUSTED`

## Decisions

- **A scenario belongs to its protocol, the contract does not.** Another protocol has other packets and other steps, but a host runs all of them with one runner. Rejected: the contract inside `p557/mapper`, the `p140` mapper would depend on `p557`.
- **The scenario knows no socket, thread, timer or game rule.** It only says what is next. The game rules stay in the server's packet handler.
- **Message 2145 is not a refusal by itself.** The server sends it for a refusal, and also right before the result of a batch that met the cap early, or in place of that result after the stones are gone. The scenario waits for the result and without one only hints at the refusal.
- **Items that disappeared without a result are an unknown outcome.** A server that tells so has spent the stones, so not even an embedded host may read the silence as a refusal.
- **An item the server does not list ends in a cancel.** The server holds the used stone as chosen until a second request comes, and meanwhile may refuse a live player a restart or a logout. Every answer to the second request drops the stone, so only this branch needs it. `-1` is what the reference servers read as a cancel; the count `0` has not been seen in a capture.
- **Silence after the second request is `Unanswered`, not a refusal.** An embedded host knows its handler ended, so for it nothing happened. A headless host may have lost the answer after the stones were spent, so for it the outcome is unknown. The scenario cannot tell them apart and does not pretend to.
- **`ActionFail` and 351 never end step 2 at once.** In a live session they also arrive for other reasons, and a false refusal after the spend would hide a real result. They only give the hint.
- **A broken result packet throws.** The stones may be spent by then; the runner must treat it as an unknown outcome, not as silence.
- **The outcome holds only what the packets say:** attribute, power before and after, counts, stop reason. Item rows, the app fee and the time come from the runner. Rejected: building `EnchantItemAttributeResult` here, it would need the inventory.
- **The runner checks the item and the stone before it starts:** they exist, have the templates the command names, and the stone is an attribute stone. The server really uses whatever item it is given, a potion included. It has the inventory; the scenario does not.
- **`COUNT_DONE` when the cap is met exactly on the last asked attempt** (owner, 2026-12-19), and `STONES_EXHAUSTED` when it is met on the last stone, for the same reason. The protocol does not tell this case apart and the power is right. Rejected: the host computes the cap, it brings a game rule back.
- **One version with the protocols.** A command's packets and its scenario change together.

## Sources of the layouts

Two independent servers agree on all four layouts and opcodes: a public open-source Essence build and a reference host. `CUseItem` is also confirmed by a capture of the stock client. The other three have not been seen in a capture: their golden tests say so in the name.

## Threat model

No new trust boundary in this change. The scenario reads packets from a game server; a malformed one raises a decode error and allocates nothing beyond the packet. A list size above what the body holds is refused.

## Open questions

None.
