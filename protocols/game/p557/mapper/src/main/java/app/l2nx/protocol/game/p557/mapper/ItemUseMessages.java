/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.gs.adapter.api.kafka.commands.item.use.ItemUseRefusalReason;
import org.jspecify.annotations.Nullable;

/** The likely refusal behind a message: only a hint, since other actions of the character cause the same messages. */
final class ItemUseMessages {
    private static final int MSG_TERMS_NOT_SUITABLE = 113;
    private static final int MSG_QUEST_ITEM = 148;
    private static final int MSG_STORE_OPEN = 1065;
    private static final int MSG_FISHING = 1471;
    private static final int MSG_EQUIP_IN_OLYMPIAD = 1507;
    private static final int MSG_ITEM_IN_OLYMPIAD = 1508;
    private static final int MSG_SKILL_IN_OLYMPIAD = 1509;
    private static final int MSG_EQUIP_CONDITION_NOT_MET = 1518;
    private static final int MSG_EQUIP_WITH_PK_COUNT = 1685;
    private static final int MSG_INCOMPATIBLE_GRADE = 1902;
    private static final int MSG_CLOAK_WITHOUT_ARMOR_SET = 2453;
    private static final int MSG_EQUIP_WITHOUT_BROOCH = 4237;

    private ItemUseMessages() {}

    static @Nullable ItemUseRefusalReason hint(int message) {
        return switch (message) {
            case MSG_STORE_OPEN, MSG_FISHING -> ItemUseRefusalReason.CHARACTER_BUSY;
            case MSG_TERMS_NOT_SUITABLE,
                    MSG_QUEST_ITEM,
                    MSG_EQUIP_IN_OLYMPIAD,
                    MSG_ITEM_IN_OLYMPIAD,
                    MSG_SKILL_IN_OLYMPIAD,
                    MSG_EQUIP_CONDITION_NOT_MET,
                    MSG_EQUIP_WITH_PK_COUNT,
                    MSG_INCOMPATIBLE_GRADE,
                    MSG_CLOAK_WITHOUT_ARMOR_SET,
                    MSG_EQUIP_WITHOUT_BROOCH -> ItemUseRefusalReason.CONDITIONS_NOT_MET;
            default -> null;
        };
    }
}
