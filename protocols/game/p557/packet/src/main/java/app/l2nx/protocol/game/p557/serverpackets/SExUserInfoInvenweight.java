/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;
import lombok.Builder;

/** The weight the user's character carries and its limit; sent on entering the world and on every change. */
@Builder(toBuilder = true)
public record SExUserInfoInvenweight(int objectId, int currentWeight, int maxWeight) implements GameServerPacket {
    public static SExUserInfoInvenweight read(ByteBuf body) {
        return Bodies.parse(
                "SExUserInfoInvenweight",
                body,
                in -> SExUserInfoInvenweight.builder()
                        .objectId(in.readIntLE())
                        .currentWeight(in.readIntLE())
                        .maxWeight(in.readIntLE())
                        .build());
    }

    @Override
    public void write(ByteBuf out) {
        GameServerExOpcode.EX_USER_INFO_INVENWEIGHT.write(out);
        out.writeIntLE(objectId);
        out.writeIntLE(currentWeight);
        out.writeIntLE(maxWeight);
    }
}
