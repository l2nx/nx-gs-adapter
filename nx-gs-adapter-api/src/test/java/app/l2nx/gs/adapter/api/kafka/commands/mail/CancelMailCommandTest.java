package app.l2nx.gs.adapter.api.kafka.commands.mail;

import static app.l2nx.gs.adapter.api.WireGson.GSON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

class CancelMailCommandTest {

    private static final UUID KEY = UUID.fromString("5b1f3c2e-0000-4000-8000-000000000001");

    private static CancelMailCommand.Builder valid() {
        return CancelMailCommand.builder()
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
                invalid("idempotencyKey", NullPointerException.class, b -> b.idempotencyKey(null)),
                invalid("deadline", NullPointerException.class, b -> b.deadline(null)),
                invalid("initiator", NullPointerException.class, b -> b.initiator(null)));
    }

    private static Arguments invalid(
            String field, Class<? extends Throwable> expected, Consumer<CancelMailCommand.Builder> change) {
        return Arguments.of(field, expected, change);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("invalidFields")
    void constructor_shouldReject_whenFieldInvalid(
            String field, Class<? extends Throwable> expected, Consumer<CancelMailCommand.Builder> change) {
        CancelMailCommand.Builder builder = valid();
        change.accept(builder);

        Throwable actual = assertThrows(expected, builder::build);
        assertTrue(actual.getMessage().contains(field));
    }

    @Test
    void gson_shouldRoundtripAllFields() {
        CancelMailCommand original = valid().ownerVerified(true).build();

        String json = GSON.toJson(original);

        assertEquals(
                "{\"characterId\":1,\"mail\":{\"mailId\":10,\"expiresAt\":\"2026-08-26T12:00:00Z\"},"
                        + "\"ownerVerified\":true,"
                        + "\"deadline\":\"2026-08-11T12:00:00Z\",\"idempotencyKey\":\"" + KEY + "\",\"initiator\":"
                        + TestInitiators.USER_JSON + "}",
                json);
        assertEquals(original, GSON.fromJson(json, CancelMailCommand.class));
        assertEquals(original, original.toBuilder().build());
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(CancelMailCommand.class).verify();
    }
}
