/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.gs.adapter.api.domain.shop.ShopIngredient;
import app.l2nx.gs.adapter.api.domain.shop.ShopType;
import app.l2nx.gs.adapter.api.kafka.commands.shop.BuyFromShopCommand;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopEntrySnapshot;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopRefusalReason;
import app.l2nx.protocol.game.html.L2Html;
import app.l2nx.protocol.game.p557.clientpackets.CBuyItem;
import app.l2nx.protocol.game.p557.clientpackets.CMultiSellChoose;
import app.l2nx.protocol.game.p557.clientpackets.GameClientPacket;
import app.l2nx.protocol.game.p557.serverpackets.GameServerOpcode;
import app.l2nx.protocol.game.p557.serverpackets.Item;
import app.l2nx.protocol.game.p557.serverpackets.SInventoryUpdate;
import app.l2nx.protocol.game.p557.serverpackets.SInventoryUpdate.ChangeType;
import app.l2nx.protocol.game.p557.serverpackets.SItemlist;
import app.l2nx.protocol.game.p557.serverpackets.SMultiSellList;
import app.l2nx.protocol.game.p557.serverpackets.SSystemMsg;
import app.l2nx.protocol.game.scenario.BuyFromShopOutcome;
import app.l2nx.protocol.game.scenario.BuyFromShopOutcome.Paid;
import app.l2nx.protocol.game.scenario.BuyFromShopOutcome.Received;
import app.l2nx.protocol.game.scenario.OpenShopOutcome;
import app.l2nx.protocol.game.scenario.Step;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * What was paid and received is the difference of the inventory: servers name neither.
 */
public final class BuyFromShopScenario extends ShopPathScenario<BuyFromShopOutcome> {
    private final BuyFromShopCommand command;
    private final Map<Integer, Long> countsBefore;
    /** Items the purchase changed, each as the server showed it last; a removed one has the count 0. */
    private final Map<Integer, Item> changed = new LinkedHashMap<>();

    private @Nullable ShopEntrySnapshot chosen;
    /**
     * A multisell may give no item at all: points, or a roll with nothing in it. A buy list always gives its product, and
     * a server that sold the last piece to another buyer still closes the list as after a purchase.
     */
    private boolean confirmed;

    private @Nullable ShopRefusalReason told;

    /**
     * @param npcObjectId the NPC the runner has targeted, {@code null} to open the Community Board
     * @param clickAllowed asked with the exact bypass right before a click is sent
     * @param countsBefore pieces of every inventory item by its object id, read just before {@link #start()}
     */
    public BuyFromShopScenario(
            BuyFromShopCommand command,
            @Nullable Integer npcObjectId,
            Predicate<String> clickAllowed,
            Map<Integer, Long> countsBefore) {
        super(command.getPath(), npcObjectId, clickAllowed);
        this.command = command;
        this.countsBefore = new HashMap<>(countsBefore);
    }

    @Override
    public Step<BuyFromShopOutcome, ShopRefusalReason> onPacket(byte[] packet) {
        if (chosen == null) {
            return super.onPacket(packet);
        }
        final ByteBuf body = Unpooled.wrappedBuffer(packet);
        onPurchaseReply(body.readUnsignedByte(), body);
        return new Step.Wait<>();
    }

    @Override
    public Step<BuyFromShopOutcome, ShopRefusalReason> noMoreReplies() {
        return chosen == null ? super.noMoreReplies() : endOf(chosen);
    }

    @Override
    Step<BuyFromShopOutcome, ShopRefusalReason> onPathReply(int opcode, ByteBuf body) {
        if (opcode == GameServerOpcode.INVENTORY_UPDATE.opcode()) {
            // A click may cost items too: they are not the price of the entry.
            items(SInventoryUpdate.read(body)).forEach(item -> countsBefore.put(item.objectId(), item.count()));
        }
        return super.onPathReply(opcode, body);
    }

    @Override
    Step<BuyFromShopOutcome, ShopRefusalReason> onShop(OpenShopOutcome.Shop shop) {
        final ShopEntrySnapshot entry = shop.entries().stream()
                .filter(live -> live.getEntryId() == command.getEntryId())
                .findFirst()
                .orElse(null);
        if ((shop.shopType() != command.getShopType())
                || (shop.shopId() != command.getShopId())
                || (entry == null)
                || !amounts(entry.getIngredients()).equals(amounts(command.getExpectedIngredients()))) {
            return refused(ShopRefusalReason.PRICE_CHANGED);
        }
        chosen = entry;
        return ClientPackets.send(purchase());
    }

