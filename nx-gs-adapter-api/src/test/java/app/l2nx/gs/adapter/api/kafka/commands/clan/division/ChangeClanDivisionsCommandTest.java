package app.l2nx.gs.adapter.api.kafka.commands.clan.division;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import app.l2nx.gs.adapter.api.kafka.commands.clan.division.model.ClanDivisionRefusalReason;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeSet;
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

    private static Set<String> codes(String... codes) {
        return new LinkedHashSet<String>(Arrays.asList(codes));
    }

    private static ChangeClanDivisionsCommand.Builder command() {
        return ChangeClanDivisionsCommand.builder()
                .clanId(268476304L)
                .add(codes("SIEGE_A"))
                .remove(codes("SIEGE_B", "ZONE_C"))
                .deadline(DEADLINE)
                .initiator(TestInitiators.USER);
    }

    private static ChangeClanDivisionsResult.Builder result() {
        return ChangeClanDivisionsResult.builder().clanId(268476304L).divisionCodes(codes("SIEGE_A", "ZONE_D"));
    }

    static Stream<Arguments> missingRequired() {
        return Stream.of(
                missing("command deadline", () -> command().deadline(null).build()),
                missing("command initiator", () -> command().initiator(null).build()));
    }

    private static Arguments missing(String name, Executable build) {
        return Arguments.of(name, build);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("missingRequired")
    void build_shouldThrow_whenARequiredFieldIsNull(String name, Executable build) {
        assertThrows(NullPointerException.class, build);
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
        void build_shouldThrow_whenBothSetsAreEmpty() {
            ChangeClanDivisionsCommand.Builder builder = command().add(null).remove(Collections.<String>emptySet());

            assertThrows(IllegalArgumentException.class, builder::build);
        }

        @Test
        void build_shouldThrow_whenACodeIsInBothSets() {
            ChangeClanDivisionsCommand.Builder builder = command().add(codes("SIEGE_A", "ZONE_C"));

            assertThrows(IllegalArgumentException.class, builder::build);
        }

        @Test
        void build_shouldThrow_whenASetHoldsNull() {
            ChangeClanDivisionsCommand.Builder builder = command().add(codes("SIEGE_A", null));

            assertThrows(IllegalArgumentException.class, builder::build);
        }

        @Test
        void build_shouldAcceptASetThatRejectsNullLookups() {
            ChangeClanDivisionsCommand command = command()
                    .add(new TreeSet<String>(Arrays.asList("MIDWAR")))
                    .remove(Collections.<String>emptySet())
                    .build();

            assertEquals(codes("MIDWAR"), command.getAdd());
        }

        @Test
        void build_shouldAcceptOneEmptySet() {
            ChangeClanDivisionsCommand actual = command().remove(null).build();

            assertEquals(Collections.<String>emptySet(), actual.getRemove());
            assertEquals(codes("SIEGE_A"), actual.getAdd());
        }

        @Test
        void sets_shouldBeUnmodifiableCopies() {
            Set<String> add = codes("SIEGE_A");
            ChangeClanDivisionsCommand actual = command().add(add).build();

            add.add("ZONE_X");

            assertEquals(codes("SIEGE_A"), actual.getAdd());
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
            assertEquals(codes("SIEGE_A"), expected.getAdd());
            assertEquals(codes("SIEGE_B", "ZONE_C"), expected.getRemove());
            assertEquals(DEADLINE, expected.getDeadline());
            assertEquals(TestInitiators.USER, expected.getInitiator());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected.hashCode(), expected.toBuilder().build().hashCode());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), ChangeClanDivisionsCommand.class));
        }
    }

    @Nested
    class Result {

        @Test
        void gson_shouldRoundtripAllFields() {
            ChangeClanDivisionsResult actual = result().build();

            assertEquals(268476304L, actual.getClanId());
            assertEquals(codes("SIEGE_A", "ZONE_D"), actual.getDivisionCodes());
            assertEquals(actual, actual.toBuilder().build());
            assertEquals(actual, GSON.fromJson(GSON.toJson(actual), ChangeClanDivisionsResult.class));
        }

        @Test
        void divisionCodes_shouldBeEmpty_whenOmitted() {
            assertTrue(ChangeClanDivisionsResult.builder()
                    .clanId(1L)
                    .build()
                    .getDivisionCodes()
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
            Set<String> expected = new HashSet<String>(Arrays.asList("UNKNOWN_DIVISION", "DIVISION_CONFLICT"));
            Set<String> actual = new HashSet<String>();
            for (ClanDivisionRefusalReason reason : ClanDivisionRefusalReason.values()) {
                actual.add(reason.name());
            }

            assertEquals(expected, actual);
        }

        @Test
        void keys_shouldBeTheWireNames() {
            assertEquals("reason", ClanDivisionRefusal.REASON);
            assertEquals("conflicts", ClanDivisionRefusal.CONFLICTS);
        }
    }
}
