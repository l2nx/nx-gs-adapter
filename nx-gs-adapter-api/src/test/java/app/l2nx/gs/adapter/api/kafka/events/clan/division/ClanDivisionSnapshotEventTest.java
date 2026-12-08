package app.l2nx.gs.adapter.api.kafka.events.clan.division;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.domain.clan.division.ClanDivisionPartKey;
import app.l2nx.gs.adapter.api.domain.clan.division.ClanDivisionPartType;
import app.l2nx.gs.adapter.api.kafka.events.clan.division.model.ClanDivisionClan;
import app.l2nx.gs.adapter.api.kafka.events.clan.division.model.ClanDivisionPart;
import app.l2nx.gs.adapter.api.kafka.events.clan.division.model.ClanDivisionSnapshotEntry;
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
    private static final ClanDivisionPart SIEGE =
            new ClanDivisionPart(ClanDivisionPartType.SIEGE, null, Arrays.asList(3, 7), null);
    private static final ClanDivisionPart EPICS =
            new ClanDivisionPart(ClanDivisionPartType.EPIC_BOSS, null, null, Arrays.asList(29001, 29006));
    private static final ClanDivisionPart BOSS_A =
            new ClanDivisionPart(ClanDivisionPartType.RAID_BOSS, 25696, null, null);
    private static final ClanDivisionPart BOSS_B =
            new ClanDivisionPart(ClanDivisionPartType.RAID_BOSS, 25698, null, null);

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
                .parts(Arrays.asList(SIEGE, EPICS, BOSS_A, BOSS_B))
                .clans(Arrays.asList(
                        new ClanDivisionClan(268476304L, null),
                        new ClanDivisionClan(268476305L, Arrays.asList(EPICS.key(), BOSS_B.key()))));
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
        ClanDivisionClan partial = first.getClans().get(1);

        assertEquals(EVENT_ID, event.getEventId());
        assertTrue(event.isComplete());
        assertEquals(Collections.singletonMap("k", "v"), event.getMetadata());
        assertEquals(2, event.getDivisions().size());
        assertEquals("SIEGE_A", first.getCode());
        assertEquals(name("Division SIEGE_A"), first.getName());
        assertEquals(2, first.getSortOrder());
        assertEquals(Arrays.asList(SIEGE, EPICS, BOSS_A, BOSS_B), first.getParts());
        assertEquals(268476304L, first.getClans().get(0).getClanId());
        assertEquals(Collections.emptyList(), first.getClans().get(0).getMissing());
        assertEquals(268476305L, partial.getClanId());
        assertEquals(Arrays.asList(EPICS.key(), BOSS_B.key()), partial.getMissing());
        assertEquals(event, event.toBuilder().build());
        assertEquals(first, first.toBuilder().build());
        assertEquals(partial, partial.toBuilder().build());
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
        List<ClanDivisionClan> clans = new ArrayList<ClanDivisionClan>();
        clans.add(new ClanDivisionClan(1L, null));
        List<ClanDivisionPartKey> missing = new ArrayList<ClanDivisionPartKey>(Collections.singletonList(SIEGE.key()));
        ClanDivisionClan partial = new ClanDivisionClan(3L, missing);
        ClanDivisionSnapshotEvent event = ClanDivisionSnapshotEvent.builder()
                .eventId(EVENT_ID)
                .divisions(divisions)
                .build();
        ClanDivisionSnapshotEntry entry = entry("SIEGE_B").clans(clans).build();

        divisions.add(entry("SIEGE_B").build());
        clans.add(new ClanDivisionClan(2L, null));
        missing.add(BOSS_A.key());

        assertEquals(1, event.getDivisions().size());
        assertEquals(1, entry.getClans().size());
        assertEquals(Collections.singletonList(SIEGE.key()), partial.getMissing());
        assertThrows(
                UnsupportedOperationException.class, () -> event.getDivisions().clear());
        assertThrows(UnsupportedOperationException.class, () -> entry.getClans().clear());
        assertThrows(UnsupportedOperationException.class, () -> entry.getParts().clear());
        assertThrows(
                UnsupportedOperationException.class, () -> partial.getMissing().clear());
        assertTrue(ClanDivisionSnapshotEvent.builder()
                .eventId(EVENT_ID)
                .build()
                .getDivisions()
                .isEmpty());
        assertTrue(entry("SIEGE_C").clans(null).build().getClans().isEmpty());
        assertTrue(new ClanDivisionClan(4L, null).getMissing().isEmpty());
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

    static Stream<Arguments> invalidEntries() {
        ClanDivisionClan member = new ClanDivisionClan(1L, null);
        ClanDivisionPart otherSiege = new ClanDivisionPart(ClanDivisionPartType.SIEGE, null, Arrays.asList(9), null);
        return Stream.of(
                Arguments.of("no parts", entry("SIEGE_A").parts(null)),
                Arguments.of("two parts with one key", entry("SIEGE_A").parts(Arrays.asList(SIEGE, otherSiege))),
                Arguments.of("null part", entry("SIEGE_A").parts(Arrays.asList(SIEGE, null))),
                Arguments.of("repeated clan", entry("SIEGE_A").clans(Arrays.asList(member, member))),
                Arguments.of("null clan", entry("SIEGE_A").clans(Arrays.asList(member, null))),
                Arguments.of(
                        "missing key outside parts",
                        entry("SIEGE_A")
                                .parts(Collections.singletonList(SIEGE))
                                .clans(Collections.singletonList(
                                        new ClanDivisionClan(2L, Collections.singletonList(BOSS_A.key()))))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidEntries")
    void build_shouldReject_whenPartsOrClansAreInvalid(String name, ClanDivisionSnapshotEntry.Builder builder) {
        assertThrows(IllegalArgumentException.class, builder::build);
    }

    static Stream<Arguments> invalidClans() {
        return Stream.of(
                Arguments.of("zero id", 0L, null),
                Arguments.of("repeated missing", 1L, Arrays.asList(SIEGE.key(), SIEGE.key())),
                Arguments.of("null missing", 1L, Arrays.asList(SIEGE.key(), null)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidClans")
    void clan_shouldReject_whenIdOrMissingAreInvalid(String name, long clanId, List<ClanDivisionPartKey> missing) {
        assertThrows(IllegalArgumentException.class, () -> new ClanDivisionClan(clanId, missing));
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(ClanDivisionSnapshotEvent.class)
                .withNonnullFields("eventId", "divisions")
                .verify();
        EqualsVerifier.forClass(ClanDivisionSnapshotEntry.class)
                .withNonnullFields("code", "name", "parts", "clans")
                .verify();
        EqualsVerifier.forClass(ClanDivisionClan.class)
                .withNonnullFields("missing")
                .verify();
    }
}
