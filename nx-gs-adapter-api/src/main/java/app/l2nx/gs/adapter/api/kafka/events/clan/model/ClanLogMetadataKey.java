package app.l2nx.gs.adapter.api.kafka.events.clan.model;

import app.l2nx.gs.adapter.api.Vocabularies;
import app.l2nx.gs.adapter.api.domain.clan.ClanSubunitType;
import app.l2nx.gs.adapter.api.domain.residence.ResidenceType;
import app.l2nx.gs.adapter.api.kafka.events.clan.ClanLogEvent;
import org.jspecify.annotations.Nullable;

/**
 * Keys of the {@link ClanLogEvent} {@code metadata} map; the wire string is {@link #key()}. Open vocabulary: hosts may
 * add keys, consumers ignore unknown ones. Values are scalars; numbers are decimal strings.
 */
public enum ClanLogMetadataKey implements Vocabularies.Keyed {

    /** A {@link ClanSubunitType} name. */
    SUBUNIT("subunit"),

    /** A {@link ClanSubunitType} name. */
    FROM_SUBUNIT("fromSubunit"),

    /** A {@link ClanSubunitType} name. */
    TO_SUBUNIT("toSubunit"),

    /** A {@link ClanMemberLeaveReason} or {@link ClanWarEndReason} name, by the event type. */
    REASON("reason"),

    /** The clan's new level. */
    LEVEL("level"),

    /** The name of the created subunit. */
    NAME("name"),

    /** A {@link ResidenceType} name. */
    RESIDENCE_TYPE("residenceType"),

    /** The id of the castle, fortress or clan hall, as in its residence snapshot. */
    RESIDENCE_ID("residenceId");

    private final String key;

    ClanLogMetadataKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }

    public static @Nullable ClanLogMetadataKey fromToken(@Nullable String token) {
        return Vocabularies.fromToken(ClanLogMetadataKey.class, token);
    }
}
