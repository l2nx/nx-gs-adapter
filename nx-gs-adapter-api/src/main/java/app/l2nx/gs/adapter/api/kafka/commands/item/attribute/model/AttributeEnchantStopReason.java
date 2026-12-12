package app.l2nx.gs.adapter.api.kafka.commands.item.attribute.model;

/**
 * When several reasons hold after an attempt, the first constant in declaration order wins: a last attempt that
 * reached the cap answers {@link #LIMIT_REACHED} even if it also completed the count or used the last stone.
 */
public enum AttributeEnchantStopReason {
    /** The engine's cap forbids the next attempt; the power may stay below it when the stone's step does not divide it. */
    LIMIT_REACHED,

    COUNT_DONE,

    STONES_EXHAUSTED,

    /** Embedded host: the character does not hold the fee of the next attempt. */
    INSUFFICIENT_FEE
}
