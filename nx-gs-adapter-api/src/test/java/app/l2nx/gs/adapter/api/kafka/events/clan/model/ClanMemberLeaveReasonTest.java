package app.l2nx.gs.adapter.api.kafka.events.clan.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ClanMemberLeaveReasonTest {

    @ParameterizedTest(name = "{0}")
    @CsvSource({"LEFT, LEFT", "KICKED, KICKED", "GRADUATED, GRADUATED", "CHARACTER_DELETED, CHARACTER_DELETED"})
    void fromToken_shouldResolveEveryShippedReason(String token, ClanMemberLeaveReason expected) {
        assertEquals(expected, ClanMemberLeaveReason.fromToken(token));
    }

    @ParameterizedTest(name = "[{0}]")
    @NullSource
    @ValueSource(strings = {"", "DISMISSED", "left"})
    void fromToken_shouldReturnNull_whenTokenUnknown(String token) {
        assertNull(ClanMemberLeaveReason.fromToken(token));
    }
}
