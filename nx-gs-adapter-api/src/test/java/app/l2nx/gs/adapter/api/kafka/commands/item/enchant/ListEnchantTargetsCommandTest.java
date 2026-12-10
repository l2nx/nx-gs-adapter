package app.l2nx.gs.adapter.api.kafka.commands.item.enchant;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import app.l2nx.gs.adapter.api.kafka.commands.item.enchant.model.EnchantFailureOutcome;
import app.l2nx.gs.adapter.api.kafka.commands.item.enchant.model.EnchantScrollType;
import app.l2nx.gs.adapter.api.kafka.commands.item.enchant.model.EnchantTarget;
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

class ListEnchantTargetsCommandTest {

    private static final Instant DEADLINE = Instant.parse("2026-12-10T12:00:30Z");
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    Instant.class, (JsonSerializer<Instant>) (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(
                    Instant.class, (JsonDeserializer<Instant>) (json, type, ctx) -> Instant.parse(json.getAsString()))
            .create();

    private static ListEnchantTargetsCommand.Builder command() {
        return ListEnchantTargetsCommand.builder()
                .characterId(268_481_234L)
                .scrollItemId(268_512_090L)
                .scrollItemTemplateId(959L)
                .supportItemId(268_512_095L)
                .supportItemTemplateId(12_362L)
                .itemId(268_512_001L)
                .itemTemplateId(81L)
                .deadline(DEADLINE)
                .initiator(TestInitiators.USER);
    }

    private static EnchantTarget.Builder target() {
        return EnchantTarget.builder()
                .itemId(268_512_001L)
                .itemTemplateId(81L)
                .enchantLevel(5)
                .successChancePercent(66.67);
    }

    private static ListEnchantTargetsResult.Builder result() {
        return ListEnchantTargetsResult.builder()
                .scrollType(EnchantScrollType.BLESSED)
                .failureOutcome(EnchantFailureOutcome.RESET)
                .targets(Collections.singletonList(target().build()));
    }

    static Stream<Arguments> invalid() {
        return Stream.of(
                invalid(
                        "characterId 0",
                        IllegalArgumentException.class,
                        () -> command().characterId(0).build()),
                invalid(
                        "scrollItemId 0",
                        IllegalArgumentException.class,
                        () -> command().scrollItemId(0).build()),
                invalid(
                        "scrollItemTemplateId 0",
                        IllegalArgumentException.class,
                        () -> command().scrollItemTemplateId(0).build()),
                invalid(
                        "supportItemId 0",
                        IllegalArgumentException.class,
                        () -> command().supportItemId(0L).build()),
                invalid(
                        "itemTemplateId 0",
                        IllegalArgumentException.class,
                        () -> command().itemTemplateId(0L).build()),
                invalid(
                        "support id without template",
                        IllegalArgumentException.class,
                        () -> command().supportItemTemplateId(null).build()),
                invalid(
                        "item id without template",
                        IllegalArgumentException.class,
                        () -> command().itemTemplateId(null).build()),
                invalid(
                        "item template without id",
                        IllegalArgumentException.class,
                        () -> command().itemId(null).build()),
                invalid(
                        "item named as the scroll",
                        IllegalArgumentException.class,
                        () -> command().itemId(268_512_090L).build()),
                invalid(
                        "item named as the support item",
                        IllegalArgumentException.class,
                        () -> command().itemId(268_512_095L).build()),
                invalid(
                        "scroll named as the support item",
                        IllegalArgumentException.class,
                        () -> command().supportItemId(268_512_090L).build()),
                invalid(
                        "null deadline",
                        NullPointerException.class,
                        () -> command().deadline(null).build()),
                invalid(
                        "null initiator",
                        NullPointerException.class,
                        () -> command().initiator(null).build()),
                invalid(
                        "scroll type without failure outcome",
                        IllegalArgumentException.class,
                        () -> result().failureOutcome(null).build()),
                invalid(
                        "failure outcome without scroll type",
                        IllegalArgumentException.class,
                        () -> result().scrollType(null).build()),
                invalid(
                        "null targets",
                        NullPointerException.class,
                        () -> result().targets(null).build()),
                invalid(
                        "null target",
                        NullPointerException.class,
                        () -> result().targets(Arrays.asList(target().build(), null))
                                .build()),
                invalid(
                        "target itemId 0",
                        IllegalArgumentException.class,
                        () -> target().itemId(0).build()),
                invalid(
                        "target itemTemplateId 0",
                        IllegalArgumentException.class,
                        () -> target().itemTemplateId(0).build()),
                invalid(
                        "target negative enchantLevel",
                        IllegalArgumentException.class,
                        () -> target().enchantLevel(-1).build()),
                invalid(
                        "chance below 0",
                        IllegalArgumentException.class,
                        () -> target().successChancePercent(-0.01).build()),
                invalid(
                        "chance above 100",
                        IllegalArgumentException.class,
                        () -> target().successChancePercent(100.01).build()),
                invalid(
                        "chance NaN",
                        IllegalArgumentException.class,
                        () -> target().successChancePercent(Double.NaN).build()));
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
        void build_shouldAccept_whenOnlyTheScrollIsNamed() {
            ListEnchantTargetsCommand actual = command()
                    .supportItemId(null)
                    .supportItemTemplateId(null)
                    .itemId(null)
                    .itemTemplateId(null)
                    .build();

            assertNull(actual.getSupportItemId());
            assertNull(actual.getItemId());
            assertFalse(actual.isOwnerVerified());
        }

        @Test
        void gson_shouldRoundtripAllFields() {
            ListEnchantTargetsCommand expected = command().build();

            assertEquals(268_481_234L, expected.getCharacterId());
            assertEquals(268_512_090L, expected.getScrollItemId());
            assertEquals(959L, expected.getScrollItemTemplateId());
            assertEquals(Long.valueOf(268_512_095L), expected.getSupportItemId());
            assertEquals(Long.valueOf(12_362L), expected.getSupportItemTemplateId());
            assertEquals(Long.valueOf(268_512_001L), expected.getItemId());
            assertEquals(Long.valueOf(81L), expected.getItemTemplateId());
            assertEquals(DEADLINE, expected.getDeadline());
            assertEquals(TestInitiators.USER, expected.getInitiator());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), ListEnchantTargetsCommand.class));
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(ListEnchantTargetsCommand.class).verify();
        }
    }

    @Nested
    class Result {

        @Test
        void gson_shouldRoundtripAllFields() {
            ListEnchantTargetsResult expected = result().build();

            assertEquals(EnchantScrollType.BLESSED, expected.getScrollType());
            assertEquals(EnchantFailureOutcome.RESET, expected.getFailureOutcome());
            assertEquals(Collections.singletonList(target().build()), expected.getTargets());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), ListEnchantTargetsResult.class));
        }

        @Test
        void build_shouldAccept_whenTheHostDisclosesNothingBeforeAnAttempt() {
            ListEnchantTargetsResult actual = result().scrollType(null)
                    .failureOutcome(null)
                    .targets(Collections.singletonList(
                            target().successChancePercent(null).build()))
                    .build();

            assertNull(actual.getScrollType());
            assertNull(actual.getTargets().get(0).getSuccessChancePercent());
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(ListEnchantTargetsResult.class).verify();
            EqualsVerifier.forClass(EnchantTarget.class).verify();
        }
    }
}
