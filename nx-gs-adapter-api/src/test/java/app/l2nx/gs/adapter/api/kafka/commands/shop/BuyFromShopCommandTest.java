package app.l2nx.gs.adapter.api.kafka.commands.shop;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.domain.item.ItemSnapshot;
import app.l2nx.gs.adapter.api.domain.shop.PointsType;
import app.l2nx.gs.adapter.api.domain.shop.ShopIngredient;
import app.l2nx.gs.adapter.api.domain.shop.ShopType;
import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.PaidLine;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ReceivedLine;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopPurchaseRefusalReason;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class BuyFromShopCommandTest {

    private static final Instant DEADLINE = Instant.parse("2026-12-14T12:00:30Z");
    private static final UUID KEY = UUID.fromString("0b3c9e7a-1f2d-5a40-8c61-7e9d2b4f6a13");
    private static final ShopIngredient ADENA = ShopIngredient.builder()
            .itemTemplateId(57)
            .count(12_000L)
            .consumed(true)
            .build();
    private static final ItemSnapshot SWORD = ItemSnapshot.builder()
            .itemId(268_512_400L)
            .itemTemplateId(1_538L)
            .count(1L)
            .build();
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    Instant.class, (JsonSerializer<Instant>) (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(
                    Instant.class, (JsonDeserializer<Instant>) (json, type, ctx) -> Instant.parse(json.getAsString()))
            .create();

    private static BuyFromShopCommand.Builder command() {
        return BuyFromShopCommand.builder()
                .characterId(268_481_234L)
                .shopType(ShopType.MULTISELL)
                .shopId(1_001)
                .entryId(3L)
                .count(2L)
                .expectedIngredients(Collections.singletonList(ADENA))
                .appFeePercent(5)
                .acceptedAppFee(Fee.of(57, 1_200L))
                .acceptedGameFee(Fee.of(57, 300L))
                .ownerVerified(true)
                .deadline(DEADLINE)
                .idempotencyKey(KEY)
                .initiator(TestInitiators.USER);
    }

    private static BuyFromShopResult.Builder result() {
        return BuyFromShopResult.builder()
                .paid(Arrays.asList(
                        PaidLine.builder()
                                .item(ItemSnapshot.builder()
                                        .itemId(268_512_001L)
                                        .itemTemplateId(57L)
                                        .build())
                                .count(24_000L)
                                .build(),
                        PaidLine.builder()
                                .pointsType(PointsType.FAME)
                                .count(10L)
                                .build()))
                .appFee(Fee.of(57, 1_200L))
                .gameFee(Fee.of(57, 300L))
                .received(Collections.singletonList(
                        ReceivedLine.builder().item(SWORD).count(2L).build()));
    }

    static Stream<Arguments> invalid() {
        return Stream.of(
                invalid("characterId 0", () -> command().characterId(0).build()),
                invalid("shopId 0", () -> command().shopId(0).build()),
                invalid("entryId negative", () -> command().entryId(-1).build()),
                invalid("count 0", () -> command().count(0).build()),
                invalid("null shopType", () -> command().shopType(null).build()),
                invalid(
                        "null expectedIngredients",
                        () -> command().expectedIngredients(null).build()),
                invalid(
                        "empty expectedIngredients",
                        () -> command()
                                .expectedIngredients(Collections.<ShopIngredient>emptyList())
                                .build()),
                invalid(
                        "null element in expectedIngredients",
                        () -> command()
                                .expectedIngredients(Collections.<ShopIngredient>singletonList(null))
                                .build()),
                invalid(
                        "null appFeePercent",
                        () -> command().appFeePercent(null).build()),
                invalid(
                        "negative appFeePercent",
                        () -> command().appFeePercent(-1).build()),
                invalid("null deadline", () -> command().deadline(null).build()),
                invalid(
                        "null idempotencyKey",
                        () -> command().idempotencyKey(null).build()),
                invalid("null initiator", () -> command().initiator(null).build()),
                invalid("result with null paid", () -> result().paid(null).build()),
                invalid(
                        "result with null received",
                        () -> result().received(null).build()),
                invalid(
                        "paid line with neither item nor points",
                        () -> PaidLine.builder().count(1L).build()),
                invalid(
                        "paid line with item and points",
                        () -> PaidLine.builder()
                                .item(SWORD)
                                .pointsType(PointsType.FAME)
                                .count(1L)
                                .build()),
                invalid(
                        "paid line count 0",
                        () -> PaidLine.builder().item(SWORD).count(0L).build()),
                invalid(
                        "received line without item",
                        () -> ReceivedLine.builder().count(1L).build()),
                invalid(
                        "received line count 0",
                        () -> ReceivedLine.builder().item(SWORD).count(0L).build()));
    }

    private static Arguments invalid(String name, Executable build) {
        return Arguments.of(name, build);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalid")
    void build_shouldReject_whenAContractRuleIsBroken(String name, Executable build) {
        assertThrows(RuntimeException.class, build);
    }

    @Nested
    class Command {

        @Test
        void build_shouldAccept_whenNoFeeWasShownOrCharged() {
            BuyFromShopCommand actual = command()
                    .appFeePercent(0)
                    .acceptedAppFee(null)
                    .acceptedGameFee(null)
                    .build();

            assertEquals(Integer.valueOf(0), actual.getAppFeePercent());
            assertNull(actual.getAcceptedAppFee());
            assertNull(actual.getAcceptedGameFee());
        }

        @Test
        void build_shouldAccept_whenEntryIdIsZero() {
            assertEquals(0L, command().entryId(0L).build().getEntryId());
        }

        @Test
        void gson_shouldRoundtripAllFields() {
            BuyFromShopCommand expected = command().build();

            assertEquals(268_481_234L, expected.getCharacterId());
            assertEquals(ShopType.MULTISELL, expected.getShopType());
            assertEquals(1_001, expected.getShopId());
            assertEquals(3L, expected.getEntryId());
            assertEquals(2L, expected.getCount());
            assertEquals(Collections.singletonList(ADENA), expected.getExpectedIngredients());
            assertEquals(Integer.valueOf(5), expected.getAppFeePercent());
            assertEquals(Fee.of(57, 1_200L), expected.getAcceptedAppFee());
            assertEquals(Fee.of(57, 300L), expected.getAcceptedGameFee());
            assertTrue(expected.isOwnerVerified());
            assertTrue(expected.ownerScoped());
            assertEquals(DEADLINE, expected.getDeadline());
            assertEquals(KEY, expected.getIdempotencyKey());
            assertEquals(TestInitiators.USER, expected.getInitiator());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), BuyFromShopCommand.class));
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(BuyFromShopCommand.class).verify();
        }
    }

    @Nested
    class Result {

        @Test
        void gson_shouldRoundtripAllFields() {
            BuyFromShopResult expected = result().build();

            assertEquals(2, expected.getPaid().size());
            assertNull(expected.getPaid().get(1).getItem());
            assertEquals(PointsType.FAME, expected.getPaid().get(1).getPointsType());
            assertEquals(Fee.of(57, 1_200L), expected.getAppFee());
            assertEquals(Fee.of(57, 300L), expected.getGameFee());
            assertEquals(SWORD, expected.getReceived().get(0).getItem());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), BuyFromShopResult.class));
        }

        @Test
        void build_shouldAccept_whenNoFeeAndNothingRolled() {
            BuyFromShopResult actual = result().appFee(null)
                    .gameFee(null)
                    .received(Collections.<ReceivedLine>emptyList())
                    .build();

            assertNull(actual.getAppFee());
            assertNull(actual.getGameFee());
            assertEquals(Collections.emptyList(), actual.getReceived());
        }

        @Test
        void build_shouldAccept_whenNothingWasTaken() {
            BuyFromShopResult actual = result().paid(Collections.<PaidLine>emptyList())
                    .appFee(null)
                    .build();

            assertEquals(Collections.emptyList(), actual.getPaid());
        }

        @Test
        void lists_shouldBeUnmodifiable() {
            List<ReceivedLine> received = result().build().getReceived();

            assertThrows(UnsupportedOperationException.class, () -> received.add(null));
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(BuyFromShopResult.class).verify();
            EqualsVerifier.forClass(PaidLine.class).verify();
            EqualsVerifier.forClass(ReceivedLine.class).verify();
        }
    }

    @Nested
    class Refusal {

        @Test
        void reasons_shouldMatchTheContractedSet() {
            Set<String> expected = new HashSet<String>(Arrays.asList(
                    "CHARACTER_ONLINE",
                    "RECENTLY_LOGGED_OUT",
                    "LOGIN_IN_PROGRESS",
                    "CHARACTER_IN_APP_SESSION",
                    "NO_HEADLESS_SESSION",
                    "STORE_OR_TRADE_OPEN",
                    "ACTIONS_DISABLED",
                    "SHOP_NOT_FOUND",
                    "ENTRY_NOT_FOUND",
                    "PRICE_CHANGED",
                    "INSUFFICIENT_FEE",
                    "GAME_FEE_REQUIRED",
                    "NOT_ENOUGH_ADENA",
                    "NOT_ENOUGH_ITEMS",
                    "STOCK_EXHAUSTED",
                    "LIMIT_REACHED",
                    "INVENTORY_FULL",
                    "STACK_LIMIT",
                    "COUNT_TOO_LARGE",
                    "CHARACTER_BANNED",
                    "CHARACTER_JAILED",
                    "NEGATIVE_REPUTATION",
                    "TRANSACTIONS_FORBIDDEN",
                    "ITEM_LOCKED"));
            Set<String> actual = new HashSet<String>();
            for (ShopPurchaseRefusalReason reason : ShopPurchaseRefusalReason.values()) {
                actual.add(reason.name());
            }

            assertEquals(expected, actual);
        }

        @Test
        void extensionKeys_shouldBeTheWireNames() {
            assertEquals("reason", BuyFromShopRefusal.REASON);
            assertEquals("appFee", BuyFromShopRefusal.APP_FEE);
            assertEquals("gameFee", BuyFromShopRefusal.GAME_FEE);
        }
    }
}
