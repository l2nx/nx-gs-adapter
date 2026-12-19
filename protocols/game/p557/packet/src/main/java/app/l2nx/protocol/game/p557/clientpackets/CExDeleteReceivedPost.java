/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** @param mailIds may be empty: answering that is the handler's job, not a decode error */
public record CExDeleteReceivedPost(List<Integer> mailIds) implements GameClientPacket {
    public CExDeleteReceivedPost {
        mailIds = List.copyOf(Objects.requireNonNull(mailIds, "mailIds"));
    }

    public static CExDeleteReceivedPost decode(ByteBuf body) {
        return Bodies.parse("CExDeleteReceivedPost", body, in -> {
            final int count = Bodies.count(in.readIntLE(), in, Integer.BYTES);
            final List<Integer> mailIds = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                mailIds.add(in.readIntLE());
            }
            return new CExDeleteReceivedPost(mailIds);
        });
    }

    @Override
    public void encode(ByteBuf out) {
        GameClientExOpcode.EX_DELETE_RECEIVED_POST.write(out);
        out.writeIntLE(mailIds.size());
        for (int mailId : mailIds) {
            out.writeIntLE(mailId);
        }
    }
}
