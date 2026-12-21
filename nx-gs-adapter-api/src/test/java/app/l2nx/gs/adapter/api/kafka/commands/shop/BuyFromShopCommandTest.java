package app.l2nx.gs.adapter.api.kafka.commands.shop;

import static org.junit.jupiter.api.Assertions.assertThrows;

import app.l2nx.gs.adapter.api.domain.item.ItemSnapshot;
import app.l2nx.gs.adapter.api.domain.shop.PointsType;
import app.l2nx.gs.adapter.api.domain.shop.ShopIngredient;
import app.l2nx.gs.adapter.api.domain.shop.ShopOpenerType;
import app.l2nx.gs.adapter.api.domain.shop.ShopType;
import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.PaidLine;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ReceivedLine;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopClick;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopOpener;
import java.time.Instant;
import java.util.Collections;
import java.util.UUID;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class BuyFromShopCommandTest {

    private static final ItemSnapshot SWORD = ItemSnapshot.builder()
            .itemId(268_512_400L)
            .itemTemplateId(1_538L)
            .count(1L)
            .build();

    private static BuyFromShopCommand.Builder command() {
        return BuyFromShopCommand.builder()
                .characterId(268_481_234L)
                .opener(new ShopOpener(ShopOpenerType.COMMUNITY_BOARD, null))
                .path(Collections.<ShopClick>emptyList())
                .shopType(ShopType.MULTISELL)
                .shopId(1_001)
                .entryId(3L)
                .amount(2L)
                .expectedIngredients(Collections.singletonList(new ShopIngredient(57, null, 12_000L, null, true)))
                .deadline(Instant.parse("2026-12-14T12:00:30Z"))
                .idempotencyKey(UUID.fromString("0b3c9e7a-1f2d-5a40-8c61-7e9d2b4f6a13"))
                .initiator(TestInitiators.USER);
    }

    static Stream<Arguments> invalid() {
        return Stream.of(
                invalid("blank locale", () -> command().locale(" ").build()),
                invalid("amount 0", () -> command().amount(0).build()),
                invalid(
                        "empty expectedIngredients",
                        () -> command()
                                .expectedIngredients(Collections.<ShopIngredient>emptyList())
                                .build()),
                invalid(
                        "path of 9 clicks",
                        () -> command()
                                .path(Collections.nCopies(9, new ShopClick(0, "Back", null)))
                                .build()),
                invalid(
                        "paid line with neither item nor points",
                        () -> PaidLine.builder().count(1L).build()),
                invalid(
                        "paid line with item and points",
                        () -> PaidLine.builder()
                                .item(SWORD)
                                .pointsType(PointsType.FAME)
                                .count(1L)
                                .build()));
    }

    private static Arguments invalid(String name, Executable build) {
        return Arguments.of(name, build);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalid")
    void build_shouldReject_whenAContractRuleIsBroken(String name, Executable build) {
        assertThrows(IllegalArgumentException.class, build);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(classes = {BuyFromShopCommand.class, BuyFromShopResult.class, PaidLine.class, ReceivedLine.class})
    void equals_shouldFollowTheContract(Class<?> type) {
        EqualsVerifier.forClass(type).verify();
    }
}
