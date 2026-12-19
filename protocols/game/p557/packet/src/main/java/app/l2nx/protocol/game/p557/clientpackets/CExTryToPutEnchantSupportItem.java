/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;
import lombok.Builder;

/** @param objectId the item to enchant, already in the window */
@Builder(toBuilder = true)
public record CExTryToPutEnchantSupportItem(int supportObjectId, int objectId) implements GameClientPacket {
    public static CExTryToPutEnchantSupportItem decode(ByteBuf body) {
        return Bodies.parse(
                "CExTryToPutEnchantSupportItem",
                body,
                in -> new CExTryToPutEnchantSupportItem(in.readIntLE(), in.readIntLE()));
    }

    @Override
    public void encode(ByteBuf out) {
        GameClientExOpcode.EX_TRY_TO_PUT_ENCHANT_SUPPORT_ITEM.write(out);
        out.writeIntLE(supportObjectId);
        out.writeIntLE(objectId);
    }
}
