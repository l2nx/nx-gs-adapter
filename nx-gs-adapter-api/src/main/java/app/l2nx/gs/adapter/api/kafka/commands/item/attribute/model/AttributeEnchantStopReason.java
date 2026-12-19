package app.l2nx.gs.adapter.api.kafka.commands.item.attribute.model;

/**
 * {@link #LIMIT_REACHED} is a batch the cap cut short: a last asked attempt or a last stone that met the cap answers
 * {@link #COUNT_DONE} or {@link #STONES_EXHAUSTED}, since the client's packets do not tell the two apart. The other
 * reasons win in declaration order when several hold.
 */
public enum AttributeEnchantStopReason {
    /** The engine's cap forbids the next attempt; the power may stay below it when the stone's step does not divide it. */
    LIMIT_REACHED,

    COUNT_DONE,

    STONES_EXHAUSTED,

    /** Embedded host: every attempt the fee covers ran, fewer than the count, with stones left. */
    INSUFFICIENT_FEE
}
