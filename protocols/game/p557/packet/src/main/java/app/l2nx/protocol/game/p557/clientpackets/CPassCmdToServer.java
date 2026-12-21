/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import app.l2nx.protocol.codec.Wire;
import io.netty.buffer.ByteBuf;

/** @param command the bypass of a clicked dialog button without its {@code bypass -h}, inputs filled in */
public record CPassCmdToServer(String command) implements GameClientPacket {
    /** @throws IllegalArgumentException the command holds the terminator: the server would read it cut */
    public CPassCmdToServer {
        if (command.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("command holds a string terminator");
        }
    }

    public static CPassCmdToServer decode(ByteBuf body) {
        return Bodies.parse("CPassCmdToServer", body, in -> new CPassCmdToServer(Wire.readString(in)));
    }

    @Override
    public void encode(ByteBuf out) {
        out.writeByte(GameClientOpcode.PASS_CMD_TO_SERVER.opcode());
        Wire.writeString(out, command);
    }
}
