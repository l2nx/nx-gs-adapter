/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.scenario;

import app.l2nx.gs.adapter.api.domain.item.EnchantFailureOutcome;
import app.l2nx.gs.adapter.api.domain.item.ReceivedItem;
import java.util.List;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

/**
 * @param failureOutcome {@code null} on a success
 * @param enchantLevel {@code null} iff the item was destroyed
 * @param received crystals of a destroyed item; rewards the server announces are not included
 */
@Builder(toBuilder = true)
public record EnchantItemOutcome(
        @Nullable EnchantFailureOutcome failureOutcome,
        @Nullable Integer enchantLevel,
        List<ReceivedItem> received) {}
