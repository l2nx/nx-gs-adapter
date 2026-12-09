package app.l2nx.gs.adapter.api.domain.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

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

    private static final List<ActivityType> PRECEDENCE = Arrays.asList(
            ActivityType.OFFLINE_TRADE,
            ActivityType.OFFLINE_FISHING,
            ActivityType.OFFLINE_AUTO_HUNT,
            ActivityType.AUTO_HUNT,
            ActivityType.FISHING,
            ActivityType.TRADE,
            ActivityType.AUTO_MACRO);

    static Stream<Arguments> rankedPairs() {
        List<Arguments> pairs = new ArrayList<Arguments>();
        for (int higher = 0; higher < PRECEDENCE.size(); higher++) {
            for (int lower = higher + 1; lower < PRECEDENCE.size(); lower++) {
                pairs.add(Arguments.of(PRECEDENCE.get(higher), PRECEDENCE.get(lower)));
            }
        }
        return pairs.stream();
    }

    @Nested
    class PrimaryOf {

        @Test
        void precedence_shouldRankEveryActivity() {
            assertEquals(EnumSet.allOf(ActivityType.class), EnumSet.copyOf(PRECEDENCE));
        }

        @ParameterizedTest(name = "{0} over {1}")
        @MethodSource("app.l2nx.gs.adapter.api.domain.character.ActivityTypeTest#rankedPairs")
        void primaryOf_shouldPickTheHigherActivity_whenTwoRun(ActivityType higher, ActivityType lower) {
            assertEquals(higher, ActivityType.primaryOf(Arrays.asList(lower, higher)));
        }

        @Test
        void primaryOf_shouldReturnNull_whenNoActivityRuns() {
            assertNull(ActivityType.primaryOf(Collections.<ActivityType>emptySet()));
        }
    }
}
