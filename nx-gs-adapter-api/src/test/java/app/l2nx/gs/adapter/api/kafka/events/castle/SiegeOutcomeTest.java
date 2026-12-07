package app.l2nx.gs.adapter.api.kafka.events.castle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class SiegeOutcomeTest {

    @ParameterizedTest(name = "{0}")
    @CsvSource({"captured, CAPTURED", "defended, DEFENDED", "draw, DRAW"})
    void fromToken_shouldResolveEveryShippedOutcome(String token, SiegeOutcome expected) {
        assertEquals(expected, SiegeOutcome.fromToken(token));
        assertEquals(token, expected.key());
    }

    @ParameterizedTest(name = "[{0}]")
    @NullSource
    @ValueSource(strings = {"", "CAPTURED", "surrendered"})
    void fromToken_shouldReturnNull_whenTokenUnknown(String token) {
        assertNull(SiegeOutcome.fromToken(token));
    }
}
