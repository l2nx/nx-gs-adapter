package app.l2nx.gs.adapter.api.kafka.sync.gd.location;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import app.l2nx.gs.adapter.api.domain.world.LocationType;
import app.l2nx.gs.adapter.api.localization.LocalizedText;
import java.util.Arrays;
import java.util.Collections;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class LocationTest {

    private static LocalizedText text(String en) {
        return new LocalizedText(Collections.singletonMap("en", en));
    }

    private static Location.Builder place() {
        return Location.builder()
                .sourceKeys(Collections.singletonList("huntingzone:42"))
                .type(LocationType.HUNTING_GROUND)
                .name(text("Dragon Valley"));
    }

    private static Location fullyPopulated() {
        return place().sourceKeys(Arrays.asList("huntingzone:42", "zonename:1337"))
                .parentSourceKey("zonename:7")
                .typeRaw("huntingzone:field")
                .levelMin(70)
                .levelMax(76)
                .marker(new LocationPoint(73_000, 118_000, -3_700))
                .floor(new LocationFloor(1, 3))
                .reflectionTemplateId(120)
                .description(text("A valley where dragons rest."))
                .areas(Collections.singletonList(new LocationArea(
                        Collections.singletonList(new LocationPolygon(
                                new int[] {0, 0, 100, 0, 100, 100, 0, 0}, Collections.<int[]>emptyList())),
                        -4000,
                        null)))
                .build();
    }

    static Stream<Arguments> invalidPlaces() {
        return Stream.of(
                Arguments.of("no source key", place().sourceKeys(Collections.<String>emptyList())),
                Arguments.of("null source key", place().sourceKeys(Arrays.asList("huntingzone:42", null))),
                Arguments.of("empty source key", place().sourceKeys(Collections.singletonList(""))),
                Arguments.of("empty parent source key", place().parentSourceKey("")),
                Arguments.of("empty raw type", place().typeRaw("")),
                Arguments.of("levelMin above levelMax", place().levelMin(77).levelMax(76)));
    }

    static Stream<Arguments> missingRequired() {
        return Stream.of(
                Arguments.of("sourceKeys", place().sourceKeys(null)),
                Arguments.of("type", place().type(null)),
                Arguments.of("name", place().name(null)),
                Arguments.of("areas", place().areas(null)));
    }

    @Nested
    class Construct {

        @ParameterizedTest(name = "{0}")
        @MethodSource("app.l2nx.gs.adapter.api.kafka.sync.gd.location.LocationTest#invalidPlaces")
        void build_shouldReject_whenTheValueIsMeaningless(String name, Location.Builder builder) {
            assertThrows(IllegalArgumentException.class, builder::build);
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("app.l2nx.gs.adapter.api.kafka.sync.gd.location.LocationTest#missingRequired")
        void build_shouldReject_whenARequiredFieldIsNull(String name, Location.Builder builder) {
            assertThrows(NullPointerException.class, builder::build);
        }

        @Test
        void build_shouldAcceptAPlaceWithAMarkerOnly() {
            Location actual = place().marker(new LocationPoint(1, 2, 3)).build();

            assertEquals(Collections.emptyList(), actual.getAreas());
        }
    }

    @Test
    void toBuilder_shouldRoundTripEveryField() {
        Location expected = fullyPopulated();

        Location actual = expected.toBuilder().build();

        assertEquals(expected, actual);
        assertEquals(expected.hashCode(), actual.hashCode());
    }
}
