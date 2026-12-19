/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.scenario;

import app.l2nx.gs.adapter.api.domain.Attribute;
import app.l2nx.gs.adapter.api.kafka.commands.item.attribute.model.AttributeEnchantStopReason;
import lombok.Builder;

/**
 * What the packets tell about a batch of attribute enchant attempts; the item rows, the app fee and the time of the
 * command's result are the runner's.
 *
 * @param attribute the one on the item: on an armor the stone's opposite
 * @param stopReason {@code COUNT_DONE} also when the last asked attempt met the cap, {@code STONES_EXHAUSTED} also when
 *     the last stone did: the packets do not tell these apart
 */
@Builder(toBuilder = true)
public record EnchantItemAttributeOutcome(
        Attribute attribute,
        int previousPower,
        int power,
        int successCount,
        int failCount,
        AttributeEnchantStopReason stopReason) {}
