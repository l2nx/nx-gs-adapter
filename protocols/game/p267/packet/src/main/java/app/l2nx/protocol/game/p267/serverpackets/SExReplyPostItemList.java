/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record SExReplyPostItemList(List<ItemBlock> items) implements GameServerPacket {
    public SExReplyPostItemList {
        items = List.copyOf(Objects.requireNonNull(items, "items"));
    }

    public static SExReplyPostItemList read(ByteBuf body) {
        return Bodies.parse("SExReplyPostItemList", body, in -> {
            final int count = Bodies.count(in.readIntLE(), in, ItemBlock.BYTES);
            final List<ItemBlock> items = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                items.add(ItemBlock.read(in));
            }
            return new SExReplyPostItemList(items);
        });
    }

    @Override
    public void write(ByteBuf out) {
        GameServerExOpcode.EX_REPLY_POST_ITEM_LIST.write(out);
        out.writeIntLE(items.size());
        for (ItemBlock item : items) {
            item.write(out);
        }
    }
}
