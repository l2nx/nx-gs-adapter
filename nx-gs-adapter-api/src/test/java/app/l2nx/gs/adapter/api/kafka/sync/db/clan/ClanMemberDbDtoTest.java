package app.l2nx.gs.adapter.api.kafka.sync.db.clan;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClass;
import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassRef;
import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassTier;
import app.l2nx.gs.adapter.api.domain.clan.ClanSubunitType;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ClanMemberDbDtoTest {

    private static ClanMemberDbDto.Builder valid() {
        return ClanMemberDbDto.builder()
                .characterId(268476304L)
                .characterName("Cliodhna")
                .subunit(ClanSubunitType.ORDER_OF_KNIGHTS_2);
    }

    @Test
    void builder_shouldMapEachFieldToConstructorPosition() {
        CharacterClassRef clazz = new CharacterClassRef(CharacterClass.EVA_SAINT, CharacterClassTier.THIRD);
        ClanMemberDbDto member = valid().level(85).characterClass(clazz).build();

        assertEquals(268476304L, member.getCharacterId());
        assertEquals("Cliodhna", member.getCharacterName());
        assertEquals(Integer.valueOf(85), member.getLevel());
        assertEquals(clazz, member.getCharacterClass());
        assertEquals(ClanSubunitType.ORDER_OF_KNIGHTS_2, member.getSubunit());
        assertEquals(member, member.toBuilder().build());
    }

    @Test
    void levelAndClass_shouldBeNull_whenCharacterSyncOwnsThem() {
        ClanMemberDbDto member = valid().build();

        assertNull(member.getLevel());
        assertNull(member.getCharacterClass());
    }

    static Stream<Arguments> invalid() {
        return Stream.of(
                Arguments.of("characterId zero", valid().characterId(0L)),
                Arguments.of("characterName null", valid().characterName(null)),
                Arguments.of("characterName blank", valid().characterName(" ")),
                Arguments.of("subunit null", valid().subunit(null)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalid")
    void build_shouldReject_whenARequiredFieldIsMissing(String name, ClanMemberDbDto.Builder builder) {
        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(ClanMemberDbDto.class)
                .withNonnullFields("characterName", "subunit")
                .verify();
    }
}
