package app.l2nx.gs.adapter.api.kafka.commands.character.teleport;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import app.l2nx.gs.adapter.api.kafka.commands.character.teleport.model.TeleportDestination;
import app.l2nx.gs.adapter.api.kafka.commands.character.teleport.model.TeleportDestinationType;
import app.l2nx.gs.adapter.api.kafka.commands.character.teleport.model.TeleportRefusalReason;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashSet;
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
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class TeleportCharacterCommandTest {

    private static final Instant DEADLINE = Instant.parse("2026-12-08T12:00:30Z");
    private static final UUID KEY = UUID.fromString("6c1f3a0e-5d0b-5b8e-9a51-0e2f1c4d7a10");
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    Instant.class, (JsonSerializer<Instant>) (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(
                    Instant.class, (JsonDeserializer<Instant>) (json, type, ctx) -> Instant.parse(json.getAsString()))
            .create();

    private static TeleportDestination.Builder bookmark() {
        return TeleportDestination.builder()
                .type(TeleportDestinationType.BOOKMARK)
                .bookmarkId(3);
    }

    private static TeleportCharacterCommand.Builder teleport() {
        return TeleportCharacterCommand.builder()
                .characterId(268_481_234L)
                .destination(bookmark().build())
                .ownerVerified(true)
                .deadline(DEADLINE)
                .idempotencyKey(KEY)
                .initiator(TestInitiators.USER);
    }

    private static CancelTeleportCommand.Builder cancel() {
        return CancelTeleportCommand.builder()
                .characterId(268_481_234L)
                .deadline(DEADLINE)
                .idempotencyKey(KEY)
                .initiator(TestInitiators.USER);
    }

    static Stream<Arguments> missingRequired() {
        return Stream.of(
                missing(
                        "teleport destination",
                        () -> teleport().destination(null).build()),
                missing("teleport deadline", () -> teleport().deadline(null).build()),
                missing(
                        "teleport idempotencyKey",
                        () -> teleport().idempotencyKey(null).build()),
                missing("teleport initiator", () -> teleport().initiator(null).build()),
                missing("cancel deadline", () -> cancel().deadline(null).build()),
                missing(
                        "cancel idempotencyKey",
                        () -> cancel().idempotencyKey(null).build()),
                missing("cancel initiator", () -> cancel().initiator(null).build()),
                missing("destination type", () -> bookmark().type((String) null).build()));
    }

    private static Arguments missing(String name, Executable build) {
        return Arguments.of(name, build);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("missingRequired")
    void build_shouldThrow_whenARequiredFieldIsNull(String name, Executable build) {
        assertThrows(NullPointerException.class, build);
    }

    @Nested
    class Destination {

        @ParameterizedTest(name = "[{0}]")
        @ValueSource(strings = {"", "  "})
        void build_shouldThrow_whenTypeIsBlank(String blank) {
            TeleportDestination.Builder builder = bookmark().type(blank);

            assertThrows(IllegalArgumentException.class, builder::build);
        }

        @ParameterizedTest(name = "bookmarkId={0}")
        @NullSource
        @ValueSource(ints = {0, -1})
        void build_shouldThrow_whenABookmarkHasNoPositiveId(Integer bookmarkId) {
            TeleportDestination.Builder builder = bookmark().bookmarkId(bookmarkId);

            assertThrows(IllegalArgumentException.class, builder::build);
        }

        @Test
        void build_shouldKeepATokenThisApiDoesNotKnow() {
            TeleportDestination actual =
                    TeleportDestination.builder().type("GATEKEEPER").build();

            assertEquals("GATEKEEPER", actual.getType());
            assertNull(actual.getBookmarkId());
            assertNull(TeleportDestinationType.fromToken(actual.getType()));
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(TeleportDestination.class).verify();
        }
    }

    @Nested
    class Teleport {

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(TeleportCharacterCommand.class).verify();
        }

        @Test
        void gson_shouldWriteTheDocumentedShape() {
            String actual = GSON.toJson(teleport().build());

            assertEquals(
                    "{\"characterId\":268481234,\"destination\":{\"type\":\"BOOKMARK\",\"bookmarkId\":3},"
                            + "\"ownerVerified\":true,\"deadline\":\"2026-12-08T12:00:30Z\","
                            + "\"idempotencyKey\":\"6c1f3a0e-5d0b-5b8e-9a51-0e2f1c4d7a10\",\"initiator\":"
                            + TestInitiators.USER_JSON + "}",
                    actual);
        }

        @Test
        void gson_shouldRoundtripAllFields() {
            TeleportCharacterCommand expected = teleport().build();

            assertEquals(268_481_234L, expected.getCharacterId());
            assertEquals(bookmark().build(), expected.getDestination());
            assertTrue(expected.isOwnerVerified());
            assertEquals(DEADLINE, expected.getDeadline());
            assertEquals(KEY, expected.getIdempotencyKey());
            assertEquals(TestInitiators.USER, expected.getInitiator());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected.hashCode(), expected.toBuilder().build().hashCode());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), TeleportCharacterCommand.class));
        }

        @Test
        void result_shouldRoundtripFields() {
            TeleportCharacterResult actual = TeleportCharacterResult.builder()
                    .x(82_698)
                    .y(148_638)
                    .z(-3_473)
                    .build();

            assertEquals(82_698, actual.getX());
            assertEquals(148_638, actual.getY());
            assertEquals(-3_473, actual.getZ());
            assertEquals(actual, actual.toBuilder().build());
            assertEquals(actual, GSON.fromJson(GSON.toJson(actual), TeleportCharacterResult.class));
            EqualsVerifier.forClass(TeleportCharacterResult.class).verify();
        }
    }

    @Nested
    class Cancel {

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(CancelTeleportCommand.class).verify();
        }

        @Test
        void gson_shouldRoundtripAllFields() {
            CancelTeleportCommand expected = cancel().build();

            assertEquals(268_481_234L, expected.getCharacterId());
            assertFalse(expected.isOwnerVerified());
            assertEquals(DEADLINE, expected.getDeadline());
            assertEquals(KEY, expected.getIdempotencyKey());
            assertEquals(TestInitiators.USER, expected.getInitiator());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), CancelTeleportCommand.class));
        }

        @Test
        void result_shouldRoundtripFields() {
            CancelTeleportResult actual = new CancelTeleportResult(true);

            assertTrue(actual.isCancelled());
            assertEquals(actual, GSON.fromJson(GSON.toJson(actual), CancelTeleportResult.class));
            assertNotEquals(actual, new CancelTeleportResult(false));
            EqualsVerifier.forClass(CancelTeleportResult.class).verify();
        }
    }

    @Nested
    class FromToken {

        @Test
        void fromToken_shouldReturnTheConstant_whenTheTokenIsKnown() {
            assertEquals(TeleportDestinationType.BOOKMARK, TeleportDestinationType.fromToken("BOOKMARK"));
        }

        @ParameterizedTest(name = "[{0}]")
        @NullSource
        @ValueSource(strings = {"GATEKEEPER", "bookmark", ""})
        void fromToken_shouldReturnNull_whenTheTokenIsUnknown(String token) {
            assertNull(TeleportDestinationType.fromToken(token));
        }
    }

    @Nested
    class Refusal {

        @Test
        void reasons_shouldMatchTheContractedSet() {
            Set<String> expected = new HashSet<String>(Arrays.asList(
                    "CHARACTER_BANNED",
                    "CHARACTER_JAILED",
                    "NO_HEADLESS_SESSION",
                    "DESTINATION_UNSUPPORTED",
                    "DESTINATION_NOT_FOUND",
                    "NO_TELEPORT_ITEM",
                    "IN_COMBAT",
                    "CHARACTER_DEAD",
                    "RESTRICTED_STATE",
                    "RESTRICTED_ZONE",
                    "TELEPORT_IN_PROGRESS",
                    "CAST_CANCELLED",
                    "CAST_INTERRUPTED"));
            Set<String> actual = new HashSet<String>();
            for (TeleportRefusalReason reason : TeleportRefusalReason.values()) {
                actual.add(reason.name());
            }

            assertEquals(expected, actual);
        }

        @Test
        void reasonKey_shouldBeTheWireName() {
            assertEquals("reason", TeleportRefusal.REASON);
        }
    }
}
