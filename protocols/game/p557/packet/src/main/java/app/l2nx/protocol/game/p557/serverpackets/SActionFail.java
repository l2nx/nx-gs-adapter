/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

/** The server turns a request down; after the client's {@code Logout} it means the character may not leave yet. */
public record SActionFail(int castingType) implements GameServerPacket {
    public static SActionFail read(ByteBuf body) {
        return Bodies.parse("SActionFail", body, in -> new SActionFail(in.readIntLE()));
    }

    @Override
    public void write(ByteBuf out) {
        out.writeByte(GameServerOpcode.ACTION_FAIL.opcode());
        out.writeIntLE(castingType);
    }
}
