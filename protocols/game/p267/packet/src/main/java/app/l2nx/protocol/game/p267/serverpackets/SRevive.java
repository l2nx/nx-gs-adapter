/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

public record SRevive(int objectId) implements GameServerPacket {
    public static SRevive read(ByteBuf body) {
        return Bodies.parse("SRevive", body, in -> new SRevive(in.readIntLE()));
    }

    @Override
    public void write(ByteBuf out) {
        out.writeByte(GameServerOpcode.REVIVE.opcode());
        out.writeIntLE(objectId);
    }
}
