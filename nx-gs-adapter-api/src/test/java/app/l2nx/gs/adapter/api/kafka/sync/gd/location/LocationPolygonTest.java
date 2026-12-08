package app.l2nx.gs.adapter.api.kafka.sync.gd.location;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Collections;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class LocationPolygonTest {

    private static int[] triangle() {
        return new int[] {0, 0, 100, 0, 100, 100, 0, 0};
    }

    private static int[] hole() {
        return new int[] {10, 5, 90, 5, 90, 85, 10, 5};
    }

    static Stream<Arguments> invalidRings() {
        return Stream.of(
                Arguments.of("odd length", new int[] {0, 0, 100, 0, 100, 100, 0, 0, 7}),
                Arguments.of("three points", new int[] {0, 0, 100, 0, 0, 0}),
                Arguments.of("not closed", new int[] {0, 0, 100, 0, 100, 100, 0, 100}));
    }

    @Nested
    class Construct {

        @ParameterizedTest(name = "{0}")
        @MethodSource("app.l2nx.gs.adapter.api.kafka.sync.gd.location.LocationPolygonTest#invalidRings")
        void constructor_shouldReject_whenShellIsNoClosedRing(String name, int[] ring) {
            assertThrows(
                    IllegalArgumentException.class, () -> new LocationPolygon(ring, Collections.<int[]>emptyList()));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("app.l2nx.gs.adapter.api.kafka.sync.gd.location.LocationPolygonTest#invalidRings")
        void constructor_shouldReject_whenHoleIsNoClosedRing(String name, int[] ring) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> new LocationPolygon(triangle(), Collections.singletonList(ring)));
        }

        @Test
        void constructor_shouldReject_whenShellIsNull() {
            assertThrows(NullPointerException.class, () -> new LocationPolygon(null, Collections.<int[]>emptyList()));
        }

        @Test
        void constructor_shouldReject_whenHolesIsNull() {
            assertThrows(NullPointerException.class, () -> new LocationPolygon(triangle(), null));
        }
    }

    @Nested
    class Rings {

        @Test
        void getShell_shouldKeepItsValues_whenTheCallerChangesTheArrays() {
            int[] shell = triangle();
            int[] hole = hole();
            LocationPolygon polygon = new LocationPolygon(shell, Collections.singletonList(hole));

            shell[2] = 7;
            hole[2] = 7;
            polygon.getShell()[2] = 7;
            polygon.getHoles().get(0)[2] = 7;

            assertArrayEquals(triangle(), polygon.getShell());
            assertArrayEquals(hole(), polygon.getHoles().get(0));
        }

        @Test
        void equals_shouldCompareRingsByContent() {
            LocationPolygon expected = LocationPolygon.builder()
                    .shell(triangle())
                    .holes(Collections.singletonList(hole()))
                    .build();

            LocationPolygon actual = expected.toBuilder().build();

            assertEquals(expected, actual);
            assertEquals(expected.hashCode(), actual.hashCode());
            assertEquals(expected, new LocationPolygon(triangle(), Collections.singletonList(hole())));
        }
    }
}
