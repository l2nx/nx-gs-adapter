/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

/** A message of the client's message table, by its id; the values it fills in are neither read nor sent. */
public record SSystemMsg(int id) implements GameServerPacket {
    private static final int NO_PARAMS = 0;
    private static final int MAX_ID = 0xFFFF;

    public SSystemMsg {
        if ((id < 0) || (id > MAX_ID)) {
            throw new IllegalArgumentException("Message id " + id + " is outside 0.." + MAX_ID);
        }
    }

    public static SSystemMsg read(ByteBuf body) {
        return Bodies.parse("SSystemMsg", body, in -> new SSystemMsg(in.readUnsignedShortLE()));
    }

    @Override
    public void write(ByteBuf out) {
        out.writeByte(GameServerOpcode.SYSTEM_MSG.opcode());
        out.writeShortLE(id);
        out.writeByte(NO_PARAMS);
    }
}
