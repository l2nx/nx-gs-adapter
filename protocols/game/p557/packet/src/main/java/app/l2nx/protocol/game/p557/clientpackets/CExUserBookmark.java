/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

/**
 * The requests of the My Teleports window, one ex opcode told apart by the sub-id after it. Saving, changing and
 * deleting a teleport bookmark have no record.
 */
public sealed interface CExUserBookmark extends GameClientPacket
        permits CExUserBookmarkSlotInfo, CExUserBookmarkTeleport {
    /** @return {@code null} when the sub-id has no record */
    static CExUserBookmark decode(ByteBuf body) {
        return Bodies.parse("CExUserBookmark", body, in -> {
            final int subId = in.readIntLE();
            return switch (subId) {
                case CExUserBookmarkSlotInfo.SUB_ID -> CExUserBookmarkSlotInfo.INSTANCE;
                case CExUserBookmarkTeleport.SUB_ID -> new CExUserBookmarkTeleport(in.readIntLE());
                default -> null;
            };
        });
    }
}
