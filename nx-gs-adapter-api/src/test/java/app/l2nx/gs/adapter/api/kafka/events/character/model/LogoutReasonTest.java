package app.l2nx.gs.adapter.api.kafka.events.character.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LogoutReasonTest {

    @Test
    void values_shouldBeOneFlatListWithoutASourcePrefix() {
        Set<String> expected = new HashSet<String>(Arrays.asList(
                "LOGOUT",
                "DISCONNECT",
                "OFFLINE",
                "SERVER_STOP",
                "BANNED",
                "KICKED",
                "STOPPED",
                "TIME_UP",
                "CLIENT_LOGIN",
                "INTERRUPTED",
                "STOPPED_BEFORE_RESTORE",
                "RESTORE_FAILED",
                "SOLD_OUT",
                "DAILY_LIMIT",
                "INVENTORY_FULL",
                "OVERWEIGHT",
                "OUT_OF_BAIT",
                "BAIT_LEVEL_MISMATCH",
                "NO_ROD"));
        Set<String> actual = new HashSet<String>();
        for (LogoutReason reason : LogoutReason.values()) {
            actual.add(reason.name());
        }

        assertEquals(expected, actual);
    }
}
