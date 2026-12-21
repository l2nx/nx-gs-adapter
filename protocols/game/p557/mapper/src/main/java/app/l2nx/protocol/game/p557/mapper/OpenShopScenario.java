/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.gs.adapter.api.kafka.commands.shop.OpenShopCommand;
import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopRefusalReason;
import app.l2nx.protocol.game.html.L2Html;
import app.l2nx.protocol.game.scenario.OpenShopOutcome;
import app.l2nx.protocol.game.scenario.Step;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;

public final class OpenShopScenario extends ShopPathScenario<OpenShopOutcome> {
    /**
     * @param npcObjectId the NPC the runner has targeted, {@code null} to open the Community Board
     * @param clickAllowed asked with the exact bypass right before a click is sent
     */
    public OpenShopScenario(OpenShopCommand command, @Nullable Integer npcObjectId, Predicate<String> clickAllowed) {
        super(command.getPath(), npcObjectId, clickAllowed);
    }

    @Override
    Step<OpenShopOutcome, ShopRefusalReason> onShop(OpenShopOutcome.Shop shop) {
        return new Step.Done<>(shop);
    }

    @Override
    Step<OpenShopOutcome, ShopRefusalReason> onLastDialog(L2Html dialog) {
        return new Step.Done<>(new OpenShopOutcome.HtmlDialog(dialog.withClickIds()));
    }
}
