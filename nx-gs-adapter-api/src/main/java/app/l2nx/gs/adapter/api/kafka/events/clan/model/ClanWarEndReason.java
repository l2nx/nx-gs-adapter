package app.l2nx.gs.adapter.api.kafka.events.clan.model;

import app.l2nx.gs.adapter.api.Vocabularies;
import org.jspecify.annotations.Nullable;

/**
 * How a war ended, the {@link ClanLogMetadataKey#REASON} of {@link ClanLogType#WAR_ENDED}. Open vocabulary.
 */
public enum ClanWarEndReason {
    SURRENDER,

    /** The war was stopped without a surrender. */
    PEACE,

    EXPIRED,

    /** One of the two clans was disbanded. */
    DISBANDED;

    public static @Nullable ClanWarEndReason fromToken(@Nullable String token) {
        return Vocabularies.fromToken(ClanWarEndReason.class, token);
    }
}
