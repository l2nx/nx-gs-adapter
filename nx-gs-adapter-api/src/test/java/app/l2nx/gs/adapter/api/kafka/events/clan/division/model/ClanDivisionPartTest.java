package app.l2nx.gs.adapter.api.kafka.events.clan.division.model;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.domain.clan.division.ClanDivisionPartKey;
import app.l2nx.gs.adapter.api.domain.clan.division.ClanDivisionPartType;
import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ClanDivisionPartTest {

    private static final Gson GSON = new Gson();

    private static ClanDivisionPart.Builder siege() {
        return ClanDivisionPart.builder().type(ClanDivisionPartType.SIEGE).castleIds(Arrays.asList(3, 7));
    }

    private static ClanDivisionPart.Builder sharedEpics() {
        return ClanDivisionPart.builder().type(ClanDivisionPartType.EPIC_BOSS).npcIds(Arrays.asList(29001, 29006));
    }

    private static ClanDivisionPart.Builder raidBoss() {
        return ClanDivisionPart.builder().type(ClanDivisionPartType.RAID_BOSS).npcId(25696);
    }

    static Stream<Arguments> invalidLists() {
        return Stream.of(
                Arguments.of("castles on a shared boss list", sharedEpics().castleIds(Arrays.asList(3))),
                Arguments.of("castles on a per-boss part", raidBoss().castleIds(Arrays.asList(3))),
                Arguments.of("bosses on a siege", siege().npcIds(Arrays.asList(29001))),
                Arguments.of("bosses on a per-boss part", raidBoss().npcIds(Arrays.asList(25697))),
                Arguments.of("zero castle", siege().castleIds(Arrays.asList(3, 0))),
                Arguments.of("negative boss", sharedEpics().npcIds(Arrays.asList(-1))),
                Arguments.of("null castle", siege().castleIds(Arrays.asList(3, null))),
                Arguments.of("null boss", sharedEpics().npcIds(Arrays.asList(29001, null))),
                Arguments.of("repeated castle", siege().castleIds(Arrays.asList(3, 7, 3))),
                Arguments.of("repeated boss", sharedEpics().npcIds(Arrays.asList(29001, 29001))));
    }

    @Nested
    class Build {

        @Test
        void build_shouldMapEachFieldToConstructorPosition() {
            ClanDivisionPart actual = siege().build();
            ClanDivisionPart shared = sharedEpics().build();

            assertEquals(ClanDivisionPartType.SIEGE, actual.getType());
            assertNull(actual.getNpcId());
            assertEquals(Arrays.asList(3, 7), actual.getCastleIds());
            assertEquals(Collections.<Integer>emptyList(), actual.getNpcIds());
            assertEquals(Arrays.asList(29001, 29006), shared.getNpcIds());
            assertEquals(Collections.<Integer>emptyList(), shared.getCastleIds());
            assertEquals(25696, raidBoss().build().getNpcId());
            assertEquals(actual, actual.toBuilder().build());
            assertEquals(shared, shared.toBuilder().build());
        }

        @Test
        void build_shouldReject_whenTheKeyIsInvalid() {
            ClanDivisionPart.Builder builder = siege().npcId(25696);

            assertThrows(IllegalArgumentException.class, builder::build);
        }

        @Test
        void build_shouldThrowNpe_whenTypeIsNull() {
            ClanDivisionPart.Builder builder = siege().type(null);

            assertThrows(NullPointerException.class, builder::build);
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("app.l2nx.gs.adapter.api.kafka.events.clan.division.model.ClanDivisionPartTest#invalidLists")
        void build_shouldReject_whenAListDoesNotFitThePart(String name, ClanDivisionPart.Builder builder) {
            assertThrows(IllegalArgumentException.class, builder::build);
        }
    }

    @Nested
    class Lists {

        @Test
        void lists_shouldBeEmpty_whenNullOrEmpty() {
            ClanDivisionPart actual = siege().castleIds(null)
                    .npcIds(Collections.<Integer>emptyList())
                    .build();

            assertEquals(Collections.<Integer>emptyList(), actual.getCastleIds());
            assertEquals(Collections.<Integer>emptyList(), actual.getNpcIds());
        }

        @Test
        void lists_shouldBeUnmodifiableCopies() {
            List<Integer> castleIds = new ArrayList<Integer>(Arrays.asList(3, 7));
            List<Integer> npcIds = new ArrayList<Integer>(Arrays.asList(29001));
            ClanDivisionPart siege = siege().castleIds(castleIds).build();
            ClanDivisionPart shared = sharedEpics().npcIds(npcIds).build();

            castleIds.add(9);
            npcIds.add(29006);

            assertEquals(Arrays.asList(3, 7), siege.getCastleIds());
            assertEquals(Arrays.asList(29001), shared.getNpcIds());
            assertThrows(
                    UnsupportedOperationException.class,
                    () -> siege.getCastleIds().clear());
            assertThrows(
                    UnsupportedOperationException.class,
                    () -> shared.getNpcIds().clear());
        }
    }

    @Nested
    class Key {

        @Test
        void key_shouldBeTheTypeAndNpcId() {
            assertEquals(
                    new ClanDivisionPartKey(ClanDivisionPartType.SIEGE, null),
                    siege().build().key());
            assertEquals(
                    new ClanDivisionPartKey(ClanDivisionPartType.RAID_BOSS, 25696),
                    raidBoss().build().key());
        }
    }

    @Test
    void gson_shouldRoundtripAllFields() {
        ClanDivisionPart siege = siege().build();
        ClanDivisionPart shared = sharedEpics().build();

        assertEquals(siege, GSON.fromJson(GSON.toJson(siege), ClanDivisionPart.class));
        assertEquals(shared, GSON.fromJson(GSON.toJson(shared), ClanDivisionPart.class));
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(ClanDivisionPart.class)
                .withNonnullFields("type", "castleIds", "npcIds")
                .verify();
    }
}
