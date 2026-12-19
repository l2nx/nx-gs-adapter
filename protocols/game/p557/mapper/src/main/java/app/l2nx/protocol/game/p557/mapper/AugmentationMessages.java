/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.gs.adapter.api.kafka.commands.item.augmentation.model.ItemAugmentationRefusalReason;
import org.jspecify.annotations.Nullable;

final class AugmentationMessages {
    private static final int MSG_NOT_ENOUGH_ADENA = 279;
    private static final int MSG_STORE_OPEN = 1972;
    private static final int MSG_DEAD = 1974;
    private static final int MSG_TRADING = 1975;
    private static final int MSG_PARALYZED = 1976;
    private static final int MSG_FISHING = 1977;
    private static final int MSG_SITTING = 1978;

    private AugmentationMessages() {}

    static @Nullable ItemAugmentationRefusalReason refusal(int message) {
        return switch (message) {
            case MSG_STORE_OPEN, MSG_TRADING, MSG_FISHING -> ItemAugmentationRefusalReason.CHARACTER_BUSY;
            case MSG_DEAD, MSG_PARALYZED, MSG_SITTING -> ItemAugmentationRefusalReason.ACTIONS_DISABLED;
            case MSG_NOT_ENOUGH_ADENA -> ItemAugmentationRefusalReason.INSUFFICIENT_FEE;
            default -> null;
        };
    }
}
