package app.l2nx.gs.adapter.api.kafka.commands.mail;

import static org.junit.jupiter.api.Assertions.assertEquals;

import app.l2nx.gs.adapter.api.kafka.commands.mail.model.MailRefusalReason;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class MailRefusalTest {

    @Test
    void reasons_shouldMatchTheContractedSet() {
        Set<String> expected = new HashSet<String>(Arrays.asList(
                "MAIL_NOT_FOUND",
                "RECEIVER_NOT_FOUND",
                "CHARACTER_BANNED",
                "CHARACTER_JAILED",
                "ITEM_LOCKED",
                "TRANSACTIONS_FORBIDDEN",
                "RECEIVER_BLOCKED_SENDER",
                "RECEIVER_GM_ONLY",
                "SELF_SEND",
                "COD_REQUIRES_ITEMS",
                "TOO_MANY_ATTACHMENTS",
                "TEXT_TOO_LONG",
                "ITEM_NOT_MAILABLE",
                "NO_ATTACHMENTS",
                "MAIL_ALREADY_ACCEPTED",
                "MAIL_HAS_ATTACHMENTS",
                "MAIL_NOT_RETURNABLE",
                "COD_CHANGED",
                "MAILBOX_FULL",
                "NOT_ENOUGH_ADENA",
                "ADENA_OVERFLOW",
                "INVENTORY_FULL",
                "INSUFFICIENT_FEE",
                "GAME_FEE_REQUIRED",
                "NOT_IN_PEACE_ZONE",
                "LEVEL_TOO_LOW",
                "STORE_OPEN",
                "TRADE_OPEN",
                "ACTIONS_DISABLED",
                "CHARACTER_BUSY",
                "RECEIVE_FORBIDDEN",
                "MAIL_DISABLED",
                "FEATURE_DISABLED",
                "MAIL_SEND_TOO_SOON",
                "OUTCOME_UNKNOWN"));

        Set<String> actual =
                Arrays.stream(MailRefusalReason.values()).map(Enum::name).collect(Collectors.toSet());

        assertEquals(expected, actual);
    }

    @Test
    void extensionKeys_shouldBeTheWireNames() {
        assertEquals("reason", MailRefusal.REASON);
        assertEquals("itemId", MailRefusal.ITEM_ID);
        assertEquals("side", MailRefusal.SIDE);
        assertEquals("requiredAdena", MailRefusal.REQUIRED_ADENA);
        assertEquals("availableAdena", MailRefusal.AVAILABLE_ADENA);
        assertEquals("requiredSlots", MailRefusal.REQUIRED_SLOTS);
        assertEquals("freeSlots", MailRefusal.FREE_SLOTS);
        assertEquals("gameFee", MailRefusal.GAME_FEE);
        assertEquals("appFee", MailRefusal.APP_FEE);
        assertEquals("codAdena", MailRefusal.COD_ADENA);
    }
}
