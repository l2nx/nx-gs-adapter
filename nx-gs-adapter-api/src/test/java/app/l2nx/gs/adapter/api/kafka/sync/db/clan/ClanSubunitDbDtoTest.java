package app.l2nx.gs.adapter.api.kafka.sync.db.clan;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.domain.clan.ClanSubunitType;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ClanSubunitDbDtoTest {

    @Test
    void builder_shouldMapEachFieldToConstructorPosition() {
        ClanSubunitDbDto subunit = ClanSubunitDbDto.builder()
                .type(ClanSubunitType.ORDER_OF_KNIGHTS_3)
                .name("Knights")
                .leaderCharacterId(7L)
                .build();

        assertEquals(ClanSubunitType.ORDER_OF_KNIGHTS_3, subunit.getType());
        assertEquals("Knights", subunit.getName());
        assertEquals(Long.valueOf(7L), subunit.getLeaderCharacterId());
        assertEquals(subunit, subunit.toBuilder().build());
    }

    @ParameterizedTest(name = "[{0}]")
    @ValueSource(strings = {"", "  "})
    void name_shouldBeNull_whenBlank(String name) {
        ClanSubunitDbDto subunit = ClanSubunitDbDto.builder()
                .type(ClanSubunitType.ACADEMY)
                .name(name)
                .build();

        assertNull(subunit.getName());
    }

    @Test
    void build_shouldReject_whenTypeIsNull() {
        ClanSubunitDbDto.Builder b = ClanSubunitDbDto.builder().name("X");

        assertThrows(IllegalArgumentException.class, b::build);
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(ClanSubunitDbDto.class)
                .withNonnullFields("type")
                .verify();
    }
}
