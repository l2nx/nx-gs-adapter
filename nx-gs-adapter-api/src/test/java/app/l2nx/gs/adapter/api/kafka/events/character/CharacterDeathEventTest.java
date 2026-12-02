package app.l2nx.gs.adapter.api.kafka.events.character;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.domain.character.ActivityType;
import app.l2nx.gs.adapter.api.domain.character.CharacterSnapshot;
import app.l2nx.gs.adapter.api.kafka.events.character.model.KillerType;
import app.l2nx.gs.adapter.api.kafka.events.character.model.PvpKillContext;
import app.l2nx.gs.adapter.api.kafka.events.character.model.PvpKillType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.module.paramnames.ParameterNamesModule;
import com.google.gson.Gson;
import java.util.Arrays;
import java.util.UUID;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class CharacterDeathEventTest {

    private static final UUID EVENT_ID = UUID.fromString("018f5fa3-1e3d-7000-8000-000000000001");
    private static final CharacterSnapshot VICTIM = CharacterSnapshot.builder()
            .characterId(5_000_000_001L)
            .name("Victim")
            .build();
    private static final CharacterSnapshot KILLER = CharacterSnapshot.builder()
            .characterId(5_000_000_002L)
            .name("Killer")
            .build();

    private static CharacterDeathEvent.Builder pvpKill() {
        return CharacterDeathEvent.builder()
                .eventId(EVENT_ID)
                .character(VICTIM)
                .killerType(KillerType.CHARACTER)
                .killer(KILLER)
                .pvpKillType(PvpKillType.PK)
                .pvpKillContext(PvpKillContext.OPEN_WORLD);
    }

    private static CharacterDeathEvent.Builder npcKill() {
        return CharacterDeathEvent.builder()
                .eventId(EVENT_ID)
                .character(VICTIM)
                .killerType(KillerType.NPC)
                .killerNpcId(20_120L)
                .activity(ActivityType.AUTO_HUNT);
    }

    static Stream<Arguments> invalidEvents() {
        return Stream.of(
                Arguments.of("eventId missing", pvpKill().eventId(null), NullPointerException.class),
                Arguments.of("character missing", pvpKill().character(null), NullPointerException.class),
                Arguments.of("CHARACTER without killer", pvpKill().killer(null), IllegalArgumentException.class),
                Arguments.of("killer with NPC", npcKill().killer(KILLER), IllegalArgumentException.class),
                Arguments.of("killer without killerType", pvpKill().killerType(null), IllegalArgumentException.class),
                Arguments.of("NPC without killerNpcId", npcKill().killerNpcId(null), IllegalArgumentException.class),
                Arguments.of(
                        "killerNpcId with SELF", npcKill().killerType(KillerType.SELF), IllegalArgumentException.class),
                Arguments.of(
                        "pvpKillType without killer",
                        npcKill().pvpKillType(PvpKillType.PVP),
                        IllegalArgumentException.class),
                Arguments.of(
                        "pvpKillContext without killer",
                        npcKill().pvpKillContext(PvpKillContext.SIEGE),
                        IllegalArgumentException.class),
                Arguments.of(
                        "killer is the victim",
                        pvpKill()
                                .killer(CharacterSnapshot.builder()
                                        .characterId(VICTIM.getCharacterId())
                                        .build()),
                        IllegalArgumentException.class));
    }

    @Nested
    class Constructor {

        @ParameterizedTest(name = "{0}")
        @MethodSource("app.l2nx.gs.adapter.api.kafka.events.character.CharacterDeathEventTest#invalidEvents")
        void build_shouldReject_whenTheEventBreaksAnInvariant(
                String name, CharacterDeathEvent.Builder builder, Class<? extends RuntimeException> expected) {
            assertThrows(expected, builder::build);
        }

        @Test
        void build_shouldAcceptADeathWithoutKillerOrActivity() {
            CharacterDeathEvent actual = CharacterDeathEvent.builder()
                    .eventId(EVENT_ID)
                    .character(VICTIM)
                    .build();

            assertNull(actual.getKillerType());
            assertNull(actual.getKiller());
            assertNull(actual.getKillerNpcId());
            assertNull(actual.getActivity());
        }

        @Test
        void build_shouldAcceptAKillTheServerDidNotCount() {
            CharacterDeathEvent actual = pvpKill()
                    .pvpKillType(null)
                    .pvpKillContext(PvpKillContext.OLYMPIAD)
                    .build();

            assertNull(actual.getPvpKillType());
            assertEquals(PvpKillContext.OLYMPIAD, actual.getPvpKillContext());
        }

        @Test
        void build_shouldAcceptASelfDeath() {
            CharacterDeathEvent actual =
                    npcKill().killerType(KillerType.SELF).killerNpcId(null).build();

            assertEquals(KillerType.SELF, actual.getKillerType());
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(CharacterDeathEvent.class)
                    .withNonnullFields("eventId", "character")
                    .verify();
        }
    }

    @Nested
    class Json {

        private final ObjectMapper jackson =
                JsonMapper.builder().addModule(new ParameterNamesModule()).build();

        @Test
        void gson_shouldWriteBothSnapshotsAndTheKillClassification() {
            Gson gson = new Gson();
            CharacterDeathEvent expected = pvpKill().build();

            String json = gson.toJson(expected);

            assertTrue(json.contains("\"character\":{\"characterId\":5000000001,\"name\":\"Victim\"}"), json);
            assertTrue(json.contains("\"killer\":{\"characterId\":5000000002,\"name\":\"Killer\"}"), json);
            assertTrue(json.contains("\"pvpKillType\":\"PK\""), json);
            assertTrue(json.contains("\"pvpKillContext\":\"OPEN_WORLD\""), json);
            assertEquals(expected, gson.fromJson(json, CharacterDeathEvent.class));
        }

        @Test
        void gson_shouldWriteTheNpcTemplateIdAsANumber() {
            String json = new Gson().toJson(npcKill().build());

            assertTrue(json.contains("\"killerType\":\"NPC\""), json);
            assertTrue(json.contains("\"killerNpcId\":20120"), json);
            assertTrue(json.contains("\"activity\":\"AUTO_HUNT\""), json);
        }

        @Test
        void jackson_shouldRoundtripThroughTheConstructor() throws Exception {
            CharacterDeathEvent expected = pvpKill().build();

            assertEquals(expected, jackson.readValue(jackson.writeValueAsString(expected), CharacterDeathEvent.class));
            assertEquals(expected, expected.toBuilder().build());
        }
    }

    @Nested
    class ClosedSets {

        @Test
        void killerType_shouldBeTheClosedSet() {
            assertArrayEquals(new String[] {"CHARACTER", "NPC", "SELF"}, names(KillerType.values()));
        }

        @Test
        void pvpKillType_shouldBeTheClosedSet() {
            assertArrayEquals(new String[] {"PVP", "PK"}, names(PvpKillType.values()));
        }

        @Test
        void pvpKillContext_shouldBeTheClosedSet() {
            assertArrayEquals(
                    new String[] {"OPEN_WORLD", "SIEGE", "OLYMPIAD", "DUEL", "PVP_ZONE", "EVENT"},
                    names(PvpKillContext.values()));
        }

        private String[] names(Enum<?>[] values) {
            return Arrays.stream(values).map(Enum::name).toArray(String[]::new);
        }
    }
}
