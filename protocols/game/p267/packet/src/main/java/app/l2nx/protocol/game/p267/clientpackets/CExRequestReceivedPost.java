/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

public record CExRequestReceivedPost(int mailId) {
    public static CExRequestReceivedPost decode(ByteBuf body) {
        return Bodies.parse("CExRequestReceivedPost", body, in -> new CExRequestReceivedPost(in.readIntLE()));
    }

    public void encode(ByteBuf out) {
        GameClientExOpcode.EX_REQUEST_RECEIVED_POST.write(out);
        out.writeIntLE(mailId);
    }
}
