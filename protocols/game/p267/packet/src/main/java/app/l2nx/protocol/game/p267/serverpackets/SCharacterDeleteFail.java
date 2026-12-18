/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import app.l2nx.protocol.codec.PacketDecodeException;
import app.l2nx.protocol.game.p267.serverpackets.reason.CharDeleteFailReason;
import io.netty.buffer.ByteBuf;
import java.util.Objects;

public record SCharacterDeleteFail(CharDeleteFailReason reason) implements GameServerPacket {
    public SCharacterDeleteFail {
        Objects.requireNonNull(reason, "reason");
    }

    public static SCharacterDeleteFail read(ByteBuf body) {
        final int code = Bodies.parse("SCharacterDeleteFail", body, ByteBuf::readIntLE);
        final CharDeleteFailReason reason = CharDeleteFailReason.of(code);
        if (reason == null) {
            throw new PacketDecodeException("Unknown SCharacterDeleteFail reason " + code);
        }
        return new SCharacterDeleteFail(reason);
    }

    @Override
    public void write(ByteBuf out) {
        out.writeByte(GameServerOpcode.CHARACTER_DELETE_FAIL.opcode());
        out.writeIntLE(reason.code());
    }
}
