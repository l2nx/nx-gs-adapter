/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

public record CVersion(int version) {
    public static CVersion decode(ByteBuf body) {
        return Bodies.parse("CVersion", body, in -> new CVersion(in.readIntLE()));
    }

    public void encode(ByteBuf out) {
        out.writeByte(GameClientOpcode.VERSION.opcode());
        out.writeIntLE(version);
    }
}
