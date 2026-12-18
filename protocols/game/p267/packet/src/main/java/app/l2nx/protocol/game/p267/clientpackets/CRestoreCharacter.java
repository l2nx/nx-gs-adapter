/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

public record CRestoreCharacter(int slot) {
    public static CRestoreCharacter decode(ByteBuf body) {
        return Bodies.parse("CRestoreCharacter", body, in -> new CRestoreCharacter(in.readIntLE()));
    }

    public void encode(ByteBuf out) {
        out.writeByte(GameClientOpcode.RESTORE_CHARACTER.opcode());
        out.writeIntLE(slot);
    }
}
