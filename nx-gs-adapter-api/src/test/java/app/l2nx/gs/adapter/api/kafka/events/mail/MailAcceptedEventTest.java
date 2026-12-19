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

class MailAcceptedEventTest {

    private static final MailRef MAIL = new MailRef(42L, Instant.parse("2026-06-16T12:00:00Z"));

    private static MailAcceptedEvent.Builder valid() {
        return MailAcceptedEvent.builder().eventId(UUID.randomUUID()).mail(MAIL).claimedByCharacterId(268437521L);
    }

    private static Stream<MailAcceptedEvent.Builder> withoutAttachments() {
        return Stream.of(valid(), valid().attachments(null));
    }

    @ParameterizedTest
    @MethodSource("withoutAttachments")
    void getAttachments_shouldReturnEmptyList_whenBuilderOmitsOrPassesNull(MailAcceptedEvent.Builder builder) {
        assertTrue(builder.build().getAttachments().isEmpty());
    }

    @Test
    void constructor_shouldDefensivelyCopyAndFreezeAttachmentsList() {
        List<MailItemMovement> source = new ArrayList<MailItemMovement>();
        source.add(stub(1L, 2L));

        MailAcceptedEvent event = valid().attachments(source).build();

        source.add(stub(3L, 4L));

        assertEquals(1, event.getAttachments().size());
        assertThrows(
                UnsupportedOperationException.class,
                () -> event.getAttachments().add(stub(3L, 4L)));
    }

    @Test
    void toBuilder_shouldRoundtripAllFields() {
        UUID eventId = UUID.randomUUID();
        MailAcceptedEvent original = MailAcceptedEvent.builder()
                .eventId(eventId)
                .mail(MAIL)
                .claimedByCharacterId(268437521L)
                .attachments(Arrays.asList(stub(1L, 2L), stub(3L, 4L)))
                .metadata(Collections.singletonMap("k", "v"))
                .build();

        MailAcceptedEvent copy = original.toBuilder().build();

        assertEquals(original, copy);
        assertEquals(eventId, copy.getEventId());
        assertEquals(MAIL, copy.getMail());
        assertEquals(268437521L, copy.getClaimedByCharacterId());
        assertEquals(Arrays.asList(stub(1L, 2L), stub(3L, 4L)), copy.getAttachments());
        assertEquals(Collections.singletonMap("k", "v"), copy.getMetadata());
    }

    @Test
    void constructor_shouldReject_whenMailNull() {
        MailAcceptedEvent.Builder builder = valid().mail(null);

        assertThrows(NullPointerException.class, builder::build);
    }

    @Test
    void gson_shouldRoundtrip_whenCharacterUnknown() {
        MailAcceptedEvent original = valid().claimedByCharacterId(null).build();

        String json = GSON.toJson(original);

        assertFalse(json.contains("claimedByCharacterId"));
        assertTrue(json.contains("\"mail\":{\"mailId\":42,\"expiresAt\":\"2026-06-16T12:00:00Z\"}"));
        assertEquals(original, GSON.fromJson(json, MailAcceptedEvent.class));
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(MailAcceptedEvent.class).verify();
    }

    private static MailItemMovement stub(long itemId, long newItemId) {
        return MailItemMovement.builder()
                .item(ItemSnapshot.builder().itemId(itemId).itemTemplateId(57L).build())
                .newItemId(newItemId)
                .count(1L)
                .build();
    }
}
