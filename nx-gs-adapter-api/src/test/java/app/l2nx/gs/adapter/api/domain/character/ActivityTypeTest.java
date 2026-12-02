package app.l2nx.gs.adapter.api.domain.character;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ActivityTypeTest {

    @Test
    void values_shouldBeTheTradeAndAutoHuntCanon() {
        Set<String> expected = new HashSet<String>(Arrays.asList(
                "FISHING",
                "OFFLINE_FISHING",
                "TRADE",
                "OFFLINE_TRADE",
                "AUTO_HUNT",
                "OFFLINE_AUTO_HUNT",
                "AUTO_MACRO"));
        Set<String> actual = new HashSet<String>();
        for (ActivityType type : ActivityType.values()) {
            actual.add(type.name());
        }

        assertEquals(expected, actual);
    }
}
