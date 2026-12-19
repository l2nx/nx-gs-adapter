/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;
import lombok.Builder;

@Builder(toBuilder = true)
public record CExApplyVariationOption(int objectId, int option1, int option2, int option3) implements GameClientPacket {
    public static CExApplyVariationOption decode(ByteBuf body) {
        return Bodies.parse(
                "CExApplyVariationOption",
                body,
                in -> new CExApplyVariationOption(in.readIntLE(), in.readIntLE(), in.readIntLE(), in.readIntLE()));
    }

    @Override
    public void encode(ByteBuf out) {
        GameClientExOpcode.EX_APPLY_VARIATION_OPTION.write(out);
        out.writeIntLE(objectId);
        out.writeIntLE(option1);
        out.writeIntLE(option2);
        out.writeIntLE(option3);
    }
}
