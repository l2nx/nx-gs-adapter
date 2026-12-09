package app.l2nx.gs.adapter.api.kafka.events.npc;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.domain.npc.NpcRespawnRule;
import app.l2nx.gs.adapter.api.kafka.events.npc.model.NpcRespawnEntry;
import app.l2nx.gs.adapter.api.kafka.events.npc.model.NpcRespawnStatus;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class NpcRespawnSnapshotEventTest {

    private static final UUID EVENT_ID = UUID.fromString("018f5fa3-1e3d-7000-8000-000000000000");
    private static final Instant WINDOW_START = Instant.parse("2026-12-10T18:00:00Z");
    private static final Instant NEXT_RESPAWN = Instant.parse("2026-12-10T18:17:42Z");
    private static final NpcRespawnRule DELAY_WITH_WINDOW = NpcRespawnRule.builder()
            .delay(Duration.ofHours(24))
            .window(Duration.ofMinutes(30))
            .build();
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    Instant.class, (JsonSerializer<Instant>) (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(
                    Instant.class, (JsonDeserializer<Instant>) (json, type, ctx) -> Instant.parse(json.getAsString()))
            .registerTypeAdapter(
                    Duration.class, (JsonSerializer<Duration>) (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(Duration.class, (JsonDeserializer<Duration>)
                    (json, type, ctx) -> Duration.parse(json.getAsString()))
            .create();

    private static NpcRespawnEntry.Builder dead() {
        return NpcRespawnEntry.builder()
                .npcTemplateId(25_001)
                .status(NpcRespawnStatus.DEAD)
                .respawn(DELAY_WITH_WINDOW)
                .nextRespawnAt(NEXT_RESPAWN)
                .windowStartAt(WINDOW_START);
    }

    private static NpcRespawnSnapshotEvent.Builder event() {
        return NpcRespawnSnapshotEvent.builder()
                .eventId(EVENT_ID)
                .npcs(Arrays.asList(
                        dead().build(),
                        NpcRespawnEntry.builder()
                                .npcTemplateId(29_028)
                                .status(NpcRespawnStatus.IN_COMBAT)
                                .build()));
    }

    @Test
    void builder_shouldMapEachFieldToConstructorPosition() {
        NpcRespawnSnapshotEvent actual = event().build();
        NpcRespawnEntry entry = actual.getNpcs().get(0);

        assertEquals(EVENT_ID, actual.getEventId());
        assertEquals(2, actual.getNpcs().size());
        assertEquals(25_001, entry.getNpcTemplateId());
        assertEquals(NpcRespawnStatus.DEAD, entry.getStatus());
        assertEquals(DELAY_WITH_WINDOW, entry.getRespawn());
        assertEquals(NEXT_RESPAWN, entry.getNextRespawnAt());
        assertEquals(WINDOW_START, entry.getWindowStartAt());
        assertEquals(actual, actual.toBuilder().build());
        assertEquals(entry, entry.toBuilder().build());
    }

    @Test
    void gson_shouldRoundtripAllFields() {
        NpcRespawnSnapshotEvent expected = event().build();

        String json = GSON.toJson(expected);

        assertTrue(json.contains("\"status\":\"IN_COMBAT\""), json);
        assertTrue(json.contains("\"respawn\":{\"delay\":\"PT24H\",\"window\":\"PT30M\"}"), json);
        assertEquals(expected, GSON.fromJson(json, NpcRespawnSnapshotEvent.class));
    }

    @Test
    void build_shouldCopyTheNpcsUnmodifiable_andKeepAnEmptySnapshot() {
        List<NpcRespawnEntry> npcs = new ArrayList<NpcRespawnEntry>();
        npcs.add(dead().build());
        NpcRespawnSnapshotEvent actual = event().npcs(npcs).build();

        npcs.add(dead().npcTemplateId(25_002).build());

        assertEquals(1, actual.getNpcs().size());
        assertThrows(UnsupportedOperationException.class, () -> actual.getNpcs().clear());
        assertTrue(event().npcs(Collections.<NpcRespawnEntry>emptyList())
                .build()
                .getNpcs()
                .isEmpty());
    }

    static Stream<Arguments> invalidSnapshots() {
        return Stream.of(
                Arguments.of("no eventId", NullPointerException.class, event().eventId(null)),
                Arguments.of("no npcs", NullPointerException.class, event().npcs(null)),
                Arguments.of(
                        "null entry",
                        NullPointerException.class,
                        event().npcs(Collections.<NpcRespawnEntry>singletonList(null))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidSnapshots")
    void build_shouldReject_whenTheSnapshotIsInvalid(
            String name, Class<? extends Throwable> expected, NpcRespawnSnapshotEvent.Builder builder) {
        assertThrows(expected, builder::build);
    }

    static Stream<Arguments> invalidEntries() {
        return Stream.of(
                Arguments.of("zero npcTemplateId", IllegalArgumentException.class, dead().npcTemplateId(0)),
                Arguments.of("negative npcTemplateId", IllegalArgumentException.class, dead().npcTemplateId(-1)),
                Arguments.of("no status", NullPointerException.class, dead().status(null)),
                Arguments.of("windowStartAt without a rule", IllegalArgumentException.class, dead().respawn(null)),
                Arguments.of(
                        "respawn times while ALIVE", IllegalArgumentException.class, dead().status(NpcRespawnStatus.ALIVE)),
                Arguments.of(
                        "nextRespawnAt while IN_COMBAT",
                        IllegalArgumentException.class,
                        dead().status(NpcRespawnStatus.IN_COMBAT).windowStartAt(null)),
                Arguments.of(
                        "windowStartAt with a rule without a window",
                        IllegalArgumentException.class,
                        dead().respawn(NpcRespawnRule.builder()
                                .delay(Duration.ofHours(24))
                                .build())));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidEntries")
    void entry_shouldReject_whenAFieldIsInvalid(
            String name, Class<? extends Throwable> expected, NpcRespawnEntry.Builder builder) {
        assertThrows(expected, builder::build);
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(NpcRespawnSnapshotEvent.class)
                .withNonnullFields("eventId", "npcs")
                .verify();
        EqualsVerifier.forClass(NpcRespawnEntry.class)
                .withNonnullFields("status")
                .verify();
    }
}
