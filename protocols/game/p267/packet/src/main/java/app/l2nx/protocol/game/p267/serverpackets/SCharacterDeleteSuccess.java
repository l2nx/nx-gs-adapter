/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.serverpackets;

import io.netty.buffer.ByteBuf;

public record SCharacterDeleteSuccess() implements GameServerPacket {
    public static final SCharacterDeleteSuccess INSTANCE = new SCharacterDeleteSuccess();

    public static SCharacterDeleteSuccess read(ByteBuf body) {
        return INSTANCE;
    }

    @Override
    public void write(ByteBuf out) {
        out.writeByte(GameServerOpcode.CHARACTER_DELETE_SUCCESS.opcode());
    }
}
