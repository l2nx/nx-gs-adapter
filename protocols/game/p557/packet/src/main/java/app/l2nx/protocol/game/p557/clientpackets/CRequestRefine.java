/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;
import lombok.Builder;

@Builder(toBuilder = true)
public record CRequestRefine(int objectId, int lifeStoneObjectId) implements GameClientPacket {
    private static final int NO_EVENT = 0;

    public static CRequestRefine decode(ByteBuf body) {
        return Bodies.parse("CRequestRefine", body, in -> new CRequestRefine(in.readIntLE(), in.readIntLE()));
    }

    @Override
    public void encode(ByteBuf out) {
        GameClientExOpcode.EX_REQUEST_REFINE.write(out);
        out.writeIntLE(objectId);
        out.writeIntLE(lifeStoneObjectId);
        out.writeByte(NO_EVENT);
    }
}
