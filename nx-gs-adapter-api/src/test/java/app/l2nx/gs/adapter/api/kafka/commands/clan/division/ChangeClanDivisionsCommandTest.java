package app.l2nx.gs.adapter.api.kafka.commands.clan.division;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.domain.clan.division.ClanDivisionPartType;
import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import app.l2nx.gs.adapter.api.kafka.commands.clan.division.model.ClanDivisionPartRef;
import app.l2nx.gs.adapter.api.kafka.commands.clan.division.model.ClanDivisionRefusalReason;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class ChangeClanDivisionsCommandTest {

    private static final Instant DEADLINE = Instant.parse("2026-12-08T12:00:00Z");
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    Instant.class, (JsonSerializer<Instant>) (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(
                    Instant.class, (JsonDeserializer<Instant>) (json, type, ctx) -> Instant.parse(json.getAsString()))
            .create();
    private static final ClanDivisionPartRef SIEGE_A = ref("SIEGE_A", ClanDivisionPartType.SIEGE, null);
    private static final ClanDivisionPartRef SIEGE_B = ref("SIEGE_B", ClanDivisionPartType.SIEGE, null);
    private static final ClanDivisionPartRef BOSS_C = ref("ZONE_C", ClanDivisionPartType.RAID_BOSS, 25696);

    private static ClanDivisionPartRef ref(String code, ClanDivisionPartType type, Integer npcId) {
        return ClanDivisionPartRef.builder().code(code).type(type).npcId(npcId).build();
    }

    private static ChangeClanDivisionsCommand.Builder command() {
        return ChangeClanDivisionsCommand.builder()
                .clanId(268476304L)
                .add(Collections.singletonList(SIEGE_A))
                .remove(Arrays.asList(SIEGE_B, BOSS_C))
                .deadline(DEADLINE)
                .initiator(TestInitiators.USER);
    }

    private static ChangeClanDivisionsResult.Builder result() {
        return ChangeClanDivisionsResult.builder().clanId(268476304L).parts(Arrays.asList(SIEGE_A, BOSS_C));
    }

    static Stream<Arguments> missingRequired() {
        return Stream.of(
                missing("command deadline", () -> command().deadline(null).build()),
                missing("command initiator", () -> command().initiator(null).build()),
                missing("ref code", () -> SIEGE_A.toBuilder().code(null).build()),
                missing("ref type", () -> SIEGE_A.toBuilder().type(null).build()));
    }

    private static Arguments missing(String name, Executable build) {
        return Arguments.of(name, build);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("missingRequired")
    void build_shouldThrow_whenARequiredFieldIsNull(String name, Executable build) {
        assertThrows(NullPointerException.class, build);
    }

    static Stream<Arguments> invalidLists() {
        return Stream.of(
                Arguments.of("both empty", command().add(null).remove(Collections.<ClanDivisionPartRef>emptyList())),
                Arguments.of("ref in both", command().add(Arrays.asList(SIEGE_A, BOSS_C))),
                Arguments.of("null ref", command().add(Arrays.asList(SIEGE_A, null))),
                Arguments.of("repeated ref in add", command().add(Arrays.asList(SIEGE_A, SIEGE_A))),
                Arguments.of(
                        "repeated ref in remove",
                        command().remove(Arrays.asList(BOSS_C, ref("ZONE_C", ClanDivisionPartType.RAID_BOSS, 25696)))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidLists")
    void build_shouldThrow_whenListsAreInvalid(String name, ChangeClanDivisionsCommand.Builder builder) {
        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @Nested
    class Command {

        @ParameterizedTest(name = "[{0}]")
        @ValueSource(longs = {0, -1})
        void build_shouldThrow_whenClanIdIsNotPositive(long clanId) {
            ChangeClanDivisionsCommand.Builder builder = command().clanId(clanId);

            assertThrows(IllegalArgumentException.class, builder::build);
        }

        @Test
        void build_shouldAcceptOneEmptyList() {
            ChangeClanDivisionsCommand actual = command().remove(null).build();

            assertEquals(Collections.<ClanDivisionPartRef>emptyList(), actual.getRemove());
            assertEquals(Collections.singletonList(SIEGE_A), actual.getAdd());
        }

        @Test
        void build_shouldAcceptOnePartOfADivisionInAddAndAnotherInRemove() {
            ChangeClanDivisionsCommand actual = command()
                    .add(Collections.singletonList(ref("ZONE_C", ClanDivisionPartType.RAID_BOSS, 25698)))
                    .build();

            assertEquals(Arrays.asList(SIEGE_B, BOSS_C), actual.getRemove());
        }

        @Test
        void lists_shouldBeUnmodifiableCopies() {
            List<ClanDivisionPartRef> add = new ArrayList<ClanDivisionPartRef>(Collections.singletonList(SIEGE_A));
            ChangeClanDivisionsCommand actual = command().add(add).build();

            add.add(ref("ZONE_X", ClanDivisionPartType.EPIC_BOSS, null));

            assertEquals(Collections.singletonList(SIEGE_A), actual.getAdd());
            assertThrows(
                    UnsupportedOperationException.class, () -> actual.getAdd().clear());
            assertThrows(
                    UnsupportedOperationException.class,
                    () -> actual.getRemove().clear());
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(ChangeClanDivisionsCommand.class).verify();
        }

        @Test
        void gson_shouldRoundtripAllFields() {
            ChangeClanDivisionsCommand expected = command().build();

            assertEquals(268476304L, expected.getClanId());
            assertEquals(Collections.singletonList(SIEGE_A), expected.getAdd());
            assertEquals(Arrays.asList(SIEGE_B, BOSS_C), expected.getRemove());
            assertEquals(DEADLINE, expected.getDeadline());
            assertEquals(TestInitiators.USER, expected.getInitiator());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected.hashCode(), expected.toBuilder().build().hashCode());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), ChangeClanDivisionsCommand.class));
        }
    }

    @Nested
    class PartRef {

        @ParameterizedTest(name = "[{0}]")
        @ValueSource(strings = {"", " ", "siege_a", "Siege", "1ST", "_SIEGE", "SIEGE-A", "SIEGE A"})
        void build_shouldThrow_whenCodeIsNotUpperSnake(String code) {
            ClanDivisionPartRef.Builder builder = SIEGE_A.toBuilder().code(code);

            assertThrows(IllegalArgumentException.class, builder::build);
        }

        @Test
        void build_shouldThrow_whenTheKeyIsInvalid() {
            ClanDivisionPartRef.Builder builder = SIEGE_A.toBuilder().npcId(25696);

            assertThrows(IllegalArgumentException.class, builder::build);
        }

        @Test
        void gson_shouldWriteAFlatObject() {
            JsonObject actual = GSON.toJsonTree(BOSS_C).getAsJsonObject();

            assertEquals("ZONE_C", actual.get("code").getAsString());
            assertEquals("RAID_BOSS", actual.get("type").getAsString());
            assertEquals(25696, actual.get("npcId").getAsInt());
            assertEquals(3, actual.size());
            assertEquals(BOSS_C, GSON.fromJson(actual, ClanDivisionPartRef.class));
            assertEquals(BOSS_C, BOSS_C.toBuilder().build());
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(ClanDivisionPartRef.class)
                    .withNonnullFields("code", "type")
                    .verify();
        }
    }

    @Nested
    class Result {

        @Test
        void gson_shouldRoundtripAllFields() {
            ChangeClanDivisionsResult actual = result().build();

            assertEquals(268476304L, actual.getClanId());
            assertEquals(Arrays.asList(SIEGE_A, BOSS_C), actual.getParts());
            assertEquals(actual, actual.toBuilder().build());
            assertEquals(actual, GSON.fromJson(GSON.toJson(actual), ChangeClanDivisionsResult.class));
        }

        @Test
        void parts_shouldBeEmpty_whenOmitted() {
            assertTrue(ChangeClanDivisionsResult.builder()
                    .clanId(1L)
                    .build()
                    .getParts()
                    .isEmpty());
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(ChangeClanDivisionsResult.class).verify();
        }
    }

    @Nested
    class Refusal {

        @Test
        void reasons_shouldMatchTheContractedSet() {
            Set<String> expected = new HashSet<String>(Arrays.asList("UNKNOWN_DIVISION", "UNKNOWN_PART"));
            Set<String> actual = new HashSet<String>();
            for (ClanDivisionRefusalReason reason : ClanDivisionRefusalReason.values()) {
                actual.add(reason.name());
            }

            assertEquals(expected, actual);
        }

        @Test
        void keys_shouldBeTheWireNames() {
            assertEquals("reason", ClanDivisionRefusal.REASON);
            assertEquals("part", ClanDivisionRefusal.PART);
        }
    }
}
