/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

public record CCharacterDelete(int slot) {
    public static CCharacterDelete decode(ByteBuf body) {
        return Bodies.parse("CCharacterDelete", body, in -> new CCharacterDelete(in.readIntLE()));
    }

    public void encode(ByteBuf out) {
        out.writeByte(GameClientOpcode.CHARACTER_DELETE.opcode());
        out.writeIntLE(slot);
    }
}
