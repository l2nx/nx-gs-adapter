package app.l2nx.gs.adapter.api.kafka.events.castle;

import app.l2nx.gs.adapter.api.Vocabularies;
import org.jspecify.annotations.Nullable;

/**
 * How a castle siege ended, the {@link SiegeFinishedEvent#getOutcome()} token; the wire string is {@link #key()}. Open
 * vocabulary: an unknown token reads as {@code null}.
 */
public enum SiegeOutcome implements Vocabularies.Keyed {
    CAPTURED("captured"),

    DEFENDED("defended"),

    /** Unowned at siege end: {@code winnerClanId} is {@code null}. */
    DRAW("draw");

    private final String key;

    SiegeOutcome(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }

    public static @Nullable SiegeOutcome fromToken(@Nullable String token) {
        return Vocabularies.fromToken(SiegeOutcome.class, token);
    }
}
