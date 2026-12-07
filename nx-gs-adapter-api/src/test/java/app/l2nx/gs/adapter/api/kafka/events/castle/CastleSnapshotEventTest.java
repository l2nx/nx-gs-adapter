package app.l2nx.gs.adapter.api.kafka.events.castle;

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

class CastleSnapshotEventTest {

    private static final UUID EVENT_ID = UUID.fromString("018f5fa3-1e3d-7000-8000-000000000000");

    private static CastleSnapshotEntry aden() {
        return CastleSnapshotEntry.builder()
                .castleId(5)
                .name("Aden")
                .ownerClanId(268476304L)
                .ownedSince(Instant.parse("2026-11-29T20:00:00Z"))
                .siege(ResidenceSiege.builder()
                        .schedule("DTSTART:20261213T180000Z\nRRULE:FREQ=WEEKLY;INTERVAL=2")
                        .startsAt(Instant.parse("2026-12-13T18:00:00Z"))
                        .build())
                .build();
    }

    @Test
    void builder_shouldMapEachFieldToConstructorPosition() {
        CastleSnapshotEntry entry = aden();
        CastleSnapshotEvent event = CastleSnapshotEvent.builder()
                .eventId(EVENT_ID)
                .complete(true)
                .castles(Collections.singletonList(entry))
                .build();

        assertEquals(EVENT_ID, event.getEventId());
        assertTrue(event.isComplete());
        assertEquals(5, event.getCastles().get(0).getCastleId());
        assertEquals("Aden", entry.getName());
        assertEquals(Long.valueOf(268476304L), entry.getOwnerClanId());
        assertEquals(Instant.parse("2026-11-29T20:00:00Z"), entry.getOwnedSince());
        assertEquals(Instant.parse("2026-12-13T18:00:00Z"), entry.getSiege().getStartsAt());
        assertEquals(event, event.toBuilder().build());
        assertEquals(entry, entry.toBuilder().build());
    }

    @Test
    void complete_shouldBeFalse_whenTheSourceListsOnlyResolvedOwners() {
        CastleSnapshotEvent event =
                CastleSnapshotEvent.builder().eventId(EVENT_ID).build();

        assertFalse(event.isComplete());
        assertTrue(event.getCastles().isEmpty());
    }

    @Test
    void getCastles_shouldBeAnUnmodifiableCopyOfTheSourceList() {
        List<CastleSnapshotEntry> source = new ArrayList<CastleSnapshotEntry>();
        source.add(aden());
        CastleSnapshotEvent event =
                CastleSnapshotEvent.builder().eventId(EVENT_ID).castles(source).build();

        source.add(aden());

        assertEquals(1, event.getCastles().size());
        assertThrows(
                UnsupportedOperationException.class, () -> event.getCastles().clear());
    }

    @ParameterizedTest(name = "[{0}]")
    @ValueSource(strings = {"", "  "})
    void name_shouldBeNull_whenBlank(String name) {
        CastleSnapshotEntry entry =
                CastleSnapshotEntry.builder().castleId(5).name(name).build();

        assertNull(entry.getName());
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(CastleSnapshotEvent.class)
                .withNonnullFields("eventId", "castles")
                .verify();
        EqualsVerifier.forClass(CastleSnapshotEntry.class).verify();
    }
}
