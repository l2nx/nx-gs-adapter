package app.l2nx.gs.adapter.api.kafka.commands.mail;

import static app.l2nx.gs.adapter.api.WireGson.GSON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import app.l2nx.gs.adapter.api.kafka.events.mail.model.MailDeletionSide;
import java.time.Instant;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;

class DeleteMailCommandTest {

    private static final MailRef MAIL = new MailRef(10L, Instant.parse("2026-08-26T12:00:00Z"));

    @Test
    void constructor_shouldReject_whenRequiredFieldMissing() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new DeleteMailCommand(0L, MAIL, MailDeletionSide.SENDER, TestInitiators.USER));
        assertThrows(
                NullPointerException.class,
                () -> new DeleteMailCommand(1L, null, MailDeletionSide.SENDER, TestInitiators.USER));
        assertThrows(NullPointerException.class, () -> new DeleteMailCommand(1L, MAIL, null, TestInitiators.USER));
        assertThrows(NullPointerException.class, () -> new DeleteMailCommand(1L, MAIL, MailDeletionSide.SENDER, null));
    }

    @Test
    void ownerScoped_shouldHoldWithoutOwnerVerifiedOnTheWire() {
        DeleteMailCommand original = new DeleteMailCommand(1L, MAIL, MailDeletionSide.RECEIVER, TestInitiators.USER);

        String json = GSON.toJson(original);

        assertTrue(original.ownerScoped());
        assertFalse(original.isOwnerVerified());
        assertEquals(
                "{\"characterId\":1,\"mail\":{\"mailId\":10,\"expiresAt\":\"2026-08-26T12:00:00Z\"},\"side\":\"RECEIVER\",\"initiator\":"
                        + TestInitiators.USER_JSON + "}",
                json);
        assertEquals(original, GSON.fromJson(json, DeleteMailCommand.class));
        assertEquals(original, original.toBuilder().build());
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(DeleteMailCommand.class).verify();
    }
}
