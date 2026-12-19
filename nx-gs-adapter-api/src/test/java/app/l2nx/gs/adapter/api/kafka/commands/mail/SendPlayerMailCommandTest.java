package app.l2nx.gs.adapter.api.kafka.commands.mail;

import static app.l2nx.gs.adapter.api.WireGson.GSON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import app.l2nx.gs.adapter.api.kafka.commands.mail.model.PlayerMailItem;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class SendPlayerMailCommandTest {

    private static final Instant DEADLINE = Instant.parse("2026-08-11T12:00:00Z");
    private static final UUID KEY = UUID.fromString("5b1f3c2e-0000-4000-8000-000000000001");

    private static SendPlayerMailCommand.Builder valid() {
        return SendPlayerMailCommand.builder()
                .characterId(1L)
                .receiverName("Olya")
                .title("Hello")
                .idempotencyKey(KEY)
                .deadline(DEADLINE)
                .initiator(TestInitiators.USER);
    }

    private static PlayerMailItem item(long itemId) {
        return new PlayerMailItem(itemId, 1867L, 3L);
    }

    static Stream<Arguments> invalidValues() {
        Class<? extends Exception> illegal = IllegalArgumentException.class;
        Class<? extends Exception> missing = NullPointerException.class;
        return Stream.of(
                invalid("characterId", illegal, () -> valid().characterId(0L).build()),
                invalid(
                        "receiverName",
                        illegal,
                        () -> valid().receiverName(null).build()),
                invalid("receiverName", illegal, () -> valid().receiverName(" ").build()),
                invalid(
                        "receiverCharacterId",
                        illegal,
                        () -> valid().receiverCharacterId(0L).build()),
                invalid("title", illegal, () -> valid().title(null).build()),
                invalid("adena", illegal, () -> valid().adena(0L).build()),
                invalid("codAdena", illegal, () -> valid().codAdena(0L).build()),
                invalid(
                        "repeat itemId",
                        illegal,
                        () -> valid().items(Arrays.asList(item(10L), item(10L))).build()),
                invalid(
                        "null elements",
                        illegal,
                        () -> valid().items(Arrays.asList(item(10L), null)).build()),
                invalid("deadline", missing, () -> valid().deadline(null).build()),
                invalid(
                        "idempotencyKey",
                        missing,
                        () -> valid().idempotencyKey(null).build()),
                invalid("initiator", missing, () -> valid().initiator(null).build()),
                invalid("itemId", illegal, () -> new PlayerMailItem(0L, 1867L, 1L)),
                invalid("itemTemplateId", illegal, () -> new PlayerMailItem(10L, 0L, 1L)),
                invalid("count", illegal, () -> new PlayerMailItem(10L, 1867L, 0L)));
    }

    private static Arguments invalid(String message, Class<? extends Exception> expected, Executable build) {
        return Arguments.of(message, expected, build);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("invalidValues")
    void constructor_shouldReject_whenValueInvalid(
            String message, Class<? extends Exception> expected, Executable build) {
        Exception actual = assertThrows(expected, build);

        assertTrue(actual.getMessage().contains(message), actual.getMessage());
    }

    @Test
    void constructor_shouldLeaveOptionalFieldsNull_whenOmitted() {
        SendPlayerMailCommand actual = valid().build();

        assertTrue(actual.getItems().isEmpty());
        assertNull(actual.getReceiverCharacterId());
        assertNull(actual.getBody());
        assertNull(actual.getAdena());
        assertNull(actual.getCodAdena());
    }

    @Test
    void getItems_shouldBeUnmodifiable() {
        SendPlayerMailCommand cmd =
                valid().items(Collections.singletonList(item(10L))).build();

        assertThrows(UnsupportedOperationException.class, () -> cmd.getItems().clear());
    }

    @Test
    void gson_shouldRoundtripAllFields() {
        SendPlayerMailCommand original = valid().receiverCharacterId(2L)
                .body("text")
                .items(Arrays.asList(item(10L), item(11L)))
                .adena(500L)
                .codAdena(900L)
                .ownerVerified(true)
                .build();

        String json = GSON.toJson(original);

        assertEquals(
                "{\"characterId\":1,\"receiverName\":\"Olya\",\"receiverCharacterId\":2,\"title\":\"Hello\","
                        + "\"body\":\"text\",\"items\":[{\"itemId\":10,\"itemTemplateId\":1867,\"count\":3},"
                        + "{\"itemId\":11,\"itemTemplateId\":1867,\"count\":3}],\"adena\":500,\"codAdena\":900,"
                        + "\"ownerVerified\":true,\"deadline\":\"2026-08-11T12:00:00Z\",\"idempotencyKey\":\"" + KEY
                        + "\",\"initiator\":" + TestInitiators.USER_JSON + "}",
                json);
        assertEquals(original, GSON.fromJson(json, SendPlayerMailCommand.class));
        assertEquals(original, original.toBuilder().build());
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(SendPlayerMailCommand.class).verify();
        EqualsVerifier.forClass(PlayerMailItem.class).verify();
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
}