    @Override
    Step<BuyFromShopOutcome, ShopRefusalReason> onLastDialog(L2Html dialog) {
        return refused(ShopRefusalReason.PRICE_CHANGED);
    }

    private GameClientPacket purchase() {
        if (command.getShopType() == ShopType.BUY_LIST) {
            final int itemId = Math.toIntExact(command.getEntryId());
            return new CBuyItem(command.getShopId(), List.of(new CBuyItem.Line(itemId, command.getAmount())));
        }
        final SMultiSellList.Entry entry = listed(command.getEntryId());
        final Item.Augmentation augmentation = entry.details().augmentation();
        return CMultiSellChoose.builder()
                .listId(command.getShopId())
                .entryId(entry.entryId())
                .amount(command.getAmount())
                .enchantLevel(entry.enchantLevel())
                .option1Id(augmentation.option1Id())
                .option2Id(augmentation.option2Id())
                .option3Id(augmentation.option3Id())
                .build();
    }

    private void onPurchaseReply(int opcode, ByteBuf body) {
        if (opcode == GameServerOpcode.INVENTORY_UPDATE.opcode()) {
            items(SInventoryUpdate.read(body)).forEach(item -> changed.put(item.objectId(), item));
        } else if (opcode == GameServerOpcode.SYSTEM_MSG.opcode()) {
            final ShopRefusalReason reason =
                    ShopMessages.reasonOf(SSystemMsg.read(body).id());
            told = reason == null ? told : reason;
        } else if ((command.getShopType() == ShopType.MULTISELL)
                && (opcode == GameServerOpcode.ITEMLIST.opcode())
                && (SItemlist.read(body) instanceof SItemlist.Page page)) {
            // Only an exchange resends the whole inventory; a new item gets its enchant after its update, so read it
            // here.
            confirmed = true;
            page.items().forEach(item -> changed.computeIfPresent(item.objectId(), (id, last) -> item));
        }
    }

    private Step<BuyFromShopOutcome, ShopRefusalReason> endOf(ShopEntrySnapshot entry) {
        final Map<Integer, Long> taken = new LinkedHashMap<>();
        final Map<Received, Long> given = new LinkedHashMap<>();
        for (Item item : changed.values()) {
            final long difference = item.count() - countsBefore.getOrDefault(item.objectId(), 0L);
            if (difference < 0) {
                taken.merge(item.itemId(), -difference, Long::sum);
            } else if (difference > 0) {
                given.merge(new Received(item.itemId(), enchant(item.enchantLevel()), 1), difference, Long::sum);
            }
        }
        final boolean productGiven = given.keySet().stream()
                .anyMatch(received -> entry.getProducts().stream()
                        .anyMatch(product ->
                                Integer.valueOf(received.itemTemplateId()).equals(product.getItemTemplateId())));
        if (confirmed || productGiven) {
            return new Step.Done<>(new BuyFromShopOutcome(paid(entry, taken), received(given)));
        }
        if (!taken.isEmpty()) {
            throw new IllegalStateException("The server took items and did not confirm the purchase");
        }
        return told == null ? new Step.Unanswered<>(null) : refused(told);
    }

    private List<Paid> paid(ShopEntrySnapshot entry, Map<Integer, Long> taken) {
        final List<Paid> paid = new ArrayList<>();
        taken.forEach((itemId, count) -> paid.add(new Paid(itemId, null, count)));
        for (ShopIngredient ingredient : entry.getIngredients()) {
            if (ingredient.getPointsType() != null) {
                paid.add(new Paid(
                        null,
                        ingredient.getPointsType(),
                        Math.multiplyExact(ingredient.getCount(), command.getAmount())));
            }
        }
        return paid;
    }

    private static List<Received> received(Map<Received, Long> given) {
        return given.entrySet().stream()
                .map(line -> new Received(
                        line.getKey().itemTemplateId(), line.getKey().enchantLevel(), line.getValue()))
                .toList();
    }

    private static List<Item> items(SInventoryUpdate update) {
        return update.changes().stream()
                .map(change -> change.type() == ChangeType.REMOVED
                        ? change.item().toBuilder().count(0).build()
                        : change.item())
                .toList();
    }

    /** Whether an ingredient is only held is not compared: the packets do not tell. */
    private static Map<ShopIngredient, Long> amounts(List<ShopIngredient> ingredients) {
        return ingredients.stream()
                .collect(Collectors.toMap(
                        ingredient ->
                                ingredient.toBuilder().count(1).consumed(true).build(),
                        ShopIngredient::getCount,
                        Long::sum));
    }
}
