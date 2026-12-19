/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

public record CExCancelSendPost(int mailId) implements GameClientPacket {
    public static CExCancelSendPost decode(ByteBuf body) {
        return Bodies.parse("CExCancelSendPost", body, in -> new CExCancelSendPost(in.readIntLE()));
    }

    @Override
    public void encode(ByteBuf out) {
        GameClientExOpcode.EX_CANCEL_SEND_POST.write(out);
        out.writeIntLE(mailId);
    }
}
