package app.l2nx.gs.adapter.api.kafka.events.clan.model;

import app.l2nx.gs.adapter.api.Vocabularies;
import org.jspecify.annotations.Nullable;

/**
 * Why a member left, the {@link ClanLogMetadataKey#REASON} of {@link ClanLogType#MEMBER_LEFT}. Open vocabulary.
 * {@code KICKED} without an actor is a server removal (an academy member who missed the level in time).
 */
public enum ClanMemberLeaveReason {
    LEFT,
    KICKED,
    /** An academy member graduated: reached the academy level and left the clan with the reward. */
    GRADUATED,
    CHARACTER_DELETED;

    public static @Nullable ClanMemberLeaveReason fromToken(@Nullable String token) {
        return Vocabularies.fromToken(ClanMemberLeaveReason.class, token);
    }
}
