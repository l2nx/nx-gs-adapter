/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

/** Use of an inventory item, equipping included; an item with a window of its own only opens it. */
public record CUseItem(int objectId, boolean ctrlPressed) implements GameClientPacket {
    public static CUseItem decode(ByteBuf body) {
        return Bodies.parse("CUseItem", body, in -> new CUseItem(in.readIntLE(), in.readIntLE() != 0));
    }

    @Override
    public void encode(ByteBuf out) {
        out.writeByte(GameClientOpcode.USE_ITEM.opcode());
        out.writeIntLE(objectId);
        out.writeIntLE(ctrlPressed ? 1 : 0);
    }
}
