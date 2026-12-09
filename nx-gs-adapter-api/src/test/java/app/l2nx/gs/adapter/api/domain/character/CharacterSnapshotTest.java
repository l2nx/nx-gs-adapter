package app.l2nx.gs.adapter.api.domain.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.domain.alliance.AllianceSnapshot;
import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClass;
import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassRef;
import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassTier;
import app.l2nx.gs.adapter.api.domain.clan.ClanSnapshot;
import app.l2nx.gs.adapter.api.domain.command.channel.CommandChannelSnapshot;
import app.l2nx.gs.adapter.api.domain.party.PartySnapshot;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.module.paramnames.ParameterNamesModule;
import com.google.gson.Gson;
import java.util.UUID;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class CharacterSnapshotTest {

    private static CharacterSnapshot full() {
        return CharacterSnapshot.builder()
                .characterId(5_000_000_001L)
                .name("Cliodhna")
                .level(85)
                .clazz(new CharacterClassRef(CharacterClass.EVA_SAINT, CharacterClassTier.THIRD))
                .reputation(-1200)
                .pvpFlag(Boolean.TRUE)
                .x(82_698)
                .y(148_638)
                .z(-3_473)
                .reflectionId(12L)
                .party(PartySnapshot.builder()
                        .partyId(UUID.fromString("018f5fa3-1e3d-7000-8000-0000000000a1"))
                        .leaderCharacterId(5_000_000_001L)
                        .build())
                .commandChannel(CommandChannelSnapshot.builder()
                        .commandChannelId(UUID.fromString("018f5fa3-1e3d-7000-8000-0000000000c1"))
                        .leaderCharacterId(5_000_000_002L)
                        .build())
                .clan(ClanSnapshot.builder()
                        .clanId(909L)
                        .name("Hellbound")
                        .alliance(AllianceSnapshot.builder()
                                .allianceId(77L)
                                .name("Aden")
                                .build())
                        .build())
                .build();
    }

    @Nested
    class Constructor {

        @ParameterizedTest(name = "characterId={0}")
        @CsvSource({"0", "-1"})
        void constructor_shouldReject_whenCharacterIdNotPositive(long characterId) {
            CharacterSnapshot.Builder builder = CharacterSnapshot.builder().characterId(characterId);

            assertThrows(IllegalArgumentException.class, builder::build);
        }

        @Test
        void constructor_shouldLeaveEveryFieldTheSourceDoesNotKnowNull() {
            CharacterSnapshot actual =
                    CharacterSnapshot.builder().characterId(1L).build();

            assertNull(actual.getName());
            assertNull(actual.getLevel());
            assertNull(actual.getClazz());
            assertNull(actual.getReputation());
            assertNull(actual.getPvpFlag());
            assertNull(actual.getX());
            assertNull(actual.getReflectionId());
            assertNull(actual.getParty());
            assertNull(actual.getCommandChannel());
            assertNull(actual.getClan());
        }

        @Test
        void constructor_shouldTrimTheName() {
            assertEquals(
                    "Aden",
                    CharacterSnapshot.builder()
                            .characterId(1L)
                            .name(" Aden ")
                            .build()
                            .getName());
        }

        @ParameterizedTest(name = "[{0}]")
        @ValueSource(strings = {"", "  "})
        void constructor_shouldReadABlankNameAsUnknown(String blank) {
            assertNull(CharacterSnapshot.builder()
                    .characterId(1L)
                    .name(blank)
                    .build()
                    .getName());
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(CharacterSnapshot.class).verify();
        }
    }

    @Nested
    class Json {

        private final ObjectMapper jackson =
                JsonMapper.builder().addModule(new ParameterNamesModule()).build();

        @Test
        void gson_shouldRoundtripEveryFieldWithTheNestedSnapshots() {
            Gson gson = new Gson();
            CharacterSnapshot expected = full();

            String json = gson.toJson(expected);

            assertTrue(json.contains("\"characterId\":5000000001"), json);
            assertTrue(json.contains("\"clazz\":{\"clazz\":\"EVA_SAINT\",\"tier\":\"THIRD\"}"), json);
            assertTrue(json.contains("\"alliance\":{\"allianceId\":77,\"name\":\"Aden\"}"), json);
            assertTrue(
                    json.contains("\"party\":{\"partyId\":\"018f5fa3-1e3d-7000-8000-0000000000a1\","
                            + "\"leaderCharacterId\":5000000001}"),
                    json);
            assertTrue(json.contains("\"commandChannel\":{\"commandChannelId\":"), json);
            assertEquals(expected, gson.fromJson(json, CharacterSnapshot.class));
        }

        @Test
        void jackson_shouldRoundtripThroughTheConstructor() throws Exception {
            CharacterSnapshot expected = full();

            assertEquals(expected, jackson.readValue(jackson.writeValueAsString(expected), CharacterSnapshot.class));
            assertEquals(expected, expected.toBuilder().build());
        }
    }
}
