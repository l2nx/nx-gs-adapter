/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

public record CExReceivePost(int mailId) implements GameClientPacket {
    public static CExReceivePost decode(ByteBuf body) {
        return Bodies.parse("CExReceivePost", body, in -> new CExReceivePost(in.readIntLE()));
    }

    @Override
    public void encode(ByteBuf out) {
        GameClientExOpcode.EX_RECEIVE_POST.write(out);
        out.writeIntLE(mailId);
    }
}
