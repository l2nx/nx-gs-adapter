/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

public record SChooseInventoryItem(int scrollItemTemplateId) implements GameServerPacket {
    public static SChooseInventoryItem read(ByteBuf body) {
        return Bodies.parse("SChooseInventoryItem", body, in -> new SChooseInventoryItem(in.readIntLE()));
    }

    @Override
    public void write(ByteBuf out) {
        out.writeByte(GameServerOpcode.CHOOSE_INVENTORY_ITEM.opcode());
        out.writeIntLE(scrollItemTemplateId);
    }
}
