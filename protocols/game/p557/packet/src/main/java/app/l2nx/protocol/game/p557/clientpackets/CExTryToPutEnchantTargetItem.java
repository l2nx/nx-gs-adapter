/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

public record CExTryToPutEnchantTargetItem(int objectId) implements GameClientPacket {
    public static CExTryToPutEnchantTargetItem decode(ByteBuf body) {
        return Bodies.parse(
                "CExTryToPutEnchantTargetItem", body, in -> new CExTryToPutEnchantTargetItem(in.readIntLE()));
    }

    @Override
    public void encode(ByteBuf out) {
        GameClientExOpcode.EX_TRY_TO_PUT_ENCHANT_TARGET_ITEM.write(out);
        out.writeIntLE(objectId);
    }
}
