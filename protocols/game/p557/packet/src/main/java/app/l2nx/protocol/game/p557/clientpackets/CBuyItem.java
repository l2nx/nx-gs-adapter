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

public record CBuyItem(int listId, List<Line> items) implements GameClientPacket {
    private static final int LINE_BYTES = Integer.BYTES + Long.BYTES;

    public CBuyItem {
        items = List.copyOf(Objects.requireNonNull(items, "items"));
    }

    public record Line(int itemId, long count) {}

    public static CBuyItem decode(ByteBuf body) {
        return Bodies.parse("CBuyItem", body, in -> {
            final int listId = in.readIntLE();
            final int count = Bodies.count(in.readIntLE(), in, LINE_BYTES);
            final List<Line> items = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                items.add(new Line(in.readIntLE(), in.readLongLE()));
            }
            return new CBuyItem(listId, items);
        });
    }

    @Override
    public void encode(ByteBuf out) {
        out.writeByte(GameClientOpcode.BUY_ITEM.opcode());
        out.writeIntLE(listId);
        out.writeIntLE(items.size());
        for (Line item : items) {
            out.writeIntLE(item.itemId());
            out.writeLongLE(item.count());
        }
    }
}
