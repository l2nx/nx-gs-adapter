package app.l2nx.gs.adapter.api.kafka.commands.character.autohunt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import app.l2nx.gs.adapter.api.kafka.commands.character.autohunt.model.AutoHuntRefusalReason;
import app.l2nx.gs.adapter.api.kafka.sync.db.character.AutoHuntDbDto;
import app.l2nx.gs.adapter.api.kafka.sync.db.character.AutoHuntDbDtoTest;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;

class AutoHuntCommandsTest {

    private static final Instant DEADLINE = Instant.parse("2026-12-09T12:00:00Z");
    private static final UUID KEY = UUID.fromString("0193a5f1-1111-7000-8000-000000000001");
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    Instant.class, (JsonSerializer<Instant>) (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(
                    Instant.class, (JsonDeserializer<Instant>) (json, type, ctx) -> Instant.parse(json.getAsString()))
            .create();

    private static AutoHuntDbDto state(boolean active) {
        return AutoHuntDbDto.builder()
                .characterId(268_481_234L)
                .active(active)
                .settings(AutoHuntDbDtoTest.core().build())
                .build();
    }

    @Test
    void start_shouldRoundtripThroughGson_andDefaultToNotOwnerVerified() {
        StartAutoHuntCommand expected = StartAutoHuntCommand.builder()
                .characterId(268_481_234L)
                .deadline(DEADLINE)
                .idempotencyKey(KEY)
                .initiator(TestInitiators.USER)
                .build();

        assertFalse(expected.isOwnerVerified());
        assertEquals(expected, expected.toBuilder().build());
        assertEquals(expected, GSON.fromJson(GSON.toJson(expected), StartAutoHuntCommand.class));
    }

    @Test
    void update_shouldRoundtripTheSettingsThroughGson() {
        UpdateAutoHuntSettingsCommand expected = UpdateAutoHuntSettingsCommand.builder()
                .characterId(1L)
                .settings(AutoHuntDbDtoTest.core().zoneLock(true).build())
                .deadline(DEADLINE)
                .idempotencyKey(KEY)
                .initiator(TestInitiators.USER)
                .build();

        assertEquals(expected, expected.toBuilder().build());
        assertEquals(expected, GSON.fromJson(GSON.toJson(expected), UpdateAutoHuntSettingsCommand.class));
    }

    @Test
    void update_shouldReject_whenSettingsAreMissing() {
        assertThrows(
                NullPointerException.class,
                () -> UpdateAutoHuntSettingsCommand.builder()
                        .characterId(1L)
                        .deadline(DEADLINE)
                        .idempotencyKey(KEY)
                        .initiator(TestInitiators.USER)
                        .build());
    }

    @Test
    void results_shouldRoundtripThroughGson_andRequireTheState() {
        AutoHuntResult started = new AutoHuntResult(state(true));
        StopAutoHuntResult notRunning = new StopAutoHuntResult(state(false), false);

        assertEquals(started, GSON.fromJson(GSON.toJson(started), AutoHuntResult.class));
        assertEquals(notRunning, GSON.fromJson(GSON.toJson(notRunning), StopAutoHuntResult.class));
        assertFalse(notRunning.isStopped());
        assertThrows(NullPointerException.class, () -> new AutoHuntResult(null));
        assertThrows(NullPointerException.class, () -> new StopAutoHuntResult(null, true));
    }

    @Test
    void reasons_shouldMatchTheContractedSet() {
        Set<String> expected = new HashSet<String>(Arrays.asList(
                "NO_HEADLESS_SESSION",
                "CHARACTER_DEAD",
                "SETTING_UNSUPPORTED",
                "SETTING_OUT_OF_RANGE",
                "REFUSED_BY_GAME"));
        Set<String> actual = new HashSet<String>();
        for (AutoHuntRefusalReason reason : AutoHuntRefusalReason.values()) {
            actual.add(reason.name());
        }

        assertEquals(expected, actual);
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(StartAutoHuntCommand.class).verify();
        EqualsVerifier.forClass(StopAutoHuntCommand.class).verify();
        EqualsVerifier.forClass(UpdateAutoHuntSettingsCommand.class).verify();
        EqualsVerifier.forClass(AutoHuntResult.class).verify();
        EqualsVerifier.forClass(StopAutoHuntResult.class).verify();
    }
}
