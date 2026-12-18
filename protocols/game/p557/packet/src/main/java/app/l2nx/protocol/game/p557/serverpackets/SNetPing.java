/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

public record SNetPing(int token) implements GameServerPacket {
    public static SNetPing read(ByteBuf body) {
        return Bodies.parse("SNetPing", body, in -> new SNetPing(in.readIntLE()));
    }

    @Override
    public void write(ByteBuf out) {
        out.writeByte(GameServerOpcode.NET_PING.opcode());
        out.writeIntLE(token);
    }
}
