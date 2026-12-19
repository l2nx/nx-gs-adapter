/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;
import lombok.Builder;

@Builder(toBuilder = true)
public record SExApplyVariationOption(boolean success, int objectId, int option1, int option2, int option3)
        implements GameServerPacket {
    public static SExApplyVariationOption read(ByteBuf body) {
        return Bodies.parse(
                "SExApplyVariationOption",
                body,
                in -> SExApplyVariationOption.builder()
                        .success(in.readByte() != 0)
                        .objectId(in.readIntLE())
                        .option1(in.readIntLE())
                        .option2(in.readIntLE())
                        .option3(in.readIntLE())
                        .build());
    }

    @Override
    public void write(ByteBuf out) {
        GameServerExOpcode.EX_APPLY_VARIATION_OPTION.write(out);
        out.writeByte(success ? 1 : 0);
        out.writeIntLE(objectId);
        out.writeIntLE(option1);
        out.writeIntLE(option2);
        out.writeIntLE(option3);
    }
}
