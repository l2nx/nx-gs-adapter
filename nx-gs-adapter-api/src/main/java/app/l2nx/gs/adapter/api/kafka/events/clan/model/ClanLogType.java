package app.l2nx.gs.adapter.api.kafka.events.clan.model;

import app.l2nx.gs.adapter.api.Vocabularies;
import app.l2nx.gs.adapter.api.domain.clan.ClanSubunitType;
import app.l2nx.gs.adapter.api.kafka.events.clan.ClanLogEvent;
import org.jspecify.annotations.Nullable;

/**
 * Types of {@link ClanLogEvent}, wire token = constant name. Open vocabulary: a consumer keeps an event of an unknown
 * type. Per type: who {@code character} and {@code actor} are and which {@link ClanLogMetadataKey metadata keys} it fills.
 */
public enum ClanLogType {

    /** {@code character}: the founder. */
    CLAN_CREATED,

    /** {@code actor}: who disbanded it. */
    CLAN_DISBANDED,

    /** {@code character}: the new member, {@code actor}: who admitted; {@link ClanLogMetadataKey#SUBUNIT}. */
    MEMBER_JOINED,

    /**
     * {@code character}: the member, {@code actor}: who kicked; {@link ClanLogMetadataKey#REASON} a
     * {@link ClanMemberLeaveReason}.
     */
    MEMBER_LEFT,

    /**
     * {@code character}: the member, {@code actor}: who moved; {@link ClanLogMetadataKey#FROM_SUBUNIT},
     * {@link ClanLogMetadataKey#TO_SUBUNIT}.
     */
    MEMBER_SUBUNIT_CHANGED,

    /** {@code character}: the new leader, {@code actor}: who initiated; the previous leader is the prior event. */
    LEADER_CHANGED,

    /** {@link ClanLogMetadataKey#LEVEL}: the new level. */
    LEVEL_CHANGED,

    /**
     * {@code character}: the subunit's leader, {@code actor}: who created; {@link ClanLogMetadataKey#SUBUNIT},
     * {@link ClanLogMetadataKey#NAME}. Never {@link ClanSubunitType#MAIN}.
     */
    SUBUNIT_CREATED,

    /** {@code character}: the new subunit leader, {@code actor}: who appointed; {@link ClanLogMetadataKey#SUBUNIT}. */
    SUBUNIT_LEADER_CHANGED,

    /** {@code alliance}: the alliance joined. */
    ALLIANCE_JOINED,

    /** {@code alliance}: the alliance left. */
    ALLIANCE_LEFT,

    /** {@code opponentClan}: the clan this clan declared war on; {@code actor}: who declared. */
    WAR_DECLARED,

    /** {@code opponentClan}: the clan that declared war on this clan. */
    WAR_DECLARED_AGAINST,

    /** {@code opponentClan}: the war became mutual. */
    WAR_STARTED,

    /** {@code opponentClan}; {@link ClanLogMetadataKey#REASON} a {@link ClanWarEndReason}. */
    WAR_ENDED,

    /** {@link ClanLogMetadataKey#RESIDENCE_TYPE}, {@link ClanLogMetadataKey#RESIDENCE_ID}. */
    RESIDENCE_ACQUIRED,

    /** {@link ClanLogMetadataKey#RESIDENCE_TYPE}, {@link ClanLogMetadataKey#RESIDENCE_ID}. */
    RESIDENCE_LOST;

    public static @Nullable ClanLogType fromToken(@Nullable String token) {
        return Vocabularies.fromToken(ClanLogType.class, token);
    }
}
