package app.l2nx.gs.adapter.api.kafka.events.mail;

import static app.l2nx.gs.adapter.api.WireGson.GSON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.events.mail.model.MailDeletionSide;
import java.time.Instant;
import java.util.UUID;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class MailDeletedEventTest {

    private static final UUID EVENT_ID = UUID.fromString("019a0000-0000-7000-8000-000000000001");
    private static final MailRef MAIL = new MailRef(42L, Instant.parse("2026-06-16T12:00:00Z"));
    private static final String HEAD =
            "{\"eventId\":\"" + EVENT_ID + "\",\"mail\":{\"mailId\":42,\"expiresAt\":\"2026-06-16T12:00:00Z\"}";

    @ParameterizedTest
    @EnumSource(MailDeletionSide.class)
    void gson_shouldRoundtripAllFields(MailDeletionSide side) {
        MailDeletedEvent original = new MailDeletedEvent(EVENT_ID, MAIL, side);

        String json = GSON.toJson(original);

        assertEquals(HEAD + ",\"side\":\"" + side + "\"}", json);
        assertEquals(original, GSON.fromJson(json, MailDeletedEvent.class));
        assertEquals(original, original.toBuilder().build());
    }

    @Test
    void gson_shouldRoundtripReadEvent() {
        MailReadEvent original = new MailReadEvent(EVENT_ID, MAIL);

        String json = GSON.toJson(original);

        assertEquals(HEAD + "}", json);
        assertEquals(original, GSON.fromJson(json, MailReadEvent.class));
        assertEquals(original, original.toBuilder().build());
    }

    @Test
    void constructor_shouldReject_whenMailNull() {
        assertThrows(NullPointerException.class, () -> new MailDeletedEvent(EVENT_ID, null, MailDeletionSide.SENDER));
        assertThrows(NullPointerException.class, () -> new MailReadEvent(EVENT_ID, null));
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(MailDeletedEvent.class).verify();
        EqualsVerifier.forClass(MailReadEvent.class).verify();
    }
}
