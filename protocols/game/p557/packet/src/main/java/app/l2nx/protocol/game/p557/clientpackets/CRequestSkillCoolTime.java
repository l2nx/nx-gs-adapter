/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import io.netty.buffer.ByteBuf;

public record CRequestSkillCoolTime() implements GameClientPacket {
    public static final CRequestSkillCoolTime INSTANCE = new CRequestSkillCoolTime();

    public static CRequestSkillCoolTime decode(ByteBuf body) {
        return INSTANCE;
    }

    @Override
    public void encode(ByteBuf out) {
        out.writeByte(GameClientOpcode.REQUEST_SKILL_COOL_TIME.opcode());
    }
}
