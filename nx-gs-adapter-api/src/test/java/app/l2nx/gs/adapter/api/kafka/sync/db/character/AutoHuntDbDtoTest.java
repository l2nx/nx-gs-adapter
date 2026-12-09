package app.l2nx.gs.adapter.api.kafka.sync.db.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import app.l2nx.gs.adapter.api.kafka.sync.db.character.model.AutoHuntAoeMode;
import app.l2nx.gs.adapter.api.kafka.sync.db.character.model.AutoHuntRangePreset;
import app.l2nx.gs.adapter.api.kafka.sync.db.character.model.AutoHuntSettings;
import app.l2nx.gs.adapter.api.kafka.sync.db.character.model.AutoHuntTargetMode;
import app.l2nx.gs.adapter.api.kafka.sync.db.character.model.AutoHuntZoneCenter;
import com.google.gson.Gson;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;

public class AutoHuntDbDtoTest {

    private static final Gson GSON = new Gson();

    public static AutoHuntSettings.Builder core() {
        return AutoHuntSettings.builder()
                .targetMode(AutoHuntTargetMode.MONSTER)
                .rangePreset(AutoHuntRangePreset.SHORT)
                .respectfulHunting(true);
    }

    private static AutoHuntSettings everyConcept() {
        return core().shortRangeRadius(600)
                .longRangeRadius(1200)
                .retaliatePvp(true)
                .retaliatePve(false)
                .zoneLock(true)
                .bossMode(false)
                .assistPartyLeader(true)
                .macroSimulation(false)
                .zoneCentering(true)
                .stayInPlace(false)
                .aoeMode(AutoHuntAoeMode.SKILL_RADIUS)
                .aoeTargetLimit(3)
                .selfSkills(true)
                .singleDash(false)
                .buffWhileWalking(true)
                .stopOnMove(false)
                .townMode(true)
                .offlineOnDisconnect(true)
                .build();
    }

    @Test
    void gson_shouldRoundtripEveryField() {
        AutoHuntDbDto expected = AutoHuntDbDto.builder()
                .characterId(268_481_234L)
                .active(true)
                .settings(everyConcept())
                .zoneCenter(new AutoHuntZoneCenter(83_400, 148_600, -3_400))
                .build();

        assertEquals(expected, expected.toBuilder().build());
        assertEquals(everyConcept(), everyConcept().toBuilder().build());
        assertEquals(expected, GSON.fromJson(GSON.toJson(expected), AutoHuntDbDto.class));
        assertEquals("autohunt", AutoHuntDbDto.ENTITY_NAME);
    }

    @Test
    void gson_shouldKeepAbsentConceptsNull() {
        AutoHuntDbDto dto = AutoHuntDbDto.builder()
                .characterId(1L)
                .active(false)
                .settings(core().build())
                .build();

        AutoHuntDbDto read = GSON.fromJson(GSON.toJson(dto), AutoHuntDbDto.class);

        assertNull(read.getSettings().getBossMode());
        assertNull(read.getSettings().getAoeMode());
        assertNull(read.getSettings().getShortRangeRadius());
        assertNull(read.getZoneCenter());
    }

    @Test
    void constructor_shouldReject_whenACoreConceptIsMissing() {
        assertThrows(NullPointerException.class, () -> core().targetMode(null).build());
        assertThrows(NullPointerException.class, () -> core().rangePreset(null).build());
        assertThrows(
                NullPointerException.class,
                () -> AutoHuntDbDto.builder().characterId(1L).active(false).build());
    }

    @Test
    void constructor_shouldReject_whenARadiusOrLimitIsNotPositive() {
        assertThrows(
                IllegalArgumentException.class, () -> core().shortRangeRadius(0).build());
        assertThrows(
                IllegalArgumentException.class, () -> core().longRangeRadius(-1).build());
        assertThrows(
                IllegalArgumentException.class, () -> core().aoeTargetLimit(0).build());
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(AutoHuntDbDto.class).verify();
        EqualsVerifier.forClass(AutoHuntSettings.class).verify();
        EqualsVerifier.forClass(AutoHuntZoneCenter.class).verify();
    }
}
