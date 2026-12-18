/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;
import lombok.Builder;

@Builder(toBuilder = true)
public record SMoveToPawn(
        int objectId, int targetObjectId, int distance, int x, int y, int z, int targetX, int targetY, int targetZ)
        implements GameServerPacket {
    public static SMoveToPawn read(ByteBuf body) {
        return Bodies.parse(
                "SMoveToPawn",
                body,
                in -> SMoveToPawn.builder()
                        .objectId(in.readIntLE())
                        .targetObjectId(in.readIntLE())
                        .distance(in.readIntLE())
                        .x(in.readIntLE())
                        .y(in.readIntLE())
                        .z(in.readIntLE())
                        .targetX(in.readIntLE())
                        .targetY(in.readIntLE())
                        .targetZ(in.readIntLE())
                        .build());
    }

    @Override
    public void write(ByteBuf out) {
        out.writeByte(GameServerOpcode.MOVE_TO_PAWN.opcode());
        out.writeIntLE(objectId);
        out.writeIntLE(targetObjectId);
        out.writeIntLE(distance);
        out.writeIntLE(x);
        out.writeIntLE(y);
        out.writeIntLE(z);
        out.writeIntLE(targetX);
        out.writeIntLE(targetY);
        out.writeIntLE(targetZ);
    }
}
