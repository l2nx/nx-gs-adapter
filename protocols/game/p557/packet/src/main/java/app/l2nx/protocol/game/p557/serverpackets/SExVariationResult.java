/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;
import lombok.Builder;

/**
 * What a life stone roll drew; it names no item. An empty option is 0, a refused roll has none.
 *
 * @param materialCount what the character holds of the roll's material, 0 when the server does not tell
 * @param requiredMaterialCount what the next roll takes of it, 0 when the server does not tell
 */
@Builder(toBuilder = true)
public record SExVariationResult(
        int option1, int option2, int option3, long materialCount, long requiredMaterialCount, boolean success)
        implements GameServerPacket {
    public static SExVariationResult read(ByteBuf body) {
        return Bodies.parse(
                "SExVariationResult",
                body,
                in -> SExVariationResult.builder()
                        .option1(in.readIntLE())
                        .option2(in.readIntLE())
                        .option3(in.readIntLE())
                        .materialCount(in.readLongLE())
                        .requiredMaterialCount(in.readLongLE())
                        .success(in.readIntLE() != 0)
                        .build());
    }

    @Override
    public void write(ByteBuf out) {
        GameServerExOpcode.EX_VARIATION_RESULT.write(out);
        out.writeIntLE(option1);
        out.writeIntLE(option2);
        out.writeIntLE(option3);
        out.writeLongLE(materialCount);
        out.writeLongLE(requiredMaterialCount);
        out.writeIntLE(success ? 1 : 0);
    }
}
