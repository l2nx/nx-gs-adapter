package app.l2nx.gs.adapter.api.domain.npc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import java.time.Duration;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class NpcRespawnRuleTest {

    private static final String SCHEDULE =
            "DTSTART:20261214T180000Z\nRRULE:FREQ=WEEKLY;BYDAY=MO\nRRULE:FREQ=WEEKLY;BYDAY=WE;BYHOUR=20";

    static Stream<Arguments> invalidRules() {
        return Stream.of(
                Arguments.of("neither delay nor schedule", NpcRespawnRule.builder()),
                Arguments.of(
                        "both delay and schedule",
                        NpcRespawnRule.builder().delay(Duration.ofHours(6)).schedule(SCHEDULE)),
                Arguments.of(
                        "blank schedule and no delay", NpcRespawnRule.builder().schedule("  ")),
                Arguments.of("zero delay", NpcRespawnRule.builder().delay(Duration.ZERO)),
                Arguments.of("negative delay", NpcRespawnRule.builder().delay(Duration.ofMinutes(-1))),
                Arguments.of(
                        "negative window",
                        NpcRespawnRule.builder().delay(Duration.ofHours(6)).window(Duration.ofMinutes(-30))));
    }

    @Nested
    class Constructor {

        @ParameterizedTest(name = "{0}")
        @MethodSource("app.l2nx.gs.adapter.api.domain.npc.NpcRespawnRuleTest#invalidRules")
        void constructor_shouldReject_whenTheRuleIsNotExactlyOneValidBase(String name, NpcRespawnRule.Builder builder) {
            assertThrows(IllegalArgumentException.class, builder::build);
        }

        @ParameterizedTest(name = "[{0}]")
        @ValueSource(strings = {"", "  "})
        void constructor_shouldReadABlankScheduleAsAbsent_whenADelayIsSet(String blank) {
            NpcRespawnRule actual = NpcRespawnRule.builder()
                    .delay(Duration.ofHours(6))
                    .schedule(blank)
                    .build();

            assertNull(actual.getSchedule());
        }

        @Test
        void constructor_shouldTrimTheSchedule() {
            NpcRespawnRule actual =
                    NpcRespawnRule.builder().schedule(" " + SCHEDULE + "\n").build();

            assertEquals(SCHEDULE, actual.getSchedule());
        }

        @Test
        void constructor_shouldReadAZeroWindowAsExactlyAtTheBase() {
            NpcRespawnRule actual = NpcRespawnRule.builder()
                    .schedule(SCHEDULE)
                    .window(Duration.ZERO)
                    .build();

            assertNull(actual.getWindow());
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(NpcRespawnRule.class).verify();
        }
    }

    @Nested
    class Json {

        private final Gson gson = new GsonBuilder()
                .registerTypeAdapter(Duration.class, (JsonSerializer<Duration>)
                        (src, type, ctx) -> new JsonPrimitive(src.toString()))
                .registerTypeAdapter(Duration.class, (JsonDeserializer<Duration>)
                        (json, type, ctx) -> Duration.parse(json.getAsString()))
                .create();

        @Test
        void gson_shouldWriteTheDelayAndTheWindowAsIsoDurations() {
            NpcRespawnRule expected = NpcRespawnRule.builder()
                    .delay(Duration.ofHours(6))
                    .window(Duration.ofMinutes(30))
                    .build();

            String json = gson.toJson(expected);

            assertEquals("{\"delay\":\"PT6H\",\"window\":\"PT30M\"}", json);
            assertEquals(expected, gson.fromJson(json, NpcRespawnRule.class));
        }

        @Test
        void gson_shouldRoundtripAScheduleOfSeveralRules() {
            NpcRespawnRule expected = NpcRespawnRule.builder()
                    .schedule(SCHEDULE)
                    .window(Duration.ofHours(1))
                    .build();

            String json = gson.toJson(expected);

            assertTrue(json.contains("\"schedule\":\"DTSTART:20261214T180000Z\\nRRULE:"), json);
            assertEquals(expected, gson.fromJson(json, NpcRespawnRule.class));
            assertEquals(expected, expected.toBuilder().build());
        }
    }
}
