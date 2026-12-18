/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import io.netty.buffer.ByteBuf;

public record CExTeleportUi() implements GameClientPacket {
    public static final CExTeleportUi INSTANCE = new CExTeleportUi();

    public static CExTeleportUi decode(ByteBuf body) {
        return INSTANCE;
    }

    @Override
    public void encode(ByteBuf out) {
        GameClientExOpcode.EX_TELEPORT_UI.write(out);
    }
}
