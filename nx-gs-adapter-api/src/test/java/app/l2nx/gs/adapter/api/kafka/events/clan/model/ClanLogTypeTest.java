package app.l2nx.gs.adapter.api.kafka.events.clan.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ClanLogTypeTest {

    @ParameterizedTest(name = "{0}")
    @ValueSource(
            strings = {
                "CLAN_CREATED",
                "CLAN_DISBANDED",
                "MEMBER_JOINED",
                "MEMBER_LEFT",
                "MEMBER_SUBUNIT_CHANGED",
                "LEADER_CHANGED",
                "LEVEL_CHANGED",
                "SUBUNIT_CREATED",
                "SUBUNIT_LEADER_CHANGED",
                "ALLIANCE_JOINED",
                "ALLIANCE_LEFT",
                "WAR_DECLARED",
                "WAR_DECLARED_AGAINST",
                "WAR_STARTED",
                "WAR_ENDED",
                "RESIDENCE_ACQUIRED",
                "RESIDENCE_LOST"
            })
    void fromToken_shouldResolveEveryShippedType(String token) {
        assertEquals(token, ClanLogType.fromToken(token).name());
    }

    @ParameterizedTest(name = "[{0}]")
    @NullSource
    @ValueSource(strings = {"", "CLAN_RENAMED", "member_joined"})
    void fromToken_shouldReturnNull_whenTokenUnknown(String token) {
        assertNull(ClanLogType.fromToken(token));
    }
}
