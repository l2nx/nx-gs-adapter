package app.l2nx.gs.adapter.api.kafka.events.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.domain.character.ActivityType;
import app.l2nx.gs.adapter.api.domain.item.ItemSource;
import app.l2nx.gs.adapter.api.kafka.events.character.model.SessionSource;
import app.l2nx.gs.adapter.api.kafka.events.character.result.SessionResult;
import app.l2nx.gs.adapter.api.kafka.events.character.result.SessionResultItem;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.module.paramnames.ParameterNamesModule;
import com.google.gson.Gson;
import java.util.Collections;
import java.util.UUID;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

class SessionResultCheckpointEventTest {

    private static SessionResult block() {
        return SessionResult.builder()
                .items(Collections.singletonList(SessionResultItem.builder()
                        .itemTemplateId(6411L)
                        .source(ItemSource.FISHING)
                        .delta(37L)
                        .events(36L)
                        .build()))
                .build();
    }

    private static SessionResultCheckpointEvent.Builder checkpoint() {
        return SessionResultCheckpointEvent.builder()
                .eventId(UUID.fromString("0193a5f1-2222-7000-8000-000000000001"))
                .sessionId(UUID.fromString("0193a5f1-2222-7000-8000-0000000000aa"))
                .characterId(268_481_234L)
                .sequence(2)
                .source(SessionSource.APP)
                .activity(ActivityType.OFFLINE_FISHING)
                .result(block());
    }

    static Stream<Arguments> invalidCheckpoints() {
        return Stream.of(
                Arguments.of("eventId null", checkpoint().eventId(null), NullPointerException.class),
                Arguments.of("sessionId null", checkpoint().sessionId(null), NullPointerException.class),
                Arguments.of("source null", checkpoint().source(null), NullPointerException.class),
                Arguments.of("result null", checkpoint().result(null), NullPointerException.class),
                Arguments.of("sequence 0", checkpoint().sequence(0), IllegalArgumentException.class),
                Arguments.of(
                        "empty result",
                        checkpoint().result(SessionResult.builder().build()),
                        IllegalArgumentException.class),
                Arguments.of(
                        "partial result",
                        checkpoint().result(block().toBuilder().partial(true).build()),
                        IllegalArgumentException.class));
    }

    @Nested
    class Constructor {

        @ParameterizedTest(name = "{0}")
        @MethodSource(
                "app.l2nx.gs.adapter.api.kafka.events.character.SessionResultCheckpointEventTest#invalidCheckpoints")
        void constructor_shouldReject_whenCheckpointInvalid(
                String name, SessionResultCheckpointEvent.Builder builder, Class<? extends Exception> expected) {
            assertThrows(expected, builder::build);
        }

        @ParameterizedTest(name = "{0}")
        @EnumSource(SessionSource.class)
        void constructor_shouldAcceptAnActivity_withEverySource(SessionSource source) {
            SessionResultCheckpointEvent actual =
                    checkpoint().source(source).activity(ActivityType.AUTO_HUNT).build();

            assertEquals(ActivityType.AUTO_HUNT, actual.getActivity());
        }

        @Test
        void constructor_shouldAcceptABlockWithoutActivity() {
            assertNull(checkpoint().activity(null).build().getActivity());
        }

        @Test
        void constructor_shouldAcceptABlockOfOnlyOverflow() {
            assertEquals(
                    3L,
                    checkpoint()
                            .result(SessionResult.builder().overflow(3L).build())
                            .build()
                            .getResult()
                            .getOverflow());
        }
    }

    @Nested
    class Value {

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(SessionResultCheckpointEvent.class).verify();
        }

        @Test
        void gson_shouldRoundtripEveryFieldAsConstantNames() {
            Gson gson = new Gson();
            SessionResultCheckpointEvent original = checkpoint().build();

            String json = gson.toJson(original);

            assertTrue(json.contains("\"activity\":\"OFFLINE_FISHING\""), json);
            assertTrue(json.contains("\"sequence\":2"), json);
            assertEquals(original, gson.fromJson(json, SessionResultCheckpointEvent.class));
            assertEquals(original, original.toBuilder().build());
        }

        @Test
        void jackson_shouldBindThroughTheConstructor() throws Exception {
            ObjectMapper jackson = JsonMapper.builder()
                    .addModule(new ParameterNamesModule())
                    .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .build();
            SessionResultCheckpointEvent original = checkpoint().build();

            String json = jackson.writeValueAsString(original);

            assertEquals(original, jackson.readValue(json, SessionResultCheckpointEvent.class));
        }
    }
}
