package app.l2nx.gs.adapter.api.kafka.events.mail;

import static app.l2nx.gs.adapter.api.WireGson.GSON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.domain.item.ItemSnapshot;
import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.events.mail.model.MailContent;
import app.l2nx.gs.adapter.api.kafka.events.mail.model.MailItemMovement;
import app.l2nx.gs.adapter.api.kafka.events.mail.model.MailParty;
import app.l2nx.gs.adapter.api.kafka.events.mail.model.MailType;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class MailSentEventTest {

    private static final UUID EVENT_ID = UUID.fromString("019a0000-0000-7000-8000-000000000001");
    private static final MailParty OLYA = new MailParty(268437520L, "Olya");
    private static final MailParty VASYA = new MailParty(268437521L, "Vasya");

    private static MailSentEvent.Builder valid() {
        return MailSentEvent.builder()
                .eventId(EVENT_ID)
                .mail(new MailRef(42L, Instant.parse("2026-06-16T12:00:00Z")))
                .sender(OLYA)
                .receiver(VASYA);
    }

    private static MailItemMovement line() {
        return new MailItemMovement(ItemSnapshot.builder().itemTemplateId(57L).build(), null, 5L);
    }

    static Stream<Arguments> invalidFields() {
        return Stream.of(
                invalid("mail", NullPointerException.class, b -> b.mail(null)),
                invalid("sender", NullPointerException.class, b -> b.sender(null)),
                invalid("receiver", NullPointerException.class, b -> b.receiver(null)),
                invalid("returned", IllegalArgumentException.class, b -> b.returned(true)),
                invalid(
                        "returned",
                        IllegalArgumentException.class,
                        b -> b.returned(true).type(MailType.SYSTEM).sender(new MailParty(null, null))),
                invalid("sender.characterId", IllegalArgumentException.class, b -> b.type(MailType.SYSTEM)));
    }

    private static Arguments invalid(
            String field, Class<? extends Throwable> expected, Consumer<MailSentEvent.Builder> change) {
        return Arguments.of(field, expected, change);
    }

    @Nested
    class Constructor {

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("app.l2nx.gs.adapter.api.kafka.events.mail.MailSentEventTest#invalidFields")
        void constructor_shouldReject_whenFieldInvalid(
                String field, Class<? extends Throwable> expected, Consumer<MailSentEvent.Builder> change) {
            MailSentEvent.Builder builder = valid();
            change.accept(builder);

            Throwable actual = assertThrows(expected, builder::build);
            assertTrue(actual.getMessage().contains(field));
        }
    }

    @Nested
    class Wire {

        @Test
        void gson_shouldRoundtripAllFields() {
            MailSentEvent original = valid().sentAt(Instant.parse("2026-06-01T12:00:00Z"))
                    .type(MailType.PLAYER)
                    .returned(true)
                    .title("Title")
                    .content(new MailContent("Body", Collections.singletonList(line()), 1_000_000L))
                    .metadata(Collections.singletonMap("k", "v"))
                    .build();

            String json = GSON.toJson(original);

            assertEquals(
                    "{\"eventId\":\"" + EVENT_ID + "\",\"mail\":{\"mailId\":42,\"expiresAt\":\"2026-06-16T12:00:00Z\"},"
                            + "\"sentAt\":\"2026-06-01T12:00:00Z\",\"type\":\"PLAYER\",\"returned\":true,"
                            + "\"sender\":{\"characterId\":268437520,\"name\":\"Olya\"},"
                            + "\"receiver\":{\"characterId\":268437521,\"name\":\"Vasya\"},\"title\":\"Title\","
                            + "\"content\":{\"body\":\"Body\",\"attachments\":[{\"item\":{\"itemTemplateId\":57},\"count\":5}],"
                            + "\"codAdena\":1000000},\"metadata\":{\"k\":\"v\"}}",
                    json);
            assertEquals(original, GSON.fromJson(json, MailSentEvent.class));
            assertEquals(original, original.toBuilder().build());
        }

        @Test
        void gson_shouldOmitWhatAClientCannotSee_whenMailIsUnopened() {
            MailSentEvent original = valid().sender(new MailParty(null, "Olya")).build();

            String json = GSON.toJson(original);

            assertEquals(
                    "{\"eventId\":\"" + EVENT_ID + "\",\"mail\":{\"mailId\":42,\"expiresAt\":\"2026-06-16T12:00:00Z\"},"
                            + "\"returned\":false,\"sender\":{\"name\":\"Olya\"},"
                            + "\"receiver\":{\"characterId\":268437521,\"name\":\"Vasya\"}}",
                    json);
            assertNull(GSON.fromJson(json, MailSentEvent.class).getContent());
        }

        @Test
        void gson_shouldWriteAnEmptySender_whenSystemMailHasNoAuthor() {
            MailSentEvent original = valid().type(MailType.SYSTEM)
                    .sender(new MailParty(null, null))
                    .build();

            assertTrue(GSON.toJson(original).contains("\"type\":\"SYSTEM\",\"returned\":false,\"sender\":{},"));
        }
    }

    @Nested
    class Parts {

        @Test
        void party_shouldReject_whenPresentValueIsNoValue() {
            assertThrows(IllegalArgumentException.class, () -> new MailParty(0L, "Olya"));
            assertThrows(IllegalArgumentException.class, () -> new MailParty(-1L, null));
            assertThrows(IllegalArgumentException.class, () -> new MailParty(1L, " "));
        }

        @Test
        void content_shouldReject_whenCodAdenaNotPositive() {
            assertThrows(IllegalArgumentException.class, () -> new MailContent(null, null, 0L));
        }

        @Test
        void content_shouldCopyAndFreezeAttachments() {
            List<MailItemMovement> source = new ArrayList<MailItemMovement>(Collections.singletonList(line()));

            MailContent actual = new MailContent(null, source, null);
            source.add(line());

            assertEquals(1, actual.getAttachments().size());
            assertThrows(
                    UnsupportedOperationException.class,
                    () -> actual.getAttachments().add(line()));
            assertTrue(MailContent.builder().build().getAttachments().isEmpty());
        }
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(MailSentEvent.class).verify();
        EqualsVerifier.forClass(MailParty.class).verify();
        EqualsVerifier.forClass(MailContent.class).verify();
    }
}
