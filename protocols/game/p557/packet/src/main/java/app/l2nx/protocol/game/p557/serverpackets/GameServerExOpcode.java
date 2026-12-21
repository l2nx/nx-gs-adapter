/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.CodeTable;
import io.netty.buffer.ByteBuf;

public enum GameServerExOpcode {
    EX_AUTO_SOULSHOT(0x0C),
    EX_VARIATION_RESULT(0x57),
    EX_ATTRIBUTE_ENCHANT_RESULT(0x62),
    EX_CHOOSE_INVENTORY_ATTRIBUTE_ITEM(0x63),
    EX_PUT_ENCHANT_TARGET_ITEM_RESULT(0x82),
    EX_PUT_ENCHANT_SUPPORT_ITEM_RESULT(0x83),
    EX_USER_BOOKMARK(0x85),
    EX_REPLY_RECEIVED_POST(0xAC),
    EX_SHOW_SENT_POST_LIST(0xAD),
    EX_CHANGE_POST_STATE(0xB4),
    EX_REPLY_WRITE_POST(0xB5),
    EX_BUY_SELL_LIST(0xBB),
    EX_USER_INFO_INVENWEIGHT(0x169),
    EX_CHAR_INFO(0x257),
    EX_APPLY_VARIATION_OPTION(0x309),
    EX_ITEM_SCORE(0x390);

    public static final int PREFIX = 0xFE;

    private static final CodeTable<GameServerExOpcode> BY_OPCODE =
            new CodeTable<>(values(), GameServerExOpcode::opcode);

    private final int opcode;

    GameServerExOpcode(int opcode) {
        this.opcode = opcode;
    }

    public int opcode() {
        return opcode;
    }

    /**
     * @return {@code null} when the opcode has no record
     */
    public static GameServerExOpcode of(int opcode) {
        return BY_OPCODE.of(opcode);
    }

    public void write(ByteBuf out) {
        out.writeByte(PREFIX);
        out.writeShortLE(opcode);
    }
}
