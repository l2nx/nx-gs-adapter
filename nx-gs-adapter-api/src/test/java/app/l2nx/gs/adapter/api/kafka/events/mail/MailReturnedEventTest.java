package app.l2nx.gs.adapter.api.kafka.events.mail;

import static app.l2nx.gs.adapter.api.WireGson.GSON;
import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.domain.item.ItemSnapshot;
import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.events.mail.model.MailItemMovement;
import java.time.Instant;
import java.util.*;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class MailReturnedEventTest {

    private static final MailRef MAIL = new MailRef(42L, Instant.parse("2026-06-16T12:00:00Z"));

    private static MailReturnedEvent.Builder valid() {
        return MailReturnedEvent.builder().eventId(UUID.randomUUID()).mail(MAIL).returnedToSenderId(268437520L);
    }

    private static Stream<MailReturnedEvent.Builder> withoutAttachments() {
        return Stream.of(valid(), valid().attachments(null));
    }

    @ParameterizedTest
    @MethodSource("withoutAttachments")
    void getAttachments_shouldReturnEmptyList_whenBuilderOmitsOrPassesNull(MailReturnedEvent.Builder builder) {
        assertTrue(builder.build().getAttachments().isEmpty());
    }

    @Test
    void constructor_shouldDefensivelyCopyAndFreezeAttachmentsList() {
        List<MailItemMovement> source = new ArrayList<MailItemMovement>();
        source.add(stub(1L));

        MailReturnedEvent event = valid().attachments(source).build();

        source.add(stub(2L));

        assertEquals(1, event.getAttachments().size());
        assertThrows(
                UnsupportedOperationException.class,
                () -> event.getAttachments().add(stub(2L)));
    }

    @Test
    void toBuilder_shouldRoundtripAllFields() {
        UUID eventId = UUID.randomUUID();
        MailReturnedEvent original = MailReturnedEvent.builder()
                .eventId(eventId)
                .mail(MAIL)
                .returnedToSenderId(268437520L)
                .attachments(Arrays.asList(stub(1L), stub(2L)))
                .metadata(Collections.singletonMap("k", "v"))
                .build();

        MailReturnedEvent copy = original.toBuilder().build();

        assertEquals(original, copy);
        assertEquals(eventId, copy.getEventId());
        assertEquals(MAIL, copy.getMail());
        assertEquals(268437520L, copy.getReturnedToSenderId());
        assertEquals(Arrays.asList(stub(1L), stub(2L)), copy.getAttachments());
        assertEquals(Collections.singletonMap("k", "v"), copy.getMetadata());
    }

    @Test
    void constructor_shouldReject_whenMailNull() {
        MailReturnedEvent.Builder builder = valid().mail(null);

        assertThrows(NullPointerException.class, builder::build);
    }

    @Test
    void gson_shouldRoundtrip_whenCharacterUnknown() {
        MailReturnedEvent original = valid().returnedToSenderId(null).build();

        String json = GSON.toJson(original);

        assertFalse(json.contains("returnedToSenderId"));
        assertTrue(json.contains("\"mail\":{\"mailId\":42,\"expiresAt\":\"2026-06-16T12:00:00Z\"}"));
        assertEquals(original, GSON.fromJson(json, MailReturnedEvent.class));
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(MailReturnedEvent.class).verify();
    }

    private static MailItemMovement stub(long itemId) {
        return MailItemMovement.builder()
                .item(ItemSnapshot.builder().itemId(itemId).itemTemplateId(57L).build())
                .newItemId(itemId)
                .count(1L)
                .build();
    }
}
