/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import app.l2nx.protocol.codec.PacketDecodeException;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import lombok.Builder;

/**
 * Opens the attribute window for the stone just used.
 *
 * @param stoneTemplateId the template the client shows
 * @param attribute 0 fire, 1 water, 2 wind, 3 earth, 4 holy, 5 dark
 * @param level the highest attribute level the stone raises an item to
 * @param itemObjectIds items that can carry an attribute; the server still may refuse one
 */
@Builder(toBuilder = true)
public record SExChooseInventoryAttributeItem(
        int stoneTemplateId, long stoneCount, int attribute, int level, List<Integer> itemObjectIds)
        implements GameServerPacket {
    private static final int ATTRIBUTES = 6;

    public SExChooseInventoryAttributeItem {
        if ((attribute < 0) || (attribute >= ATTRIBUTES)) {
            throw new IllegalArgumentException("Attribute " + attribute + " is outside 0.." + (ATTRIBUTES - 1));
        }
        itemObjectIds = List.copyOf(itemObjectIds);
    }

    public static SExChooseInventoryAttributeItem read(ByteBuf body) {
        return Bodies.parse("SExChooseInventoryAttributeItem", body, in -> {
            final SExChooseInventoryAttributeItemBuilder packet = SExChooseInventoryAttributeItem.builder()
                    .stoneTemplateId(in.readIntLE())
                    .stoneCount(in.readLongLE())
                    .attribute(readAttribute(in))
                    .level(in.readIntLE());
            final int count = Bodies.count(in.readIntLE(), in, Integer.BYTES);
            final List<Integer> items = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                items.add(in.readIntLE());
            }
            return packet.itemObjectIds(items).build();
        });
    }

    /** One flag per attribute, exactly one of them set. */
    private static int readAttribute(ByteBuf in) {
        int found = -1;
        for (int attribute = 0; attribute < ATTRIBUTES; attribute++) {
            if (in.readIntLE() == 0) {
                continue;
            }
            if (found >= 0) {
                throw new PacketDecodeException("SExChooseInventoryAttributeItem names two attributes");
            }
            found = attribute;
        }
        if (found < 0) {
            throw new PacketDecodeException("SExChooseInventoryAttributeItem names no attribute");
        }
        return found;
    }

    @Override
    public void write(ByteBuf out) {
        GameServerExOpcode.EX_CHOOSE_INVENTORY_ATTRIBUTE_ITEM.write(out);
        out.writeIntLE(stoneTemplateId);
        out.writeLongLE(stoneCount);
        for (int flag = 0; flag < ATTRIBUTES; flag++) {
            out.writeIntLE(flag == attribute ? 1 : 0);
        }
        out.writeIntLE(level);
        out.writeIntLE(itemObjectIds.size());
        itemObjectIds.forEach(out::writeIntLE);
    }
}
