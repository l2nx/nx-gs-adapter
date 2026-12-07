package app.l2nx.gs.adapter.api.kafka.events.fortress;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.domain.residence.ResidenceSiege;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FortressSnapshotEventTest {

    private static final UUID EVENT_ID = UUID.fromString("018f5fa3-1e3d-7000-8000-000000000000");

    private static FortressSnapshotEntry shanty() {
        return FortressSnapshotEntry.builder()
                .fortressId(101)
                .name("Shanty Fortress")
                .ownerClanId(268476304L)
                .ownedSince(Instant.parse("2026-12-01T20:00:00Z"))
                .siege(ResidenceSiege.builder()
                        .startsAt(Instant.parse("2026-12-07T21:00:00Z"))
                        .build())
                .build();
    }

    @Test
    void builder_shouldMapEachFieldToConstructorPosition() {
        FortressSnapshotEntry entry = shanty();
        FortressSnapshotEvent event = FortressSnapshotEvent.builder()
                .eventId(EVENT_ID)
                .complete(true)
                .fortresses(Collections.singletonList(entry))
                .metadata(Collections.singletonMap("k", "v"))
                .build();

        assertEquals(EVENT_ID, event.getEventId());
        assertTrue(event.isComplete());
        assertEquals(Collections.singletonMap("k", "v"), event.getMetadata());
        assertEquals(101, event.getFortresses().get(0).getFortressId());
        assertEquals("Shanty Fortress", entry.getName());
        assertEquals(Long.valueOf(268476304L), entry.getOwnerClanId());
        assertEquals(Instant.parse("2026-12-01T20:00:00Z"), entry.getOwnedSince());
        assertNull(entry.getSiege().getSchedule());
        assertEquals(event, event.toBuilder().build());
        assertEquals(entry, entry.toBuilder().build());
    }

    @Test
    void getFortresses_shouldBeAnUnmodifiableCopy_andEmptyWhenOmitted() {
        List<FortressSnapshotEntry> source = new ArrayList<FortressSnapshotEntry>();
        source.add(shanty());
        FortressSnapshotEvent event = FortressSnapshotEvent.builder()
                .eventId(EVENT_ID)
                .fortresses(source)
                .build();

        source.add(shanty());

        assertEquals(1, event.getFortresses().size());
        assertThrows(
                UnsupportedOperationException.class, () -> event.getFortresses().clear());
        assertTrue(FortressSnapshotEvent.builder()
                .eventId(EVENT_ID)
                .build()
                .getFortresses()
                .isEmpty());
    }

    @Test
    void build_shouldThrowNpe_whenEventIdIsNull() {
        FortressSnapshotEvent.Builder b = FortressSnapshotEvent.builder();

        assertThrows(NullPointerException.class, b::build);
    }

    @ParameterizedTest(name = "[{0}]")
    @ValueSource(strings = {"", "  "})
    void name_shouldBeNull_whenBlank(String name) {
        FortressSnapshotEntry entry =
                FortressSnapshotEntry.builder().fortressId(101).name(name).build();

        assertNull(entry.getName());
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(FortressSnapshotEvent.class)
                .withNonnullFields("eventId", "fortresses")
                .verify();
        EqualsVerifier.forClass(FortressSnapshotEntry.class).verify();
    }
}
