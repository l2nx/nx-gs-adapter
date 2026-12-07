package app.l2nx.gs.adapter.api.kafka.events.clan.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ClanWarEndReasonTest {

    @ParameterizedTest(name = "{0}")
    @CsvSource({"SURRENDER, SURRENDER", "PEACE, PEACE", "EXPIRED, EXPIRED", "DISBANDED, DISBANDED"})
    void fromToken_shouldResolveEveryShippedReason(String token, ClanWarEndReason expected) {
        assertEquals(expected, ClanWarEndReason.fromToken(token));
    }

    @ParameterizedTest(name = "[{0}]")
    @NullSource
    @ValueSource(strings = {"", "TRUCE", "peace"})
    void fromToken_shouldReturnNull_whenTokenUnknown(String token) {
        assertNull(ClanWarEndReason.fromToken(token));
    }
}
