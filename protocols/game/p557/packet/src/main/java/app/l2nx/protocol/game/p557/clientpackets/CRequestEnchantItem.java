/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

/** The byte after the item is always 0; decode ignores it. */
public record CRequestEnchantItem(int objectId) implements GameClientPacket {
    public static CRequestEnchantItem decode(ByteBuf body) {
        return Bodies.parse("CRequestEnchantItem", body, in -> new CRequestEnchantItem(in.readIntLE()));
    }

    @Override
    public void encode(ByteBuf out) {
        out.writeByte(GameClientOpcode.REQUEST_ENCHANT_ITEM.opcode());
        out.writeIntLE(objectId);
        out.writeByte(0);
    }
}
