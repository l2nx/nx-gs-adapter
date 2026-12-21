/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.gs.adapter.api.kafka.commands.shop.model.ShopRefusalReason;
import org.jspecify.annotations.Nullable;

final class ShopMessages {
    private static final int MSG_NOT_ENOUGH_SP = 93;
    private static final int MSG_INVENTORY_FULL = 129;
    private static final int MSG_NOT_A_CLAN_MEMBER = 212;
    private static final int MSG_CLAN_LEADER_ONLY = 236;
    private static final int MSG_NOT_ENOUGH_ADENA = 279;
    private static final int MSG_NOT_ENOUGH_ITEMS = 351;
    private static final int MSG_WEIGHT_LIMIT = 422;
    private static final int MSG_INVENTORY_ALMOST_FULL = 1118;
    private static final int MSG_CLAN_REPUTATION_TOO_LOW = 1860;
    private static final int MSG_NOT_ENOUGH_FAME = 2327;
    private static final int MSG_ITEMS_REQUIRED = 2961;

    private ShopMessages() {}

    static @Nullable ShopRefusalReason reasonOf(int message) {
        return switch (message) {
            case MSG_NOT_ENOUGH_SP,
                    MSG_NOT_A_CLAN_MEMBER,
                    MSG_CLAN_LEADER_ONLY,
                    MSG_NOT_ENOUGH_ADENA,
                    MSG_NOT_ENOUGH_ITEMS,
                    MSG_CLAN_REPUTATION_TOO_LOW,
                    MSG_NOT_ENOUGH_FAME,
                    MSG_ITEMS_REQUIRED -> ShopRefusalReason.NOT_ENOUGH_ITEMS;
            case MSG_INVENTORY_FULL, MSG_WEIGHT_LIMIT, MSG_INVENTORY_ALMOST_FULL -> ShopRefusalReason.INVENTORY_FULL;
            default -> null;
        };
    }
}
