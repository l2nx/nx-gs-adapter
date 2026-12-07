package app.l2nx.gs.adapter.api.kafka.events.clanhall;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ClanHallSnapshotEventTest {

    private static final UUID EVENT_ID = UUID.fromString("018f5fa3-1e3d-7000-8000-000000000000");

    private static ClanHallSnapshotEntry auctioned() {
        return ClanHallSnapshotEntry.builder()
                .clanHallId(36)
                .name("The Golden Chamber")
                .ownerClanId(268476304L)
                .ownedSince(Instant.parse("2026-11-20T12:00:00Z"))
                .build();
    }

    @Test
    void builder_shouldMapEachFieldToConstructorPosition() {
        ClanHallSnapshotEntry entry = auctioned();
        ClanHallSnapshotEvent event = ClanHallSnapshotEvent.builder()
                .eventId(EVENT_ID)
                .complete(true)
                .clanHalls(Collections.singletonList(entry))
                .metadata(Collections.singletonMap("k", "v"))
                .build();

        assertEquals(EVENT_ID, event.getEventId());
        assertTrue(event.isComplete());
        assertEquals(Collections.singletonMap("k", "v"), event.getMetadata());
        assertEquals(36, event.getClanHalls().get(0).getClanHallId());
        assertEquals("The Golden Chamber", entry.getName());
        assertEquals(Long.valueOf(268476304L), entry.getOwnerClanId());
        assertEquals(Instant.parse("2026-11-20T12:00:00Z"), entry.getOwnedSince());
        assertNull(entry.getSiege());
        assertEquals(event, event.toBuilder().build());
        assertEquals(entry, entry.toBuilder().build());
    }

    @Test
    void getClanHalls_shouldBeAnUnmodifiableCopy_andEmptyWhenOmitted() {
        List<ClanHallSnapshotEntry> source = new ArrayList<ClanHallSnapshotEntry>();
        source.add(auctioned());
        ClanHallSnapshotEvent event = ClanHallSnapshotEvent.builder()
                .eventId(EVENT_ID)
                .clanHalls(source)
                .build();

        source.add(auctioned());

        assertEquals(1, event.getClanHalls().size());
        assertThrows(
                UnsupportedOperationException.class, () -> event.getClanHalls().clear());
        assertTrue(ClanHallSnapshotEvent.builder()
                .eventId(EVENT_ID)
                .build()
                .getClanHalls()
                .isEmpty());
    }

    @Test
    void build_shouldThrowNpe_whenEventIdIsNull() {
        ClanHallSnapshotEvent.Builder b = ClanHallSnapshotEvent.builder();

        assertThrows(NullPointerException.class, b::build);
    }

    @ParameterizedTest(name = "[{0}]")
    @ValueSource(strings = {"", "  "})
    void name_shouldBeNull_whenBlank(String name) {
        ClanHallSnapshotEntry entry =
                ClanHallSnapshotEntry.builder().clanHallId(21).name(name).build();

        assertNull(entry.getName());
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(ClanHallSnapshotEvent.class)
                .withNonnullFields("eventId", "clanHalls")
                .verify();
        EqualsVerifier.forClass(ClanHallSnapshotEntry.class).verify();
    }
}
