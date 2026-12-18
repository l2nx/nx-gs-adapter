/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import app.l2nx.protocol.codec.PacketDecodeException;
import app.l2nx.protocol.game.p267.serverpackets.reason.LoginFailReason;
import io.netty.buffer.ByteBuf;
import java.util.Objects;

public record SLoginResult(LoginFailReason reason) implements GameServerPacket {
    public SLoginResult {
        Objects.requireNonNull(reason, "reason");
    }

    public static SLoginResult read(ByteBuf body) {
        final int code = Bodies.parse("SLoginResult", body, ByteBuf::readIntLE);
        final LoginFailReason reason = LoginFailReason.of(code);
        if (reason == null) {
            throw new PacketDecodeException("Unknown SLoginResult reason " + code);
        }
        return new SLoginResult(reason);
    }

    @Override
    public void write(ByteBuf out) {
        out.writeByte(GameServerOpcode.LOGIN_RESULT.opcode());
        out.writeIntLE(reason.code());
    }
}
