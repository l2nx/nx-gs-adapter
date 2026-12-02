package app.l2nx.gs.adapter.api.kafka.sync.db.character;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import app.l2nx.gs.adapter.api.domain.character.CharacterLockType;
import java.util.Arrays;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;

class CharacterLockDbDtoTest {

    @Test
    void builder_shouldMapEachFieldToConstructorPosition() {
        CharacterLockDbDto lock = CharacterLockDbDto.builder()
                .lockType(CharacterLockType.IP)
                .lockValue("127.0.0.1")
                .build();

        assertEquals(CharacterLockType.IP, lock.getLockType());
        assertEquals("127.0.0.1", lock.getLockValue());
        assertEquals(lock, lock.toBuilder().build());
    }

    @Test
    void lockValue_shouldBeNullable() {
        CharacterLockDbDto lock =
                CharacterLockDbDto.builder().lockType(CharacterLockType.HWID).build();

        assertNull(lock.getLockValue());
    }

    @Test
    void build_shouldThrowNpe_whenLockTypeIsNull() {
        CharacterLockDbDto.Builder b = CharacterLockDbDto.builder().lockValue("x");

        assertThrows(NullPointerException.class, b::build);
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(CharacterLockDbDto.class)
                .withNonnullFields("lockType")
                .verify();
    }

    @Test
    void lockType_shouldBeTheClosedSet() {
        assertArrayEquals(
                new String[] {"IP", "HWID", "ITEM"},
                Arrays.stream(CharacterLockType.values()).map(Enum::name).toArray(String[]::new));
    }
}
