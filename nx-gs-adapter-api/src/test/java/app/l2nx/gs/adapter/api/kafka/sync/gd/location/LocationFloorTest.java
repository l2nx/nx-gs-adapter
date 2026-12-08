package app.l2nx.gs.adapter.api.kafka.sync.gd.location;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LocationFloorTest {

    @ParameterizedTest(name = "number={0}, count={1}")
    @CsvSource({"0, 3", "4, 3", "-1, 3"})
    void constructor_shouldReject_whenNumberIsOutsideOneToCount(int number, int count) {
        assertThrows(IllegalArgumentException.class, () -> new LocationFloor(number, count));
    }

    @Test
    void constructor_shouldAccept_whenTheFloorIsTheOnlyOne() {
        new LocationFloor(1, 1);
    }
}
