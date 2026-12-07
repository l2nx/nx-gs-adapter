package app.l2nx.gs.adapter.api.kafka.sync.db.alliance;

import static org.junit.jupiter.api.Assertions.*;

import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AllianceDbDtoTest {

    @Test
    void builder_shouldMapEachFieldToConstructorPosition() {
        byte[] crest = new byte[] {0x11, 0x22, 0x33};
        AllianceDbDto alliance =
                AllianceDbDto.builder().id(42L).name("Crusaders").crest(crest).build();

        assertEquals(42L, alliance.getId());
        assertEquals("Crusaders", alliance.getName());
        assertArrayEquals(crest, alliance.getCrest());
        assertEquals(alliance, alliance.toBuilder().build());
    }

    @Test
    void crest_shouldBeNull_whenTenantDoesNotSyncCrests() {
        AllianceDbDto alliance = AllianceDbDto.builder().id(1L).name("X").build();
        assertNull(alliance.getCrest());
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(AllianceDbDto.class).withNonnullFields("name").verify();
    }

    @Test
    void build_shouldThrowNpe_whenNameIsNull() {
        AllianceDbDto.Builder b = AllianceDbDto.builder().id(1L);

        assertThrows(NullPointerException.class, b::build);
    }

    @ParameterizedTest(name = "[{0}]")
    @ValueSource(strings = {"", "  "})
    void build_shouldReject_whenNameIsBlank(String name) {
        AllianceDbDto.Builder b = AllianceDbDto.builder().id(1L).name(name);

        assertThrows(IllegalArgumentException.class, b::build);
    }
}
