/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.gs.adapter.api.domain.shop.PointsType;
import app.l2nx.gs.adapter.api.domain.shop.ShopIngredient;
import app.l2nx.gs.adapter.api.domain.shop.ShopType;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.HtmlDialogButton;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopClick;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopEntrySnapshot;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopRefusalReason;
import app.l2nx.gs.adapter.api.kafka.sync.gd.shop.ShopProduct;
import app.l2nx.protocol.codec.PacketDecodeException;
import app.l2nx.protocol.game.html.BypassResult;
import app.l2nx.protocol.game.html.Clickable;
import app.l2nx.protocol.game.html.L2Html;
import app.l2nx.protocol.game.p557.clientpackets.CAction;
import app.l2nx.protocol.game.p557.clientpackets.CPassCmdToServer;
import app.l2nx.protocol.game.p557.serverpackets.GameServerExOpcode;
import app.l2nx.protocol.game.p557.serverpackets.GameServerOpcode;
import app.l2nx.protocol.game.p557.serverpackets.SExBuySellList;
import app.l2nx.protocol.game.p557.serverpackets.SMultiSellList;
import app.l2nx.protocol.game.p557.serverpackets.SNpcHtmlMessage;
import app.l2nx.protocol.game.p557.serverpackets.SShowBoard;
import app.l2nx.protocol.game.p557.serverpackets.SSystemMsg;
import app.l2nx.protocol.game.scenario.OpenShopOutcome;
import app.l2nx.protocol.game.scenario.Scenario;
import app.l2nx.protocol.game.scenario.Step;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * A server may answer one click with a dialog and a shop: the shop ends the step at once, a dialog only once the
 * replies to the click are over. So {@link #noMoreReplies()} may send the next click.
 */
abstract class ShopPathScenario<R> implements Scenario<R, ShopRefusalReason> {
    private static final String BOARD_HOME = "_bbshome";
    private static final List<String> BOARD_PAGE_PARTS = List.of("101", "102", "103");
    /** Values for the inputs of the page before it, not html. */
    private static final String BOARD_FORM_FIELDS = "1002";

    private static final int ADENA = 57;
    private static final int EXPERIENCE = 99_998;
    private static final int SP = 99_999;
    private static final double MICRO = 1_000_000;
    private static final double ALWAYS = 100;

    private final List<ShopClick> path;
    private final @Nullable Integer npcObjectId;
    private final Function<String, HtmlDialogButton.@Nullable Type> buttonType;

    private final List<SMultiSellList.Entry> multisell = new ArrayList<>();
    private final Map<String, @Nullable String> boardParts = new HashMap<>();
    private int clicksPlayed;
    private @Nullable String dialog;
    private @Nullable ShopRefusalReason told;

    ShopPathScenario(
            List<ShopClick> path,
            @Nullable Integer npcObjectId,
            Function<String, HtmlDialogButton.@Nullable Type> buttonType) {
        this.path = path;
        this.npcObjectId = npcObjectId;
        this.buttonType = buttonType;
    }

    @Override
    public final Step<R, ShopRefusalReason> start() {
        return ClientPackets.send(
                npcObjectId == null ? new CPassCmdToServer(BOARD_HOME) : new CAction(npcObjectId, 0, 0, 0, false));
    }

    @Override
    public Step<R, ShopRefusalReason> onPacket(byte[] packet) {
        final ByteBuf body = Unpooled.wrappedBuffer(packet);
        try {
            return onPathReply(body.readUnsignedByte(), body);
        } catch (PacketDecodeException e) {
            // Nothing is bought yet, so this is not an unknown outcome.
            return refused(ShopRefusalReason.WINDOW_CHANGED);
        }
    }

    @Override
    public Step<R, ShopRefusalReason> noMoreReplies() {
        if (dialog == null) {
            return refused(told == null ? ShopRefusalReason.WINDOW_CHANGED : told);
        }
        final L2Html page = L2Html.parse(dialog);
        return clicksPlayed == path.size() ? onLastDialog(page) : play(path.get(clicksPlayed), page);
    }

    abstract Step<R, ShopRefusalReason> onShop(OpenShopOutcome.Shop shop);

    abstract Step<R, ShopRefusalReason> onLastDialog(L2Html dialog);

    Step<R, ShopRefusalReason> onPathReply(int opcode, ByteBuf body) {
        if (opcode == GameServerOpcode.MULTI_SELL_LIST.opcode()) {
            return onMultisell(SMultiSellList.read(body));
        }
        if ((opcode == GameServerExOpcode.PREFIX)
                && (body.readUnsignedShortLE() == GameServerExOpcode.EX_BUY_SELL_LIST.opcode())
                && (SExBuySellList.read(body) instanceof SExBuySellList.Buy list)) {
            return opened(ShopType.BUY_LIST, list.listId(), entries(list));
        }
        if (opcode == GameServerOpcode.NPC_HTML_MESSAGE.opcode()) {
            dialog = SNpcHtmlMessage.read(body).html();
        } else if (opcode == GameServerOpcode.SHOW_BOARD.opcode()) {
            onBoard(SShowBoard.read(body));
        } else if (opcode == GameServerOpcode.SYSTEM_MSG.opcode()) {
            final ShopRefusalReason reason =
                    ShopMessages.reasonOf(SSystemMsg.read(body).id());
            told = reason == null ? told : reason;
        }
        return new Step.Wait<>();
    }

    final SMultiSellList.Entry listed(long entryId) {
        return multisell.stream()
                .filter(entry -> entry.entryId() == entryId)
                .findFirst()
                .orElseThrow();
    }

    final List<HtmlDialogButton> buttons(L2Html page) {
        return page.clickables().stream()
                .map(clickable -> new HtmlDialogButton(
                        clickable.number(),
                        clickable.label(),
                        clickable.bypass() == null
                                ? HtmlDialogButton.Type.NOT_ALLOWED
                                : buttonType.apply(clickable.bypass())))
                .toList();
    }

    final Step<R, ShopRefusalReason> refused(ShopRefusalReason reason) {
        return new Step.Refused<>(reason);
    }

    private Step<R, ShopRefusalReason> play(ShopClick click, L2Html page) {
        final List<Clickable> clickables = page.clickables();
        if ((click.getClick() >= clickables.size())
                || !Objects.equals(
                        click.getLabel(), clickables.get(click.getClick()).label())) {
            return refused(ShopRefusalReason.WINDOW_CHANGED);
        }
        final Map<String, String> values = click.getValues() == null ? Map.of() : click.getValues();
        return switch (page.bypassOf(clickables.get(click.getClick()), values)) {
            case BypassResult.Filled filled -> send(filled.bypass());
            case BypassResult.Refusal refusal ->
                refused(
                        switch (refusal) {
                            case INPUT_REQUIRED -> ShopRefusalReason.INPUT_REQUIRED;
                            case INPUT_INVALID -> ShopRefusalReason.INPUT_INVALID;
                            case NOT_A_BYPASS -> ShopRefusalReason.ACTION_NOT_ALLOWED;
                        });
        };
    }

    private Step<R, ShopRefusalReason> send(String bypass) {
        if (buttonType.apply(bypass) == HtmlDialogButton.Type.NOT_ALLOWED) {
            return refused(ShopRefusalReason.ACTION_NOT_ALLOWED);
        }
        clicksPlayed++;
        dialog = null;
        told = null;
        return ClientPackets.send(new CPassCmdToServer(bypass));
    }

    private void onBoard(SShowBoard board) {
        final String part = board.partId();
        if ((part == null) || part.equals(BOARD_FORM_FIELDS)) {
            return;
        }
        if (!BOARD_PAGE_PARTS.contains(part)) {
            dialog = board.partHtml();
            return;
        }
        boardParts.put(part, board.partHtml());
        if (boardParts.size() == BOARD_PAGE_PARTS.size()) {
            dialog = BOARD_PAGE_PARTS.stream()
                    .map(boardParts::get)
                    .filter(Objects::nonNull)
                    .collect(Collectors.joining());
            boardParts.clear();
        }
    }

    private Step<R, ShopRefusalReason> onMultisell(SMultiSellList page) {
        if (page.page() == 1) {
            multisell.clear();
        }
        multisell.addAll(page.entries());
        if (!page.finished()) {
            return new Step.Wait<>();
        }
        final List<ShopEntrySnapshot> entries = multisell.stream()
                .map(entry -> snapshot(entry, page.withChances()))
                .filter(Objects::nonNull)
                .toList();
        return opened(ShopType.MULTISELL, page.listId(), entries);
    }

    private Step<R, ShopRefusalReason> opened(ShopType type, int shopId, List<ShopEntrySnapshot> entries) {
        return clicksPlayed == path.size()
                ? onShop(new OpenShopOutcome.Shop(type, shopId, entries))
                : refused(ShopRefusalReason.WINDOW_CHANGED);
    }

    /** A free product is left out: an entry of the contract always has a price. */
    private static List<ShopEntrySnapshot> entries(SExBuySellList.Buy list) {
        return list.products().stream()
                .filter(product -> product.price() > 0)
                .map(product -> new ShopEntrySnapshot(
                        product.item().itemId(),
                        List.of(new ShopIngredient(ADENA, null, product.price(), null, true)),
                        List.of(new ShopProduct(
                                product.item().itemId(),
                                null,
                                1,
                                enchant(product.item().enchantLevel()),
                                null)),
                        product.item().count() == 0 ? null : product.item().count()))
                .toList();
    }

    /** @return {@code null} for an entry with experience, SP, unknown points, no price or no product */
    private static @Nullable ShopEntrySnapshot snapshot(SMultiSellList.Entry entry, boolean withChances) {
        // A server may list a product that never drops from its roll.
        final List<SMultiSellList.Product> products = entry.products().stream()
                .filter(product -> !withChances || (product.chanceMicroPercent() > 0))
                .toList();
        if (products.isEmpty()
                || entry.ingredients().isEmpty()
                || !products.stream().allMatch(product -> isItemOrPoints(product.itemId(), product.count()))
                || !entry.ingredients().stream()
                        .allMatch(ingredient -> isItemOrPoints(ingredient.itemId(), ingredient.count()))) {
            return null;
        }
        return new ShopEntrySnapshot(
                entry.entryId(),
                // The wire does not tell an ingredient that is only held.
                entry.ingredients().stream()
                        .map(ingredient -> new ShopIngredient(
                                template(ingredient.itemId()),
                                points(ingredient.itemId()),
                                ingredient.count(),
                                enchant(ingredient.enchantLevel()),
                                true))
                        .toList(),
                products.stream()
                        .map(product -> new ShopProduct(
                                template(product.itemId()),
                                points(product.itemId()),
                                product.count(),
                                enchant(product.enchantLevel()),
                                withChances ? Math.min(product.chanceMicroPercent() / MICRO, ALWAYS) : null))
                        .toList(),
                null);
    }

    private static boolean isItemOrPoints(int itemId, long count) {
        final boolean known = itemId > 0 ? (itemId != EXPERIENCE) && (itemId != SP) : points(itemId) != null;
        return known && (count > 0);
    }

    private static @Nullable Integer template(int itemId) {
        return itemId > 0 ? itemId : null;
    }

    private static @Nullable PointsType points(int itemId) {
        return switch (itemId) {
            case -100 -> PointsType.PC_CAFE_POINTS;
            case -200 -> PointsType.CLAN_REPUTATION;
            case -300 -> PointsType.FAME;
            default -> null;
        };
    }

    static @Nullable Integer enchant(int level) {
        return level == 0 ? null : level;
    }
}
