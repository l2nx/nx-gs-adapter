package app.l2nx.gs.adapter.api.kafka.commands.item.use;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.domain.item.ItemLocation;
import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import app.l2nx.gs.adapter.api.kafka.sync.db.item.ItemDbDto;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class SetItemEquippedCommandTest {

    private static final Instant DEADLINE = Instant.parse("2026-12-20T12:00:30Z");
    private static final Instant OBSERVED_AT = Instant.parse("2026-12-20T12:00:01Z");
    private static final UUID KEY = UUID.fromString("6c1f3a0e-5d0b-5b8e-9a51-0e2f1c4d7a20");
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    Instant.class, (JsonSerializer<Instant>) (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(
                    Instant.class, (JsonDeserializer<Instant>) (json, type, ctx) -> Instant.parse(json.getAsString()))
            .create();

    private static SetItemEquippedCommand.Builder command() {
        return SetItemEquippedCommand.builder()
                .characterId(268_481_234L)
                .itemId(268_512_001L)
                .itemTemplateId(6_608L)
                .equipped(true)
                .ownerVerified(true)
                .deadline(DEADLINE)
                .idempotencyKey(KEY)
                .initiator(TestInitiators.USER);
    }

    private static SetItemEquippedResult.Builder result() {
        return SetItemEquippedResult.builder()
                .items(Collections.singletonList(ItemDbDto.builder()
                        .id(268_512_001L)
                        .itemTemplateId(6_608L)
                        .ownerId(268_481_234L)
                        .count(1L)
                        .location(ItemLocation.EQUIP)
                        .build()))
                .deletedItemIds(Collections.singletonList(268_512_090L))
                .observedAt(OBSERVED_AT);
    }

    static Stream<Arguments> invalid() {
        return Stream.of(
                invalid(
                        "characterId 0",
                        IllegalArgumentException.class,
                        () -> command().characterId(0).build()),
                invalid(
                        "itemId 0",
                        IllegalArgumentException.class,
                        () -> command().itemId(0).build()),
                invalid(
                        "itemTemplateId negative",
                        IllegalArgumentException.class,
                        () -> command().itemTemplateId(-1).build()),
                invalid(
                        "null deadline",
                        NullPointerException.class,
                        () -> command().deadline(null).build()),
                invalid(
                        "null idempotencyKey",
                        NullPointerException.class,
                        () -> command().idempotencyKey(null).build()),
                invalid(
                        "null initiator",
                        NullPointerException.class,
                        () -> command().initiator(null).build()),
                invalid(
                        "null items",
                        NullPointerException.class,
                        () -> result().items(null).build()),
                invalid(
                        "null deletedItemIds",
                        NullPointerException.class,
                        () -> result().deletedItemIds(null).build()),
                invalid(
                        "null element in deletedItemIds",
                        NullPointerException.class,
                        () -> result().deletedItemIds(Arrays.asList(1L, null)).build()),
                invalid(
                        "null observedAt",
                        NullPointerException.class,
                        () -> result().observedAt(null).build()));
    }

    private static Arguments invalid(String name, Class<? extends Exception> expected, Executable build) {
        return Arguments.of(name, expected, build);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalid")
    void build_shouldReject_whenAContractRuleIsBroken(
            String name, Class<? extends Exception> expected, Executable build) {
        assertThrows(expected, build);
    }

    @Nested
    class Command {

        @Test
        void gson_shouldRoundtripAllFields() {
            SetItemEquippedCommand expected = command().build();

            assertEquals(268_481_234L, expected.getCharacterId());
            assertEquals(268_512_001L, expected.getItemId());
            assertEquals(6_608L, expected.getItemTemplateId());
            assertTrue(expected.isEquipped());
            assertTrue(expected.isOwnerVerified());
            assertEquals(DEADLINE, expected.getDeadline());
            assertEquals(KEY, expected.getIdempotencyKey());
            assertEquals(TestInitiators.USER, expected.getInitiator());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), SetItemEquippedCommand.class));
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(SetItemEquippedCommand.class).verify();
        }
    }

    @Nested
    class Result {

        @Test
        void gson_shouldRoundtripAllFields() {
            SetItemEquippedResult expected = result().build();

            assertEquals(268_512_001L, expected.getItems().get(0).getId());
            assertEquals(Collections.singletonList(268_512_090L), expected.getDeletedItemIds());
            assertEquals(OBSERVED_AT, expected.getObservedAt());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), SetItemEquippedResult.class));
        }

        @Test
        void lists_shouldBeUnmodifiable() {
            List<Long> deleted = result().build().getDeletedItemIds();

            assertThrows(UnsupportedOperationException.class, () -> deleted.add(1L));
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(SetItemEquippedResult.class).verify();
        }
    }
}
