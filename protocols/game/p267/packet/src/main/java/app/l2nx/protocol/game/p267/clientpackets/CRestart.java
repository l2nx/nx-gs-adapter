/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.clientpackets;

import io.netty.buffer.ByteBuf;

public record CRestart() {
    public static final CRestart INSTANCE = new CRestart();

    public static CRestart decode(ByteBuf body) {
        return INSTANCE;
    }

    public void encode(ByteBuf out) {
        out.writeByte(GameClientOpcode.RESTART.opcode());
    }
}
