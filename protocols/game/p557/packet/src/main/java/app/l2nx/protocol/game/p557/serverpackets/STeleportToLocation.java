/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;
import lombok.Builder;

@Builder(toBuilder = true)
public record STeleportToLocation(int objectId, int x, int y, int z, int heading) implements GameServerPacket {
    private static final int FADE = 0;

    public static STeleportToLocation read(ByteBuf body) {
        return Bodies.parse("STeleportToLocation", body, in -> {
            final STeleportToLocationBuilder packet = STeleportToLocation.builder()
                    .objectId(in.readIntLE())
                    .x(in.readIntLE())
                    .y(in.readIntLE())
                    .z(in.readIntLE());
            in.skipBytes(4);
            packet.heading(in.readIntLE());
            in.skipBytes(4);
            return packet.build();
        });
    }

    @Override
    public void write(ByteBuf out) {
        out.writeByte(GameServerOpcode.TELEPORT_TO_LOCATION.opcode());
        out.writeIntLE(objectId);
        out.writeIntLE(x);
        out.writeIntLE(y);
        out.writeIntLE(z);
        out.writeIntLE(FADE);
        out.writeIntLE(heading);
        out.writeIntLE(0);
    }
}
