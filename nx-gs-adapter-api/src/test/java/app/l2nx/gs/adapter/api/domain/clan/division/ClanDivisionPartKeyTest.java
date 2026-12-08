package app.l2nx.gs.adapter.api.domain.clan.division;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.kafka.events.clan.division.model.ClanDivisionPart;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.util.Arrays;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ClanDivisionPartKeyTest {

    private static final Gson GSON = new Gson();

    static Stream<Arguments> invalidKeys() {
        return Stream.of(
                Arguments.of("siege with npc", ClanDivisionPartType.SIEGE, 25696),
                Arguments.of("zero npc", ClanDivisionPartType.EPIC_BOSS, 0),
                Arguments.of("negative npc", ClanDivisionPartType.RAID_BOSS, -1));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidKeys")
    void build_shouldReject_whenNpcIdDoesNotFitType(String name, ClanDivisionPartType type, Integer npcId) {
        ClanDivisionPartKey.Builder builder =
                ClanDivisionPartKey.builder().type(type).npcId(npcId);

        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @Test
    void build_shouldThrowNpe_whenTypeIsNull() {
        ClanDivisionPartKey.Builder builder = ClanDivisionPartKey.builder().npcId(25696);

        assertThrows(NullPointerException.class, builder::build);
    }

    @Test
    void build_shouldAcceptABossListWithoutNpcId() {
        ClanDivisionPartKey actual = ClanDivisionPartKey.builder()
                .type(ClanDivisionPartType.EPIC_BOSS)
                .build();

        assertEquals(ClanDivisionPartType.EPIC_BOSS, actual.getType());
        assertNull(actual.getNpcId());
        assertEquals(actual, actual.toBuilder().build());
    }

    @Test
    void gson_shouldWriteThePartJsonWithoutItsLists() {
        ClanDivisionPart part = new ClanDivisionPart(ClanDivisionPartType.RAID_BOSS, 25696, null, null);
        JsonObject expected = GSON.toJsonTree(part).getAsJsonObject();
        expected.remove("castleIds");
        expected.remove("npcIds");

        JsonObject actual = GSON.toJsonTree(part.key()).getAsJsonObject();

        assertEquals(expected, actual);
        assertEquals(part.key(), GSON.fromJson(actual, ClanDivisionPartKey.class));
        assertEquals(
                Arrays.asList("type", "npcId"), Arrays.asList(actual.keySet().toArray(new String[0])));
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(ClanDivisionPartKey.class)
                .withNonnullFields("type")
                .verify();
    }
}
