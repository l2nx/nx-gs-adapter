package app.l2nx.gs.adapter.api.domain.residence;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ResidenceSiegeTest {

    private static final String SCHEDULE = "DTSTART:20261213T180000Z\nRRULE:FREQ=WEEKLY;INTERVAL=2";

    @Test
    void builder_shouldMapEachFieldToConstructorPosition() {
        ResidenceSiege siege = ResidenceSiege.builder()
                .schedule(SCHEDULE)
                .startsAt(Instant.parse("2026-12-13T18:00:00Z"))
                .registrationEndsAt(Instant.parse("2026-12-12T18:00:00Z"))
                .endsAt(Instant.parse("2026-12-13T20:00:00Z"))
                .build();

        assertEquals(SCHEDULE, siege.getSchedule());
        assertEquals(Instant.parse("2026-12-13T18:00:00Z"), siege.getStartsAt());
        assertEquals(Instant.parse("2026-12-12T18:00:00Z"), siege.getRegistrationEndsAt());
        assertEquals(Instant.parse("2026-12-13T20:00:00Z"), siege.getEndsAt());
        assertEquals(siege, siege.toBuilder().build());
    }

    @ParameterizedTest(name = "[{0}]")
    @ValueSource(strings = {"", "  "})
    void schedule_shouldBeNull_whenBlank(String schedule) {
        ResidenceSiege siege = ResidenceSiege.builder()
                .schedule(schedule)
                .startsAt(Instant.parse("2026-12-13T18:00:00Z"))
                .build();

        assertNull(siege.getSchedule());
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(ResidenceSiege.class).verify();
    }
}
