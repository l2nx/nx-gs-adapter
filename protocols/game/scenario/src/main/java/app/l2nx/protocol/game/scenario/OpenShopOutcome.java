/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.scenario;

import app.l2nx.gs.adapter.api.domain.shop.ShopType;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.HtmlDialogButton;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopEntrySnapshot;
import java.util.List;

/** What the last click of the path opened; the tax rate, the language and the NPC of the result are the runner's. */
public sealed interface OpenShopOutcome {
    /** @param html every clickable carries its number in {@code data-click}, no bypass is left */
    record HtmlDialog(String html, List<HtmlDialogButton> buttons) implements OpenShopOutcome {
        public HtmlDialog {
            buttons = List.copyOf(buttons);
        }
    }

    record Shop(ShopType shopType, int shopId, List<ShopEntrySnapshot> entries) implements OpenShopOutcome {
        public Shop {
            entries = List.copyOf(entries);
        }
    }
}
