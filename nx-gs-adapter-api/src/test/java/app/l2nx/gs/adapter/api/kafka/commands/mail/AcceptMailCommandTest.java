package app.l2nx.gs.adapter.api.kafka.commands.mail;

import static app.l2nx.gs.adapter.api.WireGson.GSON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import java.time.Instant;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class AcceptMailCommandTest {

    private static final UUID KEY = UUID.fromString("5b1f3c2e-0000-4000-8000-000000000001");

    private static AcceptMailCommand.Builder valid() {
        return AcceptMailCommand.builder()
                .characterId(1L)
                .mail(new MailRef(10L, Instant.parse("2026-08-26T12:00:00Z")))
                .idempotencyKey(KEY)
                .deadline(Instant.parse("2026-08-11T12:00:00Z"))
                .initiator(TestInitiators.USER);
    }

    static Stream<Arguments> invalidFields() {
        return Stream.of(
                invalid("characterId", IllegalArgumentException.class, b -> b.characterId(0L)),
                invalid("mail", NullPointerException.class, b -> b.mail(null)),
                invalid("codAdena", IllegalArgumentException.class, b -> b.codAdena(0L)),
                invalid("codAdena", IllegalArgumentException.class, b -> b.codAdena(-1L)),
                invalid("idempotencyKey", NullPointerException.class, b -> b.idempotencyKey(null)),
                invalid("deadline", NullPointerException.class, b -> b.deadline(null)),
                invalid("initiator", NullPointerException.class, b -> b.initiator(null)));
    }

    private static Arguments invalid(
            String field, Class<? extends Throwable> expected, Consumer<AcceptMailCommand.Builder> change) {
        return Arguments.of(field, expected, change);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("invalidFields")
    void constructor_shouldReject_whenFieldInvalid(
            String field, Class<? extends Throwable> expected, Consumer<AcceptMailCommand.Builder> change) {
        AcceptMailCommand.Builder builder = valid();
        change.accept(builder);

        Throwable actual = assertThrows(expected, builder::build);
        assertTrue(actual.getMessage().contains(field));
    }

    @Test
    void constructor_shouldReadAbsentConsentsAsNone() {
        AcceptMailCommand actual = valid().build();

        assertNull(actual.getCodAdena());
        assertNull(actual.getAcceptedGameFee());
    }

    @Test
    void gson_shouldRoundtripAllFields() {
        AcceptMailCommand original = valid().codAdena(900L)
                .acceptedGameFee(Fee.of(57, 500L))
                .ownerVerified(true)
                .build();

        String json = GSON.toJson(original);

        assertEquals(
                "{\"characterId\":1,\"mail\":{\"mailId\":10,\"expiresAt\":\"2026-08-26T12:00:00Z\"},\"codAdena\":900,"
                        + "\"acceptedGameFee\":{\"itemTemplateId\":57,\"itemTemplateCount\":500},\"ownerVerified\":true,"
                        + "\"deadline\":\"2026-08-11T12:00:00Z\",\"idempotencyKey\":\"" + KEY + "\",\"initiator\":"
                        + TestInitiators.USER_JSON + "}",
                json);
        assertEquals(original, GSON.fromJson(json, AcceptMailCommand.class));
        assertEquals(original, original.toBuilder().build());
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(AcceptMailCommand.class).verify();
    }
}
