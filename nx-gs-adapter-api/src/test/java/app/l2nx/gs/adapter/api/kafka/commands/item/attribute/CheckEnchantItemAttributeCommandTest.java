package app.l2nx.gs.adapter.api.kafka.commands.item.attribute;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.domain.Attribute;
import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import app.l2nx.gs.adapter.api.kafka.commands.item.attribute.model.AttributeEnchantEntry;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class CheckEnchantItemAttributeCommandTest {

    private static final Instant DEADLINE = Instant.parse("2026-12-12T12:00:30Z");
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    Instant.class, (JsonSerializer<Instant>) (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(
                    Instant.class, (JsonDeserializer<Instant>) (json, type, ctx) -> Instant.parse(json.getAsString()))
            .create();

    private static CheckEnchantItemAttributeCommand.Builder command() {
        return CheckEnchantItemAttributeCommand.builder()
                .characterId(268_481_234L)
                .stoneItemId(268_512_090L)
                .stoneItemTemplateId(9_546L)
                .itemId(268_512_001L)
                .itemTemplateId(81L)
                .deadline(DEADLINE)
                .initiator(TestInitiators.USER);
    }

    private static AttributeEnchantEntry.Builder entry() {
        return AttributeEnchantEntry.builder()
                .itemId(268_512_001L)
                .itemTemplateId(81L)
                .stoneItemId(268_512_090L)
                .stoneItemTemplateId(9_546L)
                .attribute(Attribute.WATER)
                .power(60)
                .nextPower(65)
                .maxPower(120)
                .successChancePercent(50.0);
    }

    static Stream<Arguments> invalid() {
        return Stream.of(
                invalid(
                        "characterId 0",
                        IllegalArgumentException.class,
                        () -> command().characterId(0).build()),
                invalid(
                        "neither stone nor item",
                        IllegalArgumentException.class,
                        () -> command()
                                .stoneItemId(null)
                                .stoneItemTemplateId(null)
                                .itemId(null)
                                .itemTemplateId(null)
                                .build()),
                invalid(
                        "stone id without template",
                        IllegalArgumentException.class,
                        () -> command().stoneItemTemplateId(null).build()),
                invalid(
                        "stone template without id",
                        IllegalArgumentException.class,
                        () -> command().stoneItemId(null).build()),
                invalid(
                        "item id without template",
                        IllegalArgumentException.class,
                        () -> command().itemTemplateId(null).build()),
                invalid(
                        "item template without id",
                        IllegalArgumentException.class,
                        () -> command().itemId(null).build()),
                invalid(
                        "stoneItemId 0",
                        IllegalArgumentException.class,
                        () -> command().stoneItemId(0L).build()),
                invalid(
                        "itemTemplateId 0",
                        IllegalArgumentException.class,
                        () -> command().itemTemplateId(0L).build()),
                invalid(
                        "item named as the stone",
                        IllegalArgumentException.class,
                        () -> command().itemId(268_512_090L).build()),
                invalid(
                        "null deadline",
                        NullPointerException.class,
                        () -> command().deadline(null).build()),
                invalid(
                        "null initiator",
                        NullPointerException.class,
                        () -> command().initiator(null).build()),
                invalid("null entries", NullPointerException.class, () -> new CheckEnchantItemAttributeResult(null)),
                invalid(
                        "null entry",
                        NullPointerException.class,
                        () -> new CheckEnchantItemAttributeResult(Arrays.asList(entry().build(), null))),
                invalid(
                        "entry itemId 0",
                        IllegalArgumentException.class,
                        () -> entry().itemId(0).build()),
                invalid(
                        "entry itemTemplateId 0",
                        IllegalArgumentException.class,
                        () -> entry().itemTemplateId(0).build()),
                invalid(
                        "entry stoneItemId 0",
                        IllegalArgumentException.class,
                        () -> entry().stoneItemId(0).build()),
                invalid(
                        "entry stoneItemTemplateId 0",
                        IllegalArgumentException.class,
                        () -> entry().stoneItemTemplateId(0).build()),
                invalid(
                        "entry null attribute",
                        NullPointerException.class,
                        () -> entry().attribute(null).build()),
                invalid(
                        "entry negative power",
                        IllegalArgumentException.class,
                        () -> entry().power(-1).build()),
                invalid(
                        "entry nextPower at power",
                        IllegalArgumentException.class,
                        () -> entry().nextPower(60).build()),
                invalid(
                        "entry nextPower above maxPower",
                        IllegalArgumentException.class,
                        () -> entry().nextPower(125).build()),
                invalid(
                        "chance below 0",
                        IllegalArgumentException.class,
                        () -> entry().successChancePercent(-0.01).build()),
                invalid(
                        "chance above 100",
                        IllegalArgumentException.class,
                        () -> entry().successChancePercent(100.01).build()),
                invalid(
                        "chance NaN",
                        IllegalArgumentException.class,
                        () -> entry().successChancePercent(Double.NaN).build()));
    }

    private static Arguments invalid(String name, Class<? extends Exception> expected, Executable build) {
        return Arguments.of(name, expected, build);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalid")
    void build_shouldReject_whenAContractRuleIsBroken(
            String name, Class<? extends Exception> expected, Executable build) {
        assertThrows(expected, build);
    }

    @Nested
    class Command {

        @Test
        void build_shouldAccept_whenOnlyTheStoneIsNamed() {
            CheckEnchantItemAttributeCommand actual =
                    command().itemId(null).itemTemplateId(null).build();

            assertNull(actual.getItemId());
            assertEquals(Long.valueOf(268_512_090L), actual.getStoneItemId());
            assertFalse(actual.isOwnerVerified());
        }

        @Test
        void build_shouldAccept_whenOnlyTheItemIsNamed() {
            CheckEnchantItemAttributeCommand actual =
                    command().stoneItemId(null).stoneItemTemplateId(null).build();

            assertNull(actual.getStoneItemId());
            assertEquals(Long.valueOf(268_512_001L), actual.getItemId());
        }

        @Test
        void gson_shouldRoundtripAllFields() {
            CheckEnchantItemAttributeCommand expected = command().build();

            assertEquals(268_481_234L, expected.getCharacterId());
            assertEquals(Long.valueOf(268_512_090L), expected.getStoneItemId());
            assertEquals(Long.valueOf(9_546L), expected.getStoneItemTemplateId());
            assertEquals(Long.valueOf(268_512_001L), expected.getItemId());
            assertEquals(Long.valueOf(81L), expected.getItemTemplateId());
            assertEquals(DEADLINE, expected.getDeadline());
            assertEquals(TestInitiators.USER, expected.getInitiator());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), CheckEnchantItemAttributeCommand.class));
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(CheckEnchantItemAttributeCommand.class).verify();
        }
    }

    @Nested
    class Result {

        @Test
        void gson_shouldRoundtripAllFields() {
            CheckEnchantItemAttributeResult expected =
                    new CheckEnchantItemAttributeResult(Collections.singletonList(entry().build()));

            AttributeEnchantEntry actualEntry = expected.getEntries().get(0);
            assertEquals(268_512_001L, actualEntry.getItemId());
            assertEquals(81L, actualEntry.getItemTemplateId());
            assertEquals(268_512_090L, actualEntry.getStoneItemId());
            assertEquals(9_546L, actualEntry.getStoneItemTemplateId());
            assertEquals(Attribute.WATER, actualEntry.getAttribute());
            assertEquals(60, actualEntry.getPower());
            assertEquals(65, actualEntry.getNextPower());
            assertEquals(120, actualEntry.getMaxPower());
            assertEquals(Double.valueOf(50.0), actualEntry.getSuccessChancePercent());
            assertEquals(actualEntry, actualEntry.toBuilder().build());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), CheckEnchantItemAttributeResult.class));
        }

        @Test
        void build_shouldAccept_whenTheHostCannotDiscloseTheChance() {
            AttributeEnchantEntry actual = entry().successChancePercent(null).build();

            assertNull(actual.getSuccessChancePercent());
        }

        @Test
        void entries_shouldBeUnmodifiable() {
            CheckEnchantItemAttributeResult actual =
                    new CheckEnchantItemAttributeResult(Collections.<AttributeEnchantEntry>emptyList());

            assertThrows(
                    UnsupportedOperationException.class,
                    () -> actual.getEntries().add(entry().build()));
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(CheckEnchantItemAttributeResult.class).verify();
            EqualsVerifier.forClass(AttributeEnchantEntry.class).verify();
        }
    }
}
