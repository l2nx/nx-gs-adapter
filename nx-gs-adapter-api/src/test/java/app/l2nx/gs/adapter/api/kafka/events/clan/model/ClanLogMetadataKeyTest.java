package app.l2nx.gs.adapter.api.kafka.events.clan.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ClanLogMetadataKeyTest {

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
        "subunit, SUBUNIT",
        "fromSubunit, FROM_SUBUNIT",
        "toSubunit, TO_SUBUNIT",
        "reason, REASON",
        "level, LEVEL",
        "name, NAME",
        "residenceType, RESIDENCE_TYPE",
        "residenceId, RESIDENCE_ID"
    })
    void fromToken_shouldResolveWireKey(String token, ClanLogMetadataKey expected) {
        assertEquals(expected, ClanLogMetadataKey.fromToken(token));
        assertEquals(token, expected.key());
    }

    @ParameterizedTest(name = "[{0}]")
    @NullSource
    @ValueSource(strings = {"", "SUBUNIT", "opponent"})
    void fromToken_shouldReturnNull_whenTokenUnknown(String token) {
        assertNull(ClanLogMetadataKey.fromToken(token));
    }
}
