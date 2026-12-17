package app.l2nx.gs.adapter.api.kafka.commands.item.augmentation;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.domain.item.ItemAugmentation;
import app.l2nx.gs.adapter.api.domain.item.ItemLocation;
import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import app.l2nx.gs.adapter.api.kafka.sync.db.item.ItemDbDto;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import java.time.Instant;
import java.util.Collections;
import java.util.UUID;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ApplyItemAugmentationCommandTest {

    private static final Instant DEADLINE = Instant.parse("2026-12-17T12:01:30Z");
    private static final Instant OBSERVED_AT = Instant.parse("2026-12-17T12:01:01Z");
    private static final UUID KEY = UUID.fromString("9e4a7c3d-5f6b-4c8d-ae0f-4a5b6c7d8e9f");
    private static final ItemAugmentation PREVIOUS = new ItemAugmentation(16_001, 16_500);
    private static final ItemAugmentation CANDIDATE = new ItemAugmentation(16_002, null);
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    Instant.class, (JsonSerializer<Instant>) (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(
                    Instant.class, (JsonDeserializer<Instant>) (json, type, ctx) -> Instant.parse(json.getAsString()))
            .create();

    private static ApplyItemAugmentationCommand.Builder command() {
        return ApplyItemAugmentationCommand.builder()
                .characterId(268_481_234L)
                .itemId(268_512_001L)
                .itemTemplateId(81L)
                .candidate(CANDIDATE)
                .ownerVerified(true)
                .deadline(DEADLINE)
                .idempotencyKey(KEY)
                .initiator(TestInitiators.USER);
    }

    private static ApplyItemAugmentationResult.Builder result() {
        return ApplyItemAugmentationResult.builder()
                .previousAugmentation(PREVIOUS)
                .augmentation(CANDIDATE)
                .items(Collections.singletonList(ItemDbDto.builder()
                        .id(268_512_001L)
                        .itemTemplateId(81L)
                        .ownerId(268_481_234L)
                        .count(1L)
                        .location(ItemLocation.INVENTORY)
                        .augmentation(CANDIDATE)
                        .build()))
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
                        "null candidate",
                        NullPointerException.class,
                        () -> command().candidate(null).build()),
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
                        "null augmentation",
                        NullPointerException.class,
                        () -> result().augmentation(null).build()),
                invalid(
                        "null items",
                        NullPointerException.class,
                        () -> result().items(null).build()),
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
            ApplyItemAugmentationCommand expected = command().build();

            assertEquals(268_481_234L, expected.getCharacterId());
            assertEquals(268_512_001L, expected.getItemId());
            assertEquals(81L, expected.getItemTemplateId());
            assertEquals(CANDIDATE, expected.getCandidate());
            assertTrue(expected.isOwnerVerified());
            assertEquals(DEADLINE, expected.getDeadline());
            assertEquals(KEY, expected.getIdempotencyKey());
            assertEquals(TestInitiators.USER, expected.getInitiator());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), ApplyItemAugmentationCommand.class));
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(ApplyItemAugmentationCommand.class).verify();
        }
    }

    @Nested
    class Result {

        @Test
        void gson_shouldRoundtripAllFields() {
            ApplyItemAugmentationResult expected = result().build();

            assertEquals(PREVIOUS, expected.getPreviousAugmentation());
            assertEquals(CANDIDATE, expected.getAugmentation());
            assertEquals(CANDIDATE, expected.getItems().get(0).getAugmentation());
            assertEquals(OBSERVED_AT, expected.getObservedAt());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), ApplyItemAugmentationResult.class));
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(ApplyItemAugmentationResult.class).verify();
        }
    }
}
