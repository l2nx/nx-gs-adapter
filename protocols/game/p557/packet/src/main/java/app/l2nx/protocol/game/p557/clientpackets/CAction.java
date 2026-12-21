/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;
import lombok.Builder;

/**
 * A click on a world object only targets it; a click on the current target interacts, such as talking to an NPC.
 *
 * @param x the client's own position, as are {@code y} and {@code z}, not the object's
 */
@Builder(toBuilder = true)
public record CAction(int objectId, int x, int y, int z, boolean shiftPressed) implements GameClientPacket {
    public static CAction decode(ByteBuf body) {
        return Bodies.parse(
                "CAction",
                body,
                in -> new CAction(in.readIntLE(), in.readIntLE(), in.readIntLE(), in.readIntLE(), in.readBoolean()));
    }

    @Override
    public void encode(ByteBuf out) {
        out.writeByte(GameClientOpcode.ACTION.opcode());
        out.writeIntLE(objectId);
        out.writeIntLE(x);
        out.writeIntLE(y);
        out.writeIntLE(z);
        out.writeBoolean(shiftPressed);
    }
}
