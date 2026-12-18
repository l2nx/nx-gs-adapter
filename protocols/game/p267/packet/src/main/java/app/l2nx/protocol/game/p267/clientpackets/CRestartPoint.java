/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

public record CRestartPoint(int pointType) {
    public static final int TO_RESTART_POINT = 0;
    public static final int IN_PLACE = 5;

    public static CRestartPoint decode(ByteBuf body) {
        return Bodies.parse("CRestartPoint", body, in -> new CRestartPoint(in.readIntLE()));
    }

    public void encode(ByteBuf out) {
        out.writeByte(GameClientOpcode.RESTART_POINT.opcode());
        out.writeIntLE(pointType);
    }
}
