/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

public record CExSelectedQuestZoneid(int questZoneId) implements GameClientPacket {
    public static CExSelectedQuestZoneid decode(ByteBuf body) {
        return Bodies.parse("CExSelectedQuestZoneid", body, in -> new CExSelectedQuestZoneid(in.readIntLE()));
    }

    @Override
    public void encode(ByteBuf out) {
        GameClientExOpcode.EX_SELECTED_QUEST_ZONEID.write(out);
        out.writeIntLE(questZoneId);
    }
}
