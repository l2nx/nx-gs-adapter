package app.l2nx.gs.adapter.api.kafka.commands.mail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import app.l2nx.gs.adapter.api.kafka.commands.mail.model.AcceptMailRefusalReason;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class AcceptMailCommandTest {

    private static final Instant DEADLINE = Instant.parse("2026-08-11T12:00:00Z");
    private static final UUID KEY = UUID.fromString("5b1f3c2e-0000-4000-8000-000000000001");

    private static AcceptMailCommand.Builder valid() {
        return AcceptMailCommand.builder()
                .receiverCharacterId(1L)
                .mailId(10L)
                .expectedSenderCharacterId(2L)
                .expectedCodAdena(0L)
                .idempotencyKey(KEY)
                .deadline(DEADLINE)
                .initiator(TestInitiators.USER);
    }

    static Stream<Arguments> invalidFields() {
        return Stream.of(
                Arguments.of(
                        "receiverCharacterId", IllegalArgumentException.class, (Consumer<AcceptMailCommand.Builder>)
                                b -> b.receiverCharacterId(null)),
                Arguments.of("mailId", IllegalArgumentException.class, (Consumer<AcceptMailCommand.Builder>)
                        b -> b.mailId(null)),
                Arguments.of("expectedSenderCharacterId", IllegalArgumentException.class, (Consumer<
                                AcceptMailCommand.Builder>)
                        b -> b.expectedSenderCharacterId(null)),
                Arguments.of("expectedCodAdena", IllegalArgumentException.class, (Consumer<AcceptMailCommand.Builder>)
                        b -> b.expectedCodAdena(null)),
                Arguments.of("idempotencyKey", NullPointerException.class, (Consumer<AcceptMailCommand.Builder>)
                        b -> b.idempotencyKey(null)),
                Arguments.of("deadline", NullPointerException.class, (Consumer<AcceptMailCommand.Builder>)
                        b -> b.deadline(null)),
                Arguments.of("expectedCodAdena", IllegalArgumentException.class, (Consumer<AcceptMailCommand.Builder>)
                        b -> b.expectedCodAdena(-1L)),
                Arguments.of("acceptedFeeAdena", IllegalArgumentException.class, (Consumer<AcceptMailCommand.Builder>)
                        b -> b.acceptedFeeAdena(-1L)));
    }

    @Nested
    class Constructor {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("app.l2nx.gs.adapter.api.kafka.commands.mail.AcceptMailCommandTest#invalidFields")
        void constructor_shouldReject_whenFieldInvalid(
                String field, Class<? extends Throwable> expected, Consumer<AcceptMailCommand.Builder> change) {
            AcceptMailCommand.Builder builder = valid();
            change.accept(builder);

            Throwable actual = assertThrows(expected, builder::build);
            assertTrue(actual.getMessage().contains(field));
        }

        @Test
        void constructor_shouldAccept_whenAcceptedFeeAbsentOrZero() {
            assertNull(valid().build().getAcceptedFeeAdena());
            assertEquals(Long.valueOf(0L), valid().acceptedFeeAdena(0L).build().getAcceptedFeeAdena());
        }
    }

    @Test
    void toBuilder_shouldRoundtripAllFields() {
        AcceptMailCommand original = valid().acceptedFeeAdena(500L)
                .expectedCodAdena(900L)
                .ownerVerified(true)
                .build();

        AcceptMailCommand copy = original.toBuilder().build();

        assertEquals(original, copy);
        assertEquals(original.hashCode(), copy.hashCode());
        assertTrue(copy.isOwnerVerified());
        assertEquals(1L, original.getReceiverCharacterId());
        assertEquals(10L, original.getMailId());
        assertEquals(2L, original.getExpectedSenderCharacterId());
        assertEquals(900L, original.getExpectedCodAdena());
        assertEquals(KEY, original.getIdempotencyKey());
        assertEquals(DEADLINE, original.getDeadline());
        assertEquals(TestInitiators.USER, original.getInitiator());
    }

    @Nested
    class Refusal {

        @Test
        void reasons_shouldMatchTheContractedSet() {
            Set<String> expected = new HashSet<String>(Arrays.asList(
                    "MAIL_NOT_FOUND",
                    "CHARACTER_BANNED",
                    "TRANSACTIONS_FORBIDDEN",
                    "ITEM_LOCKED",
                    "RECEIVE_FORBIDDEN",
                    "NO_ATTACHMENTS",
                    "INVENTORY_FULL",
                    "OVERWEIGHT",
                    "NOT_ENOUGH_ADENA",
                    "INSUFFICIENT_FEE",
                    "FEATURE_DISABLED",
                    "ADENA_OVERFLOW",
                    "RECEIVE_FEE_REQUIRED",
                    "RECEIVER_DATA_UNAVAILABLE",
                    "CHARACTER_BUSY",
                    "STORE_OPEN",
                    "RESTORE_IN_PROGRESS",
                    "COMMAND_EXPIRED",
                    "OUTCOME_UNKNOWN"));

            assertEquals(expected, names(AcceptMailRefusalReason.values()));
        }

        @Test
        void extensionKeys_shouldBeTheWireNames() {
            assertEquals("reason", AcceptMailRefusal.REASON);
            assertEquals("requiredAdena", AcceptMailRefusal.REQUIRED_ADENA);
            assertEquals("availableAdena", AcceptMailRefusal.AVAILABLE_ADENA);
            assertEquals("requiredSlots", AcceptMailRefusal.REQUIRED_SLOTS);
            assertEquals("freeSlots", AcceptMailRefusal.FREE_SLOTS);
            assertEquals("requiredWeight", AcceptMailRefusal.REQUIRED_WEIGHT);
            assertEquals("freeWeight", AcceptMailRefusal.FREE_WEIGHT);
            assertEquals("feeAdena", AcceptMailRefusal.FEE_ADENA);
            assertEquals("itemTemplateId", AcceptMailRefusal.ITEM_TEMPLATE_ID);
            assertEquals("itemTemplateCount", AcceptMailRefusal.ITEM_TEMPLATE_COUNT);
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
