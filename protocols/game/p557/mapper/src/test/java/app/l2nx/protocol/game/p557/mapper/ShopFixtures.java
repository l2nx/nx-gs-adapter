/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import static app.l2nx.protocol.game.p557.mapper.PacketFixtures.bytes;
import static app.l2nx.protocol.game.p557.mapper.PacketFixtures.written;
import static org.assertj.core.api.Assertions.assertThat;

import app.l2nx.gs.adapter.api.domain.shop.PointsType;
import app.l2nx.gs.adapter.api.domain.shop.ShopIngredient;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopClick;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopRefusalReason;
import app.l2nx.protocol.game.p557.clientpackets.GameClientPacket;
import app.l2nx.protocol.game.p557.serverpackets.Item;
import app.l2nx.protocol.game.p557.serverpackets.SExBuySellList;
import app.l2nx.protocol.game.p557.serverpackets.SMultiSellList;
import app.l2nx.protocol.game.p557.serverpackets.SMultiSellList.Details;
import app.l2nx.protocol.game.p557.serverpackets.SMultiSellList.Entry;
import app.l2nx.protocol.game.p557.serverpackets.SMultiSellList.Ingredient;
import app.l2nx.protocol.game.p557.serverpackets.SMultiSellList.Product;
import app.l2nx.protocol.game.p557.serverpackets.SNpcHtmlMessage;
import app.l2nx.protocol.game.p557.serverpackets.SShowBoard;
import app.l2nx.protocol.game.p557.serverpackets.SSystemMsg;
import app.l2nx.protocol.game.scenario.Step;
import java.util.Arrays;
import java.util.List;

final class ShopFixtures {
    static final int NPC = 0x4a000101;
    static final int MULTISELL = 20001;
    static final int BUY_LIST = 3000100;
    static final int ADENA = 57;
    static final int POTION = 1835;
    static final int SWORD = 2;

    private static final Details PLAIN = new Details(
            new Item.Augmentation(0, 0, 0),
            new Item.Attribute(0, 0, List.of(0, 0, 0, 0, 0, 0)),
            new Item.Ensoul(List.of(), List.of()));

    private ShopFixtures() {}

    static byte[] npcDialog(String html) {
        return bytes(new SNpcHtmlMessage(NPC, html, 0, 0, 0));
    }

    static byte[] board(String content) {
        return bytes(new SShowBoard(content != null, List.of("", "", "", "", "", "", "", ""), content));
    }

    static byte[] multisell(Entry... entries) {
        return multisell(1, true, entries);
    }

    static byte[] multisell(int page, boolean finished, Entry... entries) {
        return bytes(multisell(page, finished, false, entries));
    }

    static byte[] chanceMultisell(Entry... entries) {
        return bytes(multisell(1, true, true, entries));
    }

    private static SMultiSellList multisell(int page, boolean finished, boolean withChances, Entry... entries) {
        return SMultiSellList.builder()
                .listId(MULTISELL)
                .page(page)
                .finished(finished)
                .pageSize(40)
                .withChances(withChances)
                .entries(List.of(entries))
                .build();
    }

    static Entry entry(int entryId, Product product, Ingredient... ingredients) {
        return entry(entryId, List.of(product), ingredients);
    }

    static Entry entry(int entryId, List<Product> products, Ingredient... ingredients) {
        return new Entry(entryId, true, 0, PLAIN, products, List.of(ingredients));
    }

    static Entry upgrade(int entryId, int enchantLevel, Item.Augmentation augmentation) {
        final Details details = new Details(augmentation, PLAIN.attribute(), PLAIN.ensoul());
        return new Entry(
                entryId, false, enchantLevel, details, List.of(product(SWORD, 1)), List.of(ingredient(ADENA, 100)));
    }

    static Product product(int itemId, long count) {
        return Product.builder()
                .itemId(itemId)
                .count(count)
                .chanceMicroPercent(100_000_000)
                .details(PLAIN)
                .build();
    }

    static Ingredient ingredient(int itemId, long count) {
        return ingredient(itemId, count, 0);
    }

    static Ingredient ingredient(int itemId, long count, int enchantLevel) {
        return new Ingredient(itemId, 0, count, enchantLevel, PLAIN);
    }

    static byte[] buyList(SExBuySellList.Product... products) {
        return bytes(new SExBuySellList.Buy(1_000_000, BUY_LIST, 17, products.length, List.of(products)));
    }

    static SExBuySellList.Product sold(int itemId, long stock, long price) {
        return new SExBuySellList.Product(item(0, itemId, stock).build(), price);
    }

    static byte[] sellList(boolean done) {
        return bytes(new SExBuySellList.Sell(17, List.of(), List.of(), done));
    }

    static Item.ItemBuilder item(int objectId, int itemId, long count) {
        return Item.builder()
                .objectId(objectId)
                .itemId(itemId)
                .count(count)
                .timeSec(-9999)
                .available(true);
    }

    static byte[] message(int id) {
        return bytes(new SSystemMsg(id));
    }

    static ShopIngredient price(int itemTemplateId, long count) {
        return new ShopIngredient(itemTemplateId, null, count, null, true);
    }

    static ShopIngredient price(PointsType pointsType, long count) {
        return new ShopIngredient(null, pointsType, count, null, true);
    }

    static ShopClick click(int number, String label) {
        return new ShopClick(number, label, null);
    }

    /** The runner's part of a request: every reply waits, then the server has nothing more to say. */
    static <R> Step<R, ShopRefusalReason> answer(ShopPathScenario<R> scenario, byte[]... replies) {
        Arrays.stream(replies)
                .forEach(reply -> assertThat(scenario.onPacket(reply)).isEqualTo(new Step.Wait<>()));
        return scenario.noMoreReplies();
    }

    static void assertSends(Step<?, ?> step, GameClientPacket expected) {
        assertThat(step)
                .isInstanceOfSatisfying(
                        Step.Send.class,
                        send -> assertThat(send.packets()).singleElement().isEqualTo(written(expected::encode)));
    }

    static void assertRefused(Step<?, ?> step, ShopRefusalReason expected) {
        assertThat(step).isEqualTo(new Step.Refused<>(expected));
    }
}
