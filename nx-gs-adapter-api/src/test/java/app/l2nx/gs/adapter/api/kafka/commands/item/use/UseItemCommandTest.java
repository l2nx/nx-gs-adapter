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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class UseItemCommandTest {

    private static final Instant DEADLINE = Instant.parse("2026-12-20T12:00:30Z");
    private static final Instant OBSERVED_AT = Instant.parse("2026-12-20T12:00:01Z");
    private static final UUID KEY = UUID.fromString("6c1f3a0e-5d0b-5b8e-9a51-0e2f1c4d7a20");
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    Instant.class, (JsonSerializer<Instant>) (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(
                    Instant.class, (JsonDeserializer<Instant>) (json, type, ctx) -> Instant.parse(json.getAsString()))
            .create();

    private static UseItemCommand.Builder command() {
        return UseItemCommand.builder()
                .characterId(268_481_234L)
                .itemId(268_512_001L)
                .itemTemplateId(1_539L)
                .ownerVerified(true)
                .deadline(DEADLINE)
                .idempotencyKey(KEY)
                .initiator(TestInitiators.USER);
    }

    private static UseItemResult.Builder result() {
        return UseItemResult.builder()
                .items(Collections.singletonList(ItemDbDto.builder()
                        .id(268_512_001L)
                        .itemTemplateId(1_539L)
                        .ownerId(268_481_234L)
                        .count(41L)
                        .location(ItemLocation.INVENTORY)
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
            UseItemCommand expected = command().build();

            assertEquals(268_481_234L, expected.getCharacterId());
            assertEquals(268_512_001L, expected.getItemId());
            assertEquals(1_539L, expected.getItemTemplateId());
            assertTrue(expected.isOwnerVerified());
            assertEquals(DEADLINE, expected.getDeadline());
            assertEquals(KEY, expected.getIdempotencyKey());
            assertEquals(TestInitiators.USER, expected.getInitiator());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), UseItemCommand.class));
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(UseItemCommand.class).verify();
        }
    }

    @Nested
    class Result {

        @Test
        void gson_shouldRoundtripAllFields() {
            UseItemResult expected = result().build();

            assertEquals(268_512_001L, expected.getItems().get(0).getId());
            assertEquals(Collections.singletonList(268_512_090L), expected.getDeletedItemIds());
            assertEquals(OBSERVED_AT, expected.getObservedAt());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), UseItemResult.class));
        }

        @Test
        void lists_shouldBeUnmodifiable() {
            List<Long> deleted = result().build().getDeletedItemIds();

            assertThrows(UnsupportedOperationException.class, () -> deleted.add(1L));
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(UseItemResult.class).verify();
        }
    }

    @Nested
    class Refusal {

        @Test
        void reasons_shouldMatchTheContractedSet() {
            Set<String> expected = new HashSet<String>(Arrays.asList(
                    "ITEM_NOT_FOUND",
                    "ITEM_CHANGED",
                    "ITEM_NOT_APPLICABLE",
                    "REUSE_DELAY",
                    "CONDITIONS_NOT_MET",
                    "ACTIONS_DISABLED",
                    "IN_GAME_ONLY",
                    "CHARACTER_BUSY",
                    "CHARACTER_ONLINE",
                    "NO_HEADLESS_SESSION",
                    "CHARACTER_BANNED",
                    "OUTCOME_UNKNOWN"));
            Set<String> actual = new HashSet<String>();
            for (ItemUseRefusalReason reason : ItemUseRefusalReason.values()) {
                actual.add(reason.name());
            }

            assertEquals(expected, actual);
        }

        @Test
        void extensionKeys_shouldMatchTheContract() {
            assertEquals("reason", ItemUseRefusal.REASON);
            assertEquals("reuseRemainingMs", ItemUseRefusal.REUSE_REMAINING_MS);
        }
    }
}
