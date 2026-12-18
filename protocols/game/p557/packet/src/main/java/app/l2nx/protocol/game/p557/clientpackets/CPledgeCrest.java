/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;
import lombok.Builder;

@Builder(toBuilder = true)
public record CPledgeCrest(int clanId, int crestId) implements GameClientPacket {
    public static CPledgeCrest decode(ByteBuf body) {
        return Bodies.parse(
                "CPledgeCrest",
                body,
                in -> CPledgeCrest.builder()
                        .clanId(in.readIntLE())
                        .crestId(in.readIntLE())
                        .build());
    }

    @Override
    public void encode(ByteBuf out) {
        out.writeByte(GameClientOpcode.PLEDGE_CREST.opcode());
        out.writeIntLE(clanId);
        out.writeIntLE(crestId);
    }
}
