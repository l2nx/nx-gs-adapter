/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import static app.l2nx.protocol.game.p557.mapper.ItemUseFixtures.update;
import static app.l2nx.protocol.game.p557.mapper.PacketFixtures.INITIATOR;
import static app.l2nx.protocol.game.p557.mapper.PacketFixtures.bytes;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.ADENA;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.BUY_LIST;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.MULTISELL;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.NPC;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.POTION;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.SWORD;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.answer;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.assertRefused;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.assertSends;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.buyList;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.click;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.entry;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.ingredient;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.item;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.message;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.multisell;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.npcDialog;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.price;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.product;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.sellList;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.sold;
import static app.l2nx.protocol.game.p557.mapper.ShopFixtures.upgrade;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import app.l2nx.gs.adapter.api.domain.shop.PointsType;
import app.l2nx.gs.adapter.api.domain.shop.ShopIngredient;
import app.l2nx.gs.adapter.api.domain.shop.ShopOpenerType;
import app.l2nx.gs.adapter.api.domain.shop.ShopType;
import app.l2nx.gs.adapter.api.kafka.commands.shop.BuyFromShopCommand;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopOpener;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopRefusalReason;
import app.l2nx.protocol.game.p557.clientpackets.CBuyItem;
import app.l2nx.protocol.game.p557.clientpackets.CMultiSellChoose;
import app.l2nx.protocol.game.p557.serverpackets.Item;
import app.l2nx.protocol.game.p557.serverpackets.SActionFail;
import app.l2nx.protocol.game.p557.serverpackets.SInventoryUpdate.Change;
import app.l2nx.protocol.game.p557.serverpackets.SInventoryUpdate.ChangeType;
import app.l2nx.protocol.game.p557.serverpackets.SItemlist;
import app.l2nx.protocol.game.p557.serverpackets.SMultiSellList;
import app.l2nx.protocol.game.scenario.BuyFromShopOutcome;
import app.l2nx.protocol.game.scenario.BuyFromShopOutcome.Paid;
import app.l2nx.protocol.game.scenario.BuyFromShopOutcome.Received;
import app.l2nx.protocol.game.scenario.Step;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class BuyFromShopScenarioTest {
    private static final int ENTRY = 7;
    private static final int ADENA_STACK = 0x10000005;
    private static final int POTION_STACK = 0x10000006;
    private static final int OLD_SWORD = 0x10000007;
    private static final int NEW_SWORD = 0x10000008;
    private static final Map<Integer, Long> BEFORE = Map.of(ADENA_STACK, 1_000L, POTION_STACK, 10L, OLD_SWORD, 1L);

    @Nested
    class EntryCheck {
        @Test
        void onPacket_shouldChooseTheEntryAsTheServerListedIt() {
            final BuyFromShopScenario scenario = started(command());

            assertSends(
                    scenario.onPacket(multisell(
                            entry(1, product(POTION, 1), ingredient(ADENA, 1)),
                            upgrade(ENTRY, 16, new Item.Augmentation(24001, 24002, 24003)))),
                    CMultiSellChoose.builder()
                            .listId(MULTISELL)
                            .entryId(ENTRY)
                            .amount(3)
                            .enchantLevel(16)
                            .option1Id(24001)
                            .option2Id(24002)
                            .option3Id(24003)
                            .build());
        }

        @Test
        void onPacket_shouldBuyTheProductOfABuyList() {
            final BuyFromShopScenario scenario = started(fromBuyList());

            assertSends(
                    scenario.onPacket(buyList(sold(736, 0, 440), sold(POTION, 0, 100))),
                    new CBuyItem(BUY_LIST, List.of(new CBuyItem.Line(POTION, 3))));
        }

        @Test
        void onPacket_shouldBuy_whateverTheAppKnowsOfAnIngredientThatIsOnlyHeld() {
            final BuyFromShopScenario scenario =
                    started(command().expectedIngredients(List.of(new ShopIngredient(ADENA, null, 100, null, false))));

            assertThat(scenario.onPacket(multisell(entry(ENTRY, product(POTION, 1), ingredient(ADENA, 100)))))
                    .isInstanceOf(Step.Send.class);
        }

        @Test
        void onPacket_shouldRefuse_whenTheSumOfTheLinesOverflowsToThePrice() {
            assertPriceChanged(
                    command()
                            .expectedIngredients(List.of(
                                    price(ADENA, 102), price(ADENA, Long.MAX_VALUE), price(ADENA, Long.MAX_VALUE))),
                    entry(ENTRY, product(POTION, 1), ingredient(ADENA, 100)));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("otherIngredients")
        void onPacket_shouldRefuse_whenTheIngredientsDiffer(String name, SMultiSellList.Ingredient... live) {
            assertPriceChanged(command(), entry(ENTRY, product(POTION, 1), live));
        }

        static Stream<Arguments> otherIngredients() {
            return Stream.of(
                    otherIngredients("another count", ingredient(ADENA, 101)),
                    otherIngredients("another enchant", ingredient(ADENA, 100, 1)),
                    otherIngredients("one more", ingredient(ADENA, 100), ingredient(SWORD, 1)));
        }

        private static Arguments otherIngredients(String name, SMultiSellList.Ingredient... live) {
            return Arguments.of(name, live);
        }

        @ParameterizedTest(name = "{0} {1}, entry {2}")
        @CsvSource({"MULTISELL, 20001, 8", "MULTISELL, 20002, 7", "BUY_LIST, 20001, 7"})
        void onPacket_shouldRefuse_whenTheEntryOrTheShopIsAnother(ShopType shopType, int shopId, long entryId) {
            assertPriceChanged(
                    command().shopType(shopType).shopId(shopId).entryId(entryId),
                    entry(ENTRY, product(POTION, 1), ingredient(ADENA, 100)));
        }

        @Test
        void noMoreReplies_shouldRefuse_whenThePathEndsWithADialog() {
            assertRefused(
                    answer(started(command()), npcDialog("<html><body>Closed</body></html>")),
                    ShopRefusalReason.PRICE_CHANGED);
        }

        private static void assertPriceChanged(BuyFromShopCommand.Builder command, SMultiSellList.Entry entry) {
            assertRefused(started(command).onPacket(multisell(entry)), ShopRefusalReason.PRICE_CHANGED);
        }
    }

    @Nested
    class Purchase {
        @Test
        void noMoreReplies_shouldTellWhatWasTakenAndGiven() {
            final BuyFromShopScenario scenario = started(command()
                    .expectedIngredients(
                            List.of(price(ADENA, 100), price(SWORD, 1), price(PointsType.CLAN_REPUTATION, 50))));
            scenario.onPacket(multisell(entry(
                    ENTRY,
                    List.of(product(SWORD, 1), product(POTION, 5)),
                    ingredient(ADENA, 100),
                    ingredient(SWORD, 1),
                    ingredient(-200, 50))));

            assertDone(
                    answer(
                            scenario,
                            modified(ADENA_STACK, ADENA, 700),
                            update(new Change(
                                    ChangeType.REMOVED,
                                    item(OLD_SWORD, SWORD, 1).build())),
                            update(new Change(
                                    ChangeType.ADDED, item(NEW_SWORD, SWORD, 1).build())),
                            modified(POTION_STACK, POTION, 25),
                            itemList(
                                    item(ADENA_STACK, ADENA, 700).build(),
                                    item(NEW_SWORD, SWORD, 1).enchantLevel(4).build(),
                                    item(POTION_STACK, POTION, 25).build())),
                    List.of(
                            new Paid(ADENA, null, 300),
                            new Paid(SWORD, null, 1),
                            new Paid(null, PointsType.CLAN_REPUTATION, 150)),
                    List.of(new Received(SWORD, 4, 1), new Received(POTION, null, 15)));
        }

        @Test
        void noMoreReplies_shouldTellTheDifference_whenTheSameStackIsTakenAndGiven() {
            assertDone(
                    answer(
                            bought(product(POTION, 5), ingredient(POTION, 2)),
                            modified(POTION_STACK, POTION, 4),
                            modified(POTION_STACK, POTION, 19)),
                    List.of(),
                    List.of(new Received(POTION, null, 9)));
        }

        @Test
        void noMoreReplies_shouldBeDone_whenABuyListGivesItsProduct() {
            final BuyFromShopScenario scenario = started(fromBuyList());
            scenario.onPacket(buyList(sold(POTION, 0, 100)));

            assertDone(
                    answer(
                            scenario,
                            modified(ADENA_STACK, ADENA, 700),
                            modified(POTION_STACK, POTION, 13),
                            sellList(true)),
                    List.of(new Paid(ADENA, null, 300)),
                    List.of(new Received(POTION, null, 3)));
        }

        @Test
        void noMoreReplies_shouldThrow_whenABuyListTakesThePriceAndTheLastPieceWentToAnother() {
            final BuyFromShopScenario scenario = started(fromBuyList());
            scenario.onPacket(buyList(sold(POTION, 1, 100)));

            assertThatIllegalStateException()
                    .isThrownBy(() -> answer(scenario, modified(ADENA_STACK, ADENA, 700), sellList(true)));
        }

        @Test
        void noMoreReplies_shouldBeDone_whenOnlyPointsAreGiven() {
            assertDone(
                    answer(
                            bought(product(-300, 5), ingredient(ADENA, 100)),
                            modified(ADENA_STACK, ADENA, 700),
                            itemList(item(ADENA_STACK, ADENA, 700).build())),
                    List.of(new Paid(ADENA, null, 300)),
                    List.of());
        }

        @Test
        void noMoreReplies_shouldCountFromThePurchase_whenAClickOfThePathCostAdena() {
            final BuyFromShopScenario scenario = started(command().path(List.of(click(0, "Shop"))));
            answer(scenario, npcDialog("<a action=\"bypass -h 1\">Shop</a>"));
            scenario.onPacket(modified(ADENA_STACK, ADENA, 900));
            scenario.onPacket(multisell(entry(ENTRY, product(POTION, 1), ingredient(ADENA, 100))));

            assertDone(
                    answer(scenario, modified(ADENA_STACK, ADENA, 600), modified(POTION_STACK, POTION, 13)),
                    List.of(new Paid(ADENA, null, 300)),
                    List.of(new Received(POTION, null, 3)));
        }

        @ParameterizedTest(name = "message {0}: {1}")
        @CsvSource({"279, NOT_ENOUGH_ITEMS", "2961, NOT_ENOUGH_ITEMS", "129, INVENTORY_FULL", "422, INVENTORY_FULL"})
        void noMoreReplies_shouldRefuse_whenTheServerNamesTheReason(int message, ShopRefusalReason expected) {
            assertRefused(
                    answer(
                            bought(product(POTION, 1), ingredient(ADENA, 100)),
                            message(message),
                            bytes(new SActionFail(0))),
                    expected);
        }

        @Test
        void noMoreReplies_shouldBeUnanswered_whenNothingTellsOfThePurchase() {
            final BuyFromShopScenario scenario = started(fromBuyList());
            scenario.onPacket(buyList(sold(POTION, 0, 100)));

            // The second half of the shop that has just opened.
            assertThat(answer(scenario, sellList(false))).isEqualTo(new Step.Unanswered<>(null));
        }

        @Test
        void noMoreReplies_shouldThrow_whenThePriceIsTakenAndNothingIsGiven() {
            final BuyFromShopScenario scenario = bought(product(POTION, 1), ingredient(ADENA, 100));

            assertThatIllegalStateException()
                    .isThrownBy(() -> answer(scenario, modified(ADENA_STACK, ADENA, 700), message(351)));
        }

        private static BuyFromShopScenario bought(
                SMultiSellList.Product product, SMultiSellList.Ingredient ingredient) {
            final BuyFromShopScenario scenario =
                    started(command().expectedIngredients(List.of(price(ingredient.itemId(), ingredient.count()))));
            assertThat(scenario.onPacket(multisell(entry(ENTRY, product, ingredient))))
                    .isInstanceOf(Step.Send.class);
            return scenario;
        }

        private static byte[] modified(int objectId, int itemId, long count) {
            return update(new Change(
                    ChangeType.MODIFIED, item(objectId, itemId, count).build()));
        }

        private static byte[] itemList(Item... items) {
            return bytes(new SItemlist.Page(items.length, List.of(items)));
        }

        private static void assertDone(
                Step<BuyFromShopOutcome, ShopRefusalReason> step, List<Paid> paid, List<Received> received) {
            assertThat(step).isEqualTo(new Step.Done<>(new BuyFromShopOutcome(paid, received)));
        }
    }

    private static BuyFromShopScenario started(BuyFromShopCommand.Builder command) {
        final BuyFromShopScenario scenario = new BuyFromShopScenario(command.build(), NPC, bypass -> null, BEFORE);
        scenario.start();
        return scenario;
    }

    private static BuyFromShopCommand.Builder fromBuyList() {
        return command().shopType(ShopType.BUY_LIST).shopId(BUY_LIST).entryId(POTION);
    }

    private static BuyFromShopCommand.Builder command() {
        return BuyFromShopCommand.builder()
                .characterId(1)
                .opener(new ShopOpener(ShopOpenerType.NPC, 30_047))
                .path(List.of())
                .shopType(ShopType.MULTISELL)
                .shopId(MULTISELL)
                .entryId(ENTRY)
                .amount(3)
                .expectedIngredients(List.of(price(ADENA, 100)))
                .deadline(Instant.EPOCH)
                .idempotencyKey(new UUID(0, 1))
                .initiator(INITIATOR);
    }
}
