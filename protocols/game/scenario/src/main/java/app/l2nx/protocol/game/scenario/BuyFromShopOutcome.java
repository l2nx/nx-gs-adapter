/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.scenario;

import app.l2nx.gs.adapter.api.domain.shop.PointsType;
import java.util.List;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

/** @param paid the game's tax included; the app fee is the runner's */
public record BuyFromShopOutcome(List<Paid> paid, List<Received> received) {
    public BuyFromShopOutcome {
        paid = List.copyOf(paid);
        received = List.copyOf(received);
    }

    /** Exactly one of {@code itemTemplateId} and {@code pointsType}. */
    @Builder(toBuilder = true)
    public record Paid(
            @Nullable Integer itemTemplateId, @Nullable PointsType pointsType, long count) {}

    @Builder(toBuilder = true)
    public record Received(int itemTemplateId, @Nullable Integer enchantLevel, long count) {}
}
