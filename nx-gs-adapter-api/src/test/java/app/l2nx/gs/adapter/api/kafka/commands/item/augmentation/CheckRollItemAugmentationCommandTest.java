package app.l2nx.gs.adapter.api.kafka.commands.item.augmentation;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.domain.item.ItemAugmentation;
import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.model.AugmentationCandidate;
import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.model.AugmentationMaterial;
import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.model.AugmentationRollEntry;
import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.model.AugmentationRollOutcome;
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
import org.junit.jupiter.params.provider.ValueSource;

class CheckRollItemAugmentationCommandTest {

    private static final Instant DEADLINE = Instant.parse("2026-12-17T12:00:30Z");
    private static final Instant EXPIRES_AT = Instant.parse("2026-12-17T12:05:00Z");
    private static final ItemAugmentation CURRENT = new ItemAugmentation(16_001, 16_500);
    private static final ItemAugmentation PENDING = new ItemAugmentation(16_002, null);
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    Instant.class, (JsonSerializer<Instant>) (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(
                    Instant.class, (JsonDeserializer<Instant>) (json, type, ctx) -> Instant.parse(json.getAsString()))
            .create();

    private static CheckRollItemAugmentationCommand.Builder command() {
        return CheckRollItemAugmentationCommand.builder()
                .characterId(268_481_234L)
                .lifeStoneItemId(268_512_090L)
                .lifeStoneItemTemplateId(8_762L)
                .itemId(268_512_001L)
                .itemTemplateId(81L)
                .deadline(DEADLINE)
                .initiator(TestInitiators.USER);
    }

    private static AugmentationRollEntry.Builder entry() {
        return AugmentationRollEntry.builder()
                .itemId(268_512_001L)
                .itemTemplateId(81L)
                .lifeStoneItemId(268_512_090L)
                .lifeStoneItemTemplateId(8_762L)
                .materials(Collections.singletonList(new AugmentationMaterial(2_131L, 20L)))
                .gameFee(Fee.of(57, 95_000L))
                .outcome(AugmentationRollOutcome.CANDIDATE)
                .augmentation(CURRENT);
    }

    private static AugmentationCandidate.Builder candidate() {
        return AugmentationCandidate.builder()
                .itemId(268_512_001L)
                .itemTemplateId(81L)
                .previousAugmentation(CURRENT)
                .augmentation(PENDING)
                .expiresAt(EXPIRES_AT);
    }

    static Stream<Arguments> invalid() {
        return Stream.of(
                invalid(
                        "characterId 0",
                        IllegalArgumentException.class,
                        () -> command().characterId(0).build()),
                invalid(
                        "neither life stone nor item",
                        IllegalArgumentException.class,
                        () -> command()
                                .lifeStoneItemId(null)
                                .lifeStoneItemTemplateId(null)
                                .itemId(null)
                                .itemTemplateId(null)
                                .build()),
                invalid(
                        "life stone id without template",
                        IllegalArgumentException.class,
                        () -> command().lifeStoneItemTemplateId(null).build()),
                invalid(
                        "life stone template without id",
                        IllegalArgumentException.class,
                        () -> command().lifeStoneItemId(null).build()),
                invalid(
                        "item id without template",
                        IllegalArgumentException.class,
                        () -> command().itemTemplateId(null).build()),
                invalid(
                        "item template without id",
                        IllegalArgumentException.class,
                        () -> command().itemId(null).build()),
                invalid(
                        "lifeStoneItemId 0",
                        IllegalArgumentException.class,
                        () -> command().lifeStoneItemId(0L).build()),
                invalid(
                        "itemTemplateId 0",
                        IllegalArgumentException.class,
                        () -> command().itemTemplateId(0L).build()),
                invalid(
                        "item named as the life stone",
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
                invalid(
                        "null entries",
                        NullPointerException.class,
                        () -> new CheckRollItemAugmentationResult(null, null)),
                invalid(
                        "null entry",
                        NullPointerException.class,
                        () -> new CheckRollItemAugmentationResult(Arrays.asList(entry().build(), null), null)),
                invalid(
                        "entry itemId 0",
                        IllegalArgumentException.class,
                        () -> entry().itemId(0).build()),
                invalid(
                        "entry itemTemplateId 0",
                        IllegalArgumentException.class,
                        () -> entry().itemTemplateId(0).build()),
                invalid(
                        "entry lifeStoneItemId 0",
                        IllegalArgumentException.class,
                        () -> entry().lifeStoneItemId(0).build()),
                invalid(
                        "entry lifeStoneItemTemplateId 0",
                        IllegalArgumentException.class,
                        () -> entry().lifeStoneItemTemplateId(0).build()),
                invalid(
                        "entry null materials",
                        NullPointerException.class,
                        () -> entry().materials(null).build()),
                invalid(
                        "entry null material",
                        NullPointerException.class,
                        () -> entry().materials(Arrays.asList(new AugmentationMaterial(2_131L, 20L), null))
                                .build()),
                invalid(
                        "entry null outcome",
                        NullPointerException.class,
                        () -> entry().outcome(null).build()),
                invalid(
                        "candidate itemId 0",
                        IllegalArgumentException.class,
                        () -> candidate().itemId(0).build()),
                invalid(
                        "candidate itemTemplateId 0",
                        IllegalArgumentException.class,
                        () -> candidate().itemTemplateId(0).build()),
                invalid(
                        "candidate null augmentation",
                        NullPointerException.class,
                        () -> candidate().augmentation(null).build()),
                invalid(
                        "candidate null expiresAt",
                        NullPointerException.class,
                        () -> candidate().expiresAt(null).build()),
                invalid(
                        "material itemTemplateId 0",
                        IllegalArgumentException.class,
                        () -> new AugmentationMaterial(0L, 20L)),
                invalid(
                        "material itemTemplateCount 0",
                        IllegalArgumentException.class,
                        () -> new AugmentationMaterial(2_131L, 0L)));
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

        @ParameterizedTest(name = "only the {0} is named")
        @ValueSource(strings = {"life stone", "item"})
        void build_shouldAccept_whenOnlyOnePairIsNamed(String named) {
            CheckRollItemAugmentationCommand actual = "item".equals(named)
                    ? command()
                            .lifeStoneItemId(null)
                            .lifeStoneItemTemplateId(null)
                            .build()
                    : command().itemId(null).itemTemplateId(null).build();

            assertEquals("item".equals(named), actual.getItemId() != null);
            assertEquals("item".equals(named), actual.getLifeStoneItemId() == null);
            assertFalse(actual.isOwnerVerified());
        }

        @Test
        void gson_shouldRoundtripAllFields() {
            CheckRollItemAugmentationCommand expected = command().build();

            assertEquals(268_481_234L, expected.getCharacterId());
            assertEquals(Long.valueOf(268_512_090L), expected.getLifeStoneItemId());
            assertEquals(Long.valueOf(8_762L), expected.getLifeStoneItemTemplateId());
            assertEquals(Long.valueOf(268_512_001L), expected.getItemId());
            assertEquals(Long.valueOf(81L), expected.getItemTemplateId());
            assertEquals(DEADLINE, expected.getDeadline());
            assertEquals(TestInitiators.USER, expected.getInitiator());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), CheckRollItemAugmentationCommand.class));
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(CheckRollItemAugmentationCommand.class).verify();
        }
    }

    @Nested
    class Result {

        @Test
        void gson_shouldRoundtripAllFields() {
            CheckRollItemAugmentationResult expected = new CheckRollItemAugmentationResult(
                    Collections.singletonList(entry().build()), candidate().build());

            AugmentationRollEntry actualEntry = expected.getEntries().get(0);
            assertEquals(268_512_001L, actualEntry.getItemId());
            assertEquals(81L, actualEntry.getItemTemplateId());
            assertEquals(268_512_090L, actualEntry.getLifeStoneItemId());
            assertEquals(8_762L, actualEntry.getLifeStoneItemTemplateId());
            assertEquals(Collections.singletonList(new AugmentationMaterial(2_131L, 20L)), actualEntry.getMaterials());
            assertEquals(Fee.of(57, 95_000L), actualEntry.getGameFee());
            assertEquals(AugmentationRollOutcome.CANDIDATE, actualEntry.getOutcome());
            assertEquals(CURRENT, actualEntry.getAugmentation());
            assertEquals(actualEntry, actualEntry.toBuilder().build());
            AugmentationCandidate actualCandidate = expected.getCandidate();
            assertEquals(268_512_001L, actualCandidate.getItemId());
            assertEquals(81L, actualCandidate.getItemTemplateId());
            assertEquals(CURRENT, actualCandidate.getPreviousAugmentation());
            assertEquals(PENDING, actualCandidate.getAugmentation());
            assertEquals(EXPIRES_AT, actualCandidate.getExpiresAt());
            assertEquals(actualCandidate, actualCandidate.toBuilder().build());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), CheckRollItemAugmentationResult.class));
        }

        @Test
        void build_shouldAccept_whenNoStoneFitsButACandidateIsPending() {
            CheckRollItemAugmentationResult actual = new CheckRollItemAugmentationResult(
                    Collections.<AugmentationRollEntry>emptyList(), candidate().build());

            assertTrue(actual.getEntries().isEmpty());
            assertEquals(PENDING, actual.getCandidate().getAugmentation());
        }

        @Test
        void build_shouldAccept_whenAPairOnACleanItemCostsNothing() {
            AugmentationRollEntry actual = entry().materials(Collections.<AugmentationMaterial>emptyList())
                    .gameFee(null)
                    .outcome(AugmentationRollOutcome.APPLIED)
                    .augmentation(null)
                    .build();

            assertTrue(actual.getMaterials().isEmpty());
            assertNull(actual.getGameFee());
            assertNull(actual.getAugmentation());
        }

        @Test
        void entries_shouldBeUnmodifiable() {
            CheckRollItemAugmentationResult actual =
                    new CheckRollItemAugmentationResult(Collections.<AugmentationRollEntry>emptyList(), null);

            assertNull(actual.getCandidate());
            assertThrows(
                    UnsupportedOperationException.class,
                    () -> actual.getEntries().add(entry().build()));
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(
                classes = {
                    CheckRollItemAugmentationResult.class,
                    AugmentationRollEntry.class,
                    AugmentationCandidate.class,
                    AugmentationMaterial.class
                })
        void equals_shouldFollowTheContract(Class<?> type) {
            EqualsVerifier.forClass(type).verify();
        }
    }
}
