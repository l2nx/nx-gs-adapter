package app.l2nx.gs.adapter.api.kafka.commands.mail;

import static app.l2nx.gs.adapter.api.WireGson.GSON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import java.time.Instant;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;

class ReadMailCommandTest {

    private static final MailRef MAIL = new MailRef(10L, Instant.parse("2026-08-26T12:00:00Z"));

    @Test
    void constructor_shouldReject_whenRequiredFieldMissing() {
        assertThrows(IllegalArgumentException.class, () -> new ReadMailCommand(0L, MAIL, TestInitiators.USER));
        assertThrows(NullPointerException.class, () -> new ReadMailCommand(1L, null, TestInitiators.USER));
        assertThrows(NullPointerException.class, () -> new ReadMailCommand(1L, MAIL, null));
    }

    @Test
    void ownerScoped_shouldHoldWithoutOwnerVerifiedOnTheWire() {
        ReadMailCommand original = new ReadMailCommand(1L, MAIL, TestInitiators.USER);

        String json = GSON.toJson(original);

        assertTrue(original.ownerScoped());
        assertFalse(original.isOwnerVerified());
        assertEquals(
                "{\"characterId\":1,\"mail\":{\"mailId\":10,\"expiresAt\":\"2026-08-26T12:00:00Z\"},\"initiator\":"
                        + TestInitiators.USER_JSON + "}",
                json);
        assertEquals(original, GSON.fromJson(json, ReadMailCommand.class));
        assertEquals(original, original.toBuilder().build());
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(ReadMailCommand.class).verify();
    }
}
