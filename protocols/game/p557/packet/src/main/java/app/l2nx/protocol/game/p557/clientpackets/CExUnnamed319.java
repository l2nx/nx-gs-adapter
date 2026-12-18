/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import io.netty.buffer.ByteBuf;

public record CExUnnamed319() implements GameClientPacket {
    public static final CExUnnamed319 INSTANCE = new CExUnnamed319();

    public static CExUnnamed319 decode(ByteBuf body) {
        return INSTANCE;
    }

    @Override
    public void encode(ByteBuf out) {
        GameClientExOpcode.EX_UNNAMED_319.write(out);
    }
}
