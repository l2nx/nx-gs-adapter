package app.l2nx.gs.adapter.api.domain.clan;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ClanSubunitTypeTest {

    @Test
    void values_shouldNameTheEightSubunitsOfBothLines() {
        Set<String> expected = new HashSet<String>(Arrays.asList(
                "MAIN",
                "ACADEMY",
                "ROYAL_GUARD_1",
                "ROYAL_GUARD_2",
                "ORDER_OF_KNIGHTS_1",
                "ORDER_OF_KNIGHTS_2",
                "ORDER_OF_KNIGHTS_3",
                "ORDER_OF_KNIGHTS_4"));
        Set<String> actual = new HashSet<String>();
        for (ClanSubunitType type : ClanSubunitType.values()) {
            actual.add(type.name());
        }

        assertEquals(expected, actual);
    }
}
