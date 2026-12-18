/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import io.netty.buffer.ByteBuf;

public record CExUnnamed32F() implements GameClientPacket {
    public static final CExUnnamed32F INSTANCE = new CExUnnamed32F();

    public static CExUnnamed32F decode(ByteBuf body) {
        return INSTANCE;
    }

    @Override
    public void encode(ByteBuf out) {
        GameClientExOpcode.EX_UNNAMED_32F.write(out);
    }
}
