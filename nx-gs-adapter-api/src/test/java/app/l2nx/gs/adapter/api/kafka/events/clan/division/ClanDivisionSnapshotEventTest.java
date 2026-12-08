package app.l2nx.gs.adapter.api.kafka.events.clan.division;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.localization.LocalizedText;
import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class ClanDivisionSnapshotEventTest {

    private static final UUID EVENT_ID = UUID.fromString("018f5fa3-1e3d-7000-8000-000000000000");
    private static final Gson GSON = new Gson();

    private static LocalizedText name(String en) {
        Map<String, String> values = new LinkedHashMap<String, String>();
        values.put("en", en);
        values.put("ru", en + " ru");
        return new LocalizedText(values);
    }

    private static ClanDivisionSnapshotEntry.Builder entry(String code) {
        return ClanDivisionSnapshotEntry.builder()
                .code(code)
                .name(name("Division " + code))
                .sortOrder(2)
                .clanIds(Arrays.asList(268476304L, 268476305L));
    }

    private static ClanDivisionSnapshotEvent.Builder event() {
        return ClanDivisionSnapshotEvent.builder()
                .eventId(EVENT_ID)
                .complete(true)
                .divisions(Arrays.asList(
                        entry("SIEGE_A").build(), entry("SIEGE_B").sortOrder(3).build()))
                .metadata(Collections.singletonMap("k", "v"));
    }

    @Test
    void builder_shouldMapEachFieldToConstructorPosition() {
        ClanDivisionSnapshotEvent event = event().build();
        ClanDivisionSnapshotEntry first = event.getDivisions().get(0);

        assertEquals(EVENT_ID, event.getEventId());
        assertTrue(event.isComplete());
        assertEquals(Collections.singletonMap("k", "v"), event.getMetadata());
        assertEquals(2, event.getDivisions().size());
        assertEquals("SIEGE_A", first.getCode());
        assertEquals(name("Division SIEGE_A"), first.getName());
        assertEquals(2, first.getSortOrder());
        assertEquals(Arrays.asList(268476304L, 268476305L), first.getClanIds());
        assertEquals(event, event.toBuilder().build());
        assertEquals(first, first.toBuilder().build());
    }

    @Test
    void gson_shouldRoundtripAllFields() {
        ClanDivisionSnapshotEvent expected = event().build();

        assertEquals(expected, GSON.fromJson(GSON.toJson(expected), ClanDivisionSnapshotEvent.class));
    }

    @Test
    void collections_shouldBeUnmodifiableCopies_andEmptyWhenOmitted() {
        List<ClanDivisionSnapshotEntry> divisions = new ArrayList<ClanDivisionSnapshotEntry>();
        divisions.add(entry("SIEGE_A").build());
        List<Long> clanIds = new ArrayList<Long>(Collections.singletonList(1L));
        ClanDivisionSnapshotEvent event = ClanDivisionSnapshotEvent.builder()
                .eventId(EVENT_ID)
                .divisions(divisions)
                .build();
        ClanDivisionSnapshotEntry entry = entry("SIEGE_B").clanIds(clanIds).build();

        divisions.add(entry("SIEGE_B").build());
        clanIds.add(2L);

        assertEquals(1, event.getDivisions().size());
        assertEquals(Collections.singletonList(1L), entry.getClanIds());
        assertThrows(
                UnsupportedOperationException.class, () -> event.getDivisions().clear());
        assertThrows(
                UnsupportedOperationException.class, () -> entry.getClanIds().clear());
        assertTrue(ClanDivisionSnapshotEvent.builder()
                .eventId(EVENT_ID)
                .build()
                .getDivisions()
                .isEmpty());
        assertTrue(entry("SIEGE_C").clanIds(null).build().getClanIds().isEmpty());
    }

    @Test
    void build_shouldThrowNpe_whenEventIdIsNull() {
        ClanDivisionSnapshotEvent.Builder builder = event().eventId(null);

        assertThrows(NullPointerException.class, builder::build);
    }

    @Test
    void build_shouldReject_whenACodeRepeats() {
        ClanDivisionSnapshotEvent.Builder builder = event().divisions(Arrays.asList(
                entry("SIEGE_A").build(), entry("SIEGE_A").sortOrder(5).build()));

        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @Test
    void build_shouldThrowNpe_whenNameIsNull() {
        ClanDivisionSnapshotEntry.Builder builder = entry("SIEGE_A").name(null);

        assertThrows(NullPointerException.class, builder::build);
    }

    @ParameterizedTest(name = "[{0}]")
    @ValueSource(strings = {"", " ", "siege_a", "Siege", "1ST", "_SIEGE", "SIEGE-A", "SIEGE A"})
    void build_shouldReject_whenCodeIsNotUpperSnake(String code) {
        ClanDivisionSnapshotEntry.Builder builder = entry(code);

        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @Test
    void build_shouldThrowNpe_whenCodeIsNull() {
        ClanDivisionSnapshotEntry.Builder builder = entry(null);

        assertThrows(NullPointerException.class, builder::build);
    }

    @Test
    void build_shouldAcceptAnUpperSnakeCodeWithDigits() {
        assertEquals("ZONE_2_B", entry("ZONE_2_B").build().getCode());
    }

    static Stream<Arguments> invalidClanIds() {
        return Stream.of(
                Arguments.of("duplicate", Arrays.asList(1L, 2L, 1L)), Arguments.of("null", Arrays.asList(1L, null)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidClanIds")
    void build_shouldReject_whenClanIdsAreInvalid(String name, List<Long> clanIds) {
        ClanDivisionSnapshotEntry.Builder builder = entry("SIEGE_A").clanIds(clanIds);

        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(ClanDivisionSnapshotEvent.class)
                .withNonnullFields("eventId", "divisions")
                .verify();
        EqualsVerifier.forClass(ClanDivisionSnapshotEntry.class)
                .withNonnullFields("code", "name", "clanIds")
                .verify();
    }
}
