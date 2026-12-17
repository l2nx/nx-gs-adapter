package app.l2nx.gs.adapter.api.kafka.commands.item.augmentation;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.domain.item.ItemAugmentation;
import app.l2nx.gs.adapter.api.domain.item.ItemLocation;
import app.l2nx.gs.adapter.api.domain.item.ReceivedItem;
import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.model.AugmentationRollOutcome;
import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.model.ItemAugmentationRefusalReason;
import app.l2nx.gs.adapter.api.kafka.sync.db.item.ItemDbDto;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class RollItemAugmentationCommandTest {

    private static final Instant DEADLINE = Instant.parse("2026-12-17T12:00:30Z");
    private static final Instant OBSERVED_AT = Instant.parse("2026-12-17T12:00:01Z");
    private static final Instant EXPIRES_AT = Instant.parse("2026-12-17T12:05:01Z");
    private static final UUID KEY = UUID.fromString("7c2e5a1b-3d4f-4a6b-9c8d-2e3f4a5b6c7d");
    private static final ItemAugmentation PREVIOUS = new ItemAugmentation(16_001, 16_500);
    private static final ItemAugmentation DRAWN = new ItemAugmentation(16_002, null);
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    Instant.class, (JsonSerializer<Instant>) (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(
                    Instant.class, (JsonDeserializer<Instant>) (json, type, ctx) -> Instant.parse(json.getAsString()))
            .create();

    private static RollItemAugmentationCommand.Builder command() {
        return RollItemAugmentationCommand.builder()
                .characterId(268_481_234L)
                .itemId(268_512_001L)
                .itemTemplateId(81L)
                .lifeStoneItemId(268_512_090L)
                .lifeStoneItemTemplateId(8_762L)
                .acceptedGameFee(Fee.of(57, 95_000L))
                .ownerVerified(true)
                .deadline(DEADLINE)
                .idempotencyKey(KEY)
                .initiator(TestInitiators.USER);
    }

    private static RollItemAugmentationResult.Builder result() {
        return RollItemAugmentationResult.builder()
                .outcome(AugmentationRollOutcome.CANDIDATE)
                .previousAugmentation(PREVIOUS)
                .augmentation(DRAWN)
                .appFee(Fee.of(57, 10_000L))
                .gameFee(Fee.of(57, 95_000L))
                .items(Collections.singletonList(ItemDbDto.builder()
                        .id(268_512_001L)
                        .itemTemplateId(81L)
                        .ownerId(268_481_234L)
                        .count(1L)
                        .location(ItemLocation.INVENTORY)
                        .augmentation(PREVIOUS)
                        .build()))
                .deletedItemIds(Collections.singletonList(268_512_090L))
                .received(Collections.<ReceivedItem>emptyList())
                .observedAt(OBSERVED_AT)
                .candidateExpiresAt(EXPIRES_AT);
    }

    static Stream<Arguments> invalid() {
        return Stream.of(
                invalid(
                        "characterId 0",
                        IllegalArgumentException.class,
                        () -> command().characterId(0).build()),
                invalid(
                        "itemId 0",
                        IllegalArgumentException.class,
                        () -> command().itemId(0).build()),
                invalid(
                        "itemTemplateId negative",
                        IllegalArgumentException.class,
                        () -> command().itemTemplateId(-1).build()),
                invalid(
                        "lifeStoneItemId 0",
                        IllegalArgumentException.class,
                        () -> command().lifeStoneItemId(0).build()),
                invalid(
                        "lifeStoneItemTemplateId 0",
                        IllegalArgumentException.class,
                        () -> command().lifeStoneItemTemplateId(0).build()),
                invalid(
                        "item named as the life stone",
                        IllegalArgumentException.class,
                        () -> command().lifeStoneItemId(268_512_001L).build()),
                invalid(
                        "null deadline",
                        NullPointerException.class,
                        () -> command().deadline(null).build()),
                invalid(
                        "null idempotencyKey",
                        NullPointerException.class,
                        () -> command().idempotencyKey(null).build()),
                invalid(
                        "null initiator",
                        NullPointerException.class,
                        () -> command().initiator(null).build()),
                invalid(
                        "null outcome",
                        NullPointerException.class,
                        () -> result().outcome(null).build()),
                invalid(
                        "null augmentation",
                        NullPointerException.class,
                        () -> result().augmentation(null).build()),
                invalid(
                        "null items",
                        NullPointerException.class,
                        () -> result().items(null).build()),
                invalid(
                        "null deletedItemIds",
                        NullPointerException.class,
                        () -> result().deletedItemIds(null).build()),
                invalid(
                        "null element in deletedItemIds",
                        NullPointerException.class,
                        () -> result().deletedItemIds(Arrays.asList(1L, null)).build()),
                invalid(
                        "null received",
                        NullPointerException.class,
                        () -> result().received(null).build()),
                invalid(
                        "null observedAt",
                        NullPointerException.class,
                        () -> result().observedAt(null).build()),
                invalid(
                        "CANDIDATE without candidateExpiresAt",
                        IllegalArgumentException.class,
                        () -> result().candidateExpiresAt(null).build()),
                invalid(
                        "APPLIED with candidateExpiresAt",
                        IllegalArgumentException.class,
                        () -> result().outcome(AugmentationRollOutcome.APPLIED).build()));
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
        void gson_shouldRoundtripAllFields() {
            RollItemAugmentationCommand expected = command().build();

            assertEquals(268_481_234L, expected.getCharacterId());
            assertEquals(268_512_001L, expected.getItemId());
            assertEquals(81L, expected.getItemTemplateId());
            assertEquals(268_512_090L, expected.getLifeStoneItemId());
            assertEquals(8_762L, expected.getLifeStoneItemTemplateId());
            assertEquals(Fee.of(57, 95_000L), expected.getAcceptedGameFee());
            assertTrue(expected.isOwnerVerified());
            assertEquals(DEADLINE, expected.getDeadline());
            assertEquals(KEY, expected.getIdempotencyKey());
            assertEquals(TestInitiators.USER, expected.getInitiator());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), RollItemAugmentationCommand.class));
        }

        @Test
        void build_shouldAccept_whenTheAppShowedNoGameFee() {
            RollItemAugmentationCommand actual = command().acceptedGameFee(null).build();

            assertNull(actual.getAcceptedGameFee());
            assertFalse(GSON.toJson(actual).contains("acceptedGameFee"));
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(RollItemAugmentationCommand.class).verify();
        }
    }

    @Nested
    class Result {

        @Test
        void gson_shouldRoundtripAllFields() {
            RollItemAugmentationResult expected = result().build();

            assertEquals(AugmentationRollOutcome.CANDIDATE, expected.getOutcome());
            assertEquals(PREVIOUS, expected.getPreviousAugmentation());
            assertEquals(DRAWN, expected.getAugmentation());
            assertEquals(Fee.of(57, 10_000L), expected.getAppFee());
            assertEquals(Fee.of(57, 95_000L), expected.getGameFee());
            assertEquals(PREVIOUS, expected.getItems().get(0).getAugmentation());
            assertEquals(Collections.singletonList(268_512_090L), expected.getDeletedItemIds());
            assertEquals(Collections.emptyList(), expected.getReceived());
            assertEquals(OBSERVED_AT, expected.getObservedAt());
            assertEquals(EXPIRES_AT, expected.getCandidateExpiresAt());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), RollItemAugmentationResult.class));
        }

        @Test
        void build_shouldAccept_whenARollOnACleanItemTookNoFee() {
            RollItemAugmentationResult actual = result().outcome(AugmentationRollOutcome.APPLIED)
                    .previousAugmentation(null)
                    .appFee(null)
                    .gameFee(null)
                    .candidateExpiresAt(null)
                    .build();

            assertNull(actual.getPreviousAugmentation());
            assertNull(actual.getAppFee());
            assertNull(actual.getGameFee());
            assertNull(actual.getCandidateExpiresAt());
        }

        @Test
        void lists_shouldBeUnmodifiable() {
            List<Long> deleted = result().build().getDeletedItemIds();

            assertThrows(UnsupportedOperationException.class, () -> deleted.add(1L));
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(RollItemAugmentationResult.class).verify();
        }
    }

    @Nested
    class Vocabulary {

        @Test
        void refusalReasons_shouldMatchTheContractedSet() {
            List<String> expected = Arrays.asList(
                    "ITEM_NOT_FOUND",
                    "MATERIAL_NOT_FOUND",
                    "NOT_ENOUGH_MATERIALS",
                    "LIFE_STONE_NOT_APPLICABLE",
                    "ALREADY_AUGMENTED",
                    "GAME_FEE_REQUIRED",
                    "INSUFFICIENT_FEE",
                    "CANDIDATE_CHANGED",
                    "CHARACTER_ONLINE",
                    "NO_HEADLESS_SESSION",
                    "STORE_OR_TRADE_OPEN",
                    "ACTIONS_DISABLED",
                    "ITEM_LOCKED",
                    "FEATURE_DISABLED",
                    "CHARACTER_BANNED",
                    "CHARACTER_JAILED",
                    "CHARACTER_BUSY",
                    "OUTCOME_UNKNOWN");

            assertEquals(expected, names(ItemAugmentationRefusalReason.values()));
        }

        @Test
        void rollOutcomes_shouldMatchTheContractedSet() {
            assertEquals(Arrays.asList("APPLIED", "CANDIDATE"), names(AugmentationRollOutcome.values()));
        }

        @Test
        void extensionKeys_shouldBeTheWireNames() {
            assertEquals("reason", ItemAugmentationRefusal.REASON);
            assertEquals("appFee", ItemAugmentationRefusal.APP_FEE);
            assertEquals("gameFee", ItemAugmentationRefusal.GAME_FEE);
        }

        private List<String> names(Enum<?>[] values) {
            String[] actual = new String[values.length];
            for (int i = 0; i < values.length; i++) {
                actual[i] = values[i].name();
            }
            return Arrays.asList(actual);
        }
    }
}
