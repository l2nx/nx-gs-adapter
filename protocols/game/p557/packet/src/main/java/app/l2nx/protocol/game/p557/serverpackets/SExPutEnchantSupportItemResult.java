/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

/** @param objectId the support item now in the enchant window, {@link #REFUSED} when the server does not take it */
public record SExPutEnchantSupportItemResult(int objectId) implements GameServerPacket {
    public static final int REFUSED = 0;

    public static SExPutEnchantSupportItemResult read(ByteBuf body) {
        return Bodies.parse(
                "SExPutEnchantSupportItemResult", body, in -> new SExPutEnchantSupportItemResult(in.readIntLE()));
    }

    @Override
    public void write(ByteBuf out) {
        GameServerExOpcode.EX_PUT_ENCHANT_SUPPORT_ITEM_RESULT.write(out);
        out.writeIntLE(objectId);
    }
}
