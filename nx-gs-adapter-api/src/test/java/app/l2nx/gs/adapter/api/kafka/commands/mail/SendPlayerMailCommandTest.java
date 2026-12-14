package app.l2nx.gs.adapter.api.kafka.commands.mail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import app.l2nx.gs.adapter.api.kafka.commands.mail.model.PlayerMailItem;
import app.l2nx.gs.adapter.api.kafka.commands.mail.model.SendPlayerMailRefusalReason;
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

class SendPlayerMailCommandTest {

    private static final Instant DEADLINE = Instant.parse("2026-08-11T12:00:00Z");
    private static final UUID KEY = UUID.fromString("5b1f3c2e-0000-4000-8000-000000000001");
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    Instant.class, (JsonSerializer<Instant>) (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(
                    Instant.class, (JsonDeserializer<Instant>) (json, type, ctx) -> Instant.parse(json.getAsString()))
            .create();

    private static SendPlayerMailCommand.Builder valid() {
        return SendPlayerMailCommand.builder()
                .senderCharacterId(1L)
                .recipientCharacterId(2L)
                .title("Hello")
                .idempotencyKey(KEY)
                .deadline(DEADLINE)
                .initiator(TestInitiators.USER);
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(SendPlayerMailCommand.class).verify();
    }

    @Test
    void gsonRoundTrip_shouldWriteIdempotencyKeyOnWire() {
        assertTrue(GSON.toJson(valid().build()).contains("\"idempotencyKey\":\"" + KEY + "\""));
    }

    static Stream<Arguments> invalidValues() {
        return Stream.of(
                invalid(
                        "deadline",
                        NullPointerException.class,
                        () -> valid().deadline(null).build()),
                invalid(
                        "idempotencyKey",
                        NullPointerException.class,
                        () -> valid().idempotencyKey(null).build()),
                invalid(
                        "senderCharacterId",
                        IllegalArgumentException.class,
                        () -> valid().senderCharacterId(null).build()),
                invalid(
                        "recipientCharacterId",
                        IllegalArgumentException.class,
                        () -> valid().recipientCharacterId(null).build()),
                invalid(
                        "title",
                        IllegalArgumentException.class,
                        () -> valid().title(null).build()),
                invalid(
                        "adena",
                        IllegalArgumentException.class,
                        () -> valid().adena(0L).build()),
                invalid(
                        "adena",
                        IllegalArgumentException.class,
                        () -> valid().adena(-1L).build()),
                invalid(
                        "codPrice",
                        IllegalArgumentException.class,
                        () -> valid().codPrice(0L).build()),
                invalid(
                        "codPrice",
                        IllegalArgumentException.class,
                        () -> valid().codPrice(-5L).build()),
                invalid("count", IllegalArgumentException.class, () -> new PlayerMailItem(1L, 0L)),
                invalid("itemId", IllegalArgumentException.class, () -> new PlayerMailItem(null, 1L)),
                invalid("count", IllegalArgumentException.class, () -> new PlayerMailItem(1L, null)));
    }

    private static Arguments invalid(String field, Class<? extends Exception> expected, Executable build) {
        return Arguments.of(field, expected, build);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("invalidValues")
    void constructor_shouldReject_whenValueIsMissingOrNotPositive(
            String field, Class<? extends Exception> expected, Executable build) {
        Exception ex = assertThrows(expected, build);
        assertTrue(ex.getMessage().contains(field), ex.getMessage());
    }

    @Test
    void constructor_shouldNormalizeNullItemsToEmpty() {
        SendPlayerMailCommand cmd = valid().items(null).build();

        assertTrue(cmd.getItems().isEmpty());
        assertNull(cmd.getAdena());
        assertNull(cmd.getCodPrice());
    }

    @Test
    void getItems_shouldBeUnmodifiable() {
        SendPlayerMailCommand cmd = valid().items(Collections.singletonList(new PlayerMailItem(1L, 1L)))
                .build();

        assertThrows(UnsupportedOperationException.class, () -> cmd.getItems().clear());
    }

    @Test
    void gsonRoundTrip_shouldKeepAllFields() {
        List<PlayerMailItem> items = Arrays.asList(new PlayerMailItem(10L, 3L), new PlayerMailItem(11L, 1L));

        SendPlayerMailCommand cmd = valid().body("text")
                .items(items)
                .adena(500L)
                .codPrice(900L)
                .ownerVerified(true)
                .build();

        assertEquals(1L, cmd.getSenderCharacterId().longValue());
        assertEquals(2L, cmd.getRecipientCharacterId().longValue());
        assertEquals("Hello", cmd.getTitle());
        assertEquals("text", cmd.getBody());
        assertEquals(items, cmd.getItems());
        assertEquals(500L, cmd.getAdena().longValue());
        assertEquals(900L, cmd.getCodPrice().longValue());
        assertTrue(cmd.isOwnerVerified());
        assertEquals(KEY, cmd.getIdempotencyKey());
        assertEquals(DEADLINE, cmd.getDeadline());
        assertEquals(cmd, cmd.toBuilder().build());
        assertEquals(cmd, GSON.fromJson(GSON.toJson(cmd), SendPlayerMailCommand.class));
        assertEquals(TestInitiators.USER, cmd.getInitiator());
        assertEquals(10L, cmd.getItems().get(0).getItemId());
        assertEquals(3L, cmd.getItems().get(0).getCount());
    }

    @Test
    void gsonRoundTrip_shouldKeepResult() {
        SendPlayerMailResult result = SendPlayerMailResult.builder()
                .mailId(10243L)
                .gameFee(Fee.of(57, 1100L))
                .appFee(Fee.of(57, 50_000L))
                .build();

        assertEquals(result, GSON.fromJson(GSON.toJson(result), SendPlayerMailResult.class));
        assertEquals(result, result.toBuilder().build());
        assertEquals(
                "{\"mailId\":10243,\"gameFee\":{\"itemTemplateId\":57,\"itemTemplateCount\":1100},"
                        + "\"appFee\":{\"itemTemplateId\":57,\"itemTemplateCount\":50000}}",
                GSON.toJson(result));
    }

    @Test
    void gsonRoundTrip_shouldOmitFees_whenNoneTaken() {
        SendPlayerMailResult result =
                SendPlayerMailResult.builder().mailId(10243L).build();

        assertEquals("{\"mailId\":10243}", GSON.toJson(result));
    }

    @Nested
    class Refusal {

        @Test
        void reasons_shouldMatchTheContractedSet() {
            Set<String> expected = new HashSet<String>(Arrays.asList(
                    "RECIPIENT_NOT_FOUND",
                    "CHARACTER_BANNED",
                    "RECIPIENT_BANNED",
                    "CHARACTER_JAILED",
                    "TRANSACTIONS_FORBIDDEN",
                    "ITEM_LOCKED",
                    "RECIPIENT_BLOCKED_SENDER",
                    "RECIPIENT_GM_ONLY",
                    "SELF_SEND",
                    "TOO_MANY_ATTACHMENTS",
                    "TOO_MANY_LINES",
                    "ADENA_OVERFLOW",
                    "COD_REQUIRES_ITEMS",
                    "ITEM_NOT_TRANSFERABLE",
                    "NOT_ENOUGH_ADENA",
                    "INSUFFICIENT_FEE",
                    "FEATURE_DISABLED",
                    "RECIPIENT_INBOX_FULL",
                    "OUTBOX_FULL",
                    "CHARACTER_BUSY",
                    "NOT_IN_PEACE_ZONE",
                    "MAIL_DISABLED",
                    "ATTACHMENTS_DISABLED",
                    "LEVEL_TOO_LOW",
                    "RESTORE_IN_PROGRESS",
                    "MAIL_DELIVERY_FAILED",
                    "OUTCOME_UNKNOWN"));

            assertEquals(expected, names(SendPlayerMailRefusalReason.values()));
        }

        @Test
        void extensionKeys_shouldBeTheWireNames() {
            assertEquals("reason", SendPlayerMailRefusal.REASON);
            assertEquals("itemId", SendPlayerMailRefusal.ITEM_ID);
            assertEquals("appFee", SendPlayerMailRefusal.APP_FEE);
        }

        private Set<String> names(Enum<?>[] values) {
            Set<String> names = new HashSet<String>();
            for (Enum<?> value : values) {
                names.add(value.name());
            }
            return names;
        }
    }
}
