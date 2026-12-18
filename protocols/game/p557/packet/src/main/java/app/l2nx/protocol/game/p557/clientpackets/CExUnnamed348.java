/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import io.netty.buffer.ByteBuf;

public record CExUnnamed348() implements GameClientPacket {
    public static final CExUnnamed348 INSTANCE = new CExUnnamed348();

    public static CExUnnamed348 decode(ByteBuf body) {
        return INSTANCE;
    }

    @Override
    public void encode(ByteBuf out) {
        GameClientExOpcode.EX_UNNAMED_348.write(out);
    }
}
