/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

public record CExUnnamed2F5(int unknown1) implements GameClientPacket {
    public static CExUnnamed2F5 decode(ByteBuf body) {
        return Bodies.parse("CExUnnamed2F5", body, in -> new CExUnnamed2F5(in.readIntLE()));
    }

    @Override
    public void encode(ByteBuf out) {
        GameClientExOpcode.EX_UNNAMED_2F5.write(out);
        out.writeIntLE(unknown1);
    }
}
