/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

/**
 * Attribute enchant of an item with the stone used before it.
 *
 * @param objectId the item, {@link #CANCEL} closes the window
 * @param count the most attempts to make
 */
public record CExChooseInventoryAttributeItem(int objectId, long count) implements GameClientPacket {
    public static final int CANCEL = -1;

    /** Drops the stone the server holds as chosen; until then it may refuse the character a restart or a logout. */
    public static CExChooseInventoryAttributeItem cancel() {
        return new CExChooseInventoryAttributeItem(CANCEL, 0);
    }

    public static CExChooseInventoryAttributeItem decode(ByteBuf body) {
        return Bodies.parse(
                "CExChooseInventoryAttributeItem",
                body,
                in -> new CExChooseInventoryAttributeItem(in.readIntLE(), in.readLongLE()));
    }

    @Override
    public void encode(ByteBuf out) {
        GameClientExOpcode.EX_CHOOSE_INVENTORY_ATTRIBUTE_ITEM.write(out);
        out.writeIntLE(objectId);
        out.writeLongLE(count);
    }
}
