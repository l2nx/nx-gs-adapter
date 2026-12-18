/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

/** The slot of the chosen character; the client follows it with 14 bytes nobody reads, which must be present. */
public record CCharacterSelect(int slot) {
    private static final int TRAILER = 14;

    public static CCharacterSelect decode(ByteBuf body) {
        return Bodies.parse("CCharacterSelect", body, in -> {
            final int slot = in.readIntLE();
            in.skipBytes(TRAILER);
            return new CCharacterSelect(slot);
        });
    }

    public void encode(ByteBuf out) {
        out.writeByte(GameClientOpcode.CHARACTER_SELECT.opcode());
        out.writeIntLE(slot);
        out.writeZero(TRAILER);
    }
}
