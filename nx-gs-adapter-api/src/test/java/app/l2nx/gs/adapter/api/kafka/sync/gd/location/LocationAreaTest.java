package app.l2nx.gs.adapter.api.kafka.sync.gd.location;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.module.paramnames.ParameterNamesModule;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.Collections;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LocationAreaTest {

    private static LocationPolygon polygon() {
        return new LocationPolygon(
                new int[] {0, 0, 100, 0, 100, 100, 0, 0},
                Collections.singletonList(new int[] {10, 5, 90, 5, 90, 85, 10, 5}));
    }

    @Nested
    class Construct {

        @Test
        void constructor_shouldReject_whenPolygonsIsEmpty() {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> new LocationArea(Collections.<LocationPolygon>emptyList(), null, null));
        }

        @Test
        void constructor_shouldReject_whenPolygonsIsNull() {
            assertThrows(NullPointerException.class, () -> new LocationArea(null, null, null));
        }

        @ParameterizedTest(name = "zMin={0}, zMax={1}")
        @CsvSource({"-100, -100", "200, -100"})
        void constructor_shouldReject_whenTheSliceIsEmpty(int zMin, int zMax) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> new LocationArea(Collections.singletonList(polygon()), zMin, zMax));
        }
    }

    @Nested
    class Json {

        @Test
        void toJson_shouldCarryTheContractFieldNames() {
            LocationArea area = LocationArea.builder()
                    .polygons(Collections.singletonList(polygon()))
                    .zMin(-3000)
                    .zMax(-1500)
                    .build();

            JsonObject actual = new Gson().toJsonTree(area).getAsJsonObject();

            assertEquals(-3000, actual.get("zMin").getAsInt());
            assertEquals(-1500, actual.get("zMax").getAsInt());
            JsonObject polygon = actual.getAsJsonArray("polygons").get(0).getAsJsonObject();
            assertEquals(8, polygon.getAsJsonArray("shell").size());
            assertEquals(1, polygon.getAsJsonArray("holes").size());
        }

        @Test
        void readValue_shouldReadWhatGsonWrites() throws IOException {
            LocationArea expected = LocationArea.builder()
                    .polygons(Collections.singletonList(polygon()))
                    .zMin(-3000)
                    .build();

            LocationArea actual = new ObjectMapper()
                    .registerModule(new ParameterNamesModule())
                    .readValue(new Gson().toJson(expected), LocationArea.class);

            assertEquals(expected, actual);
        }
    }
}
