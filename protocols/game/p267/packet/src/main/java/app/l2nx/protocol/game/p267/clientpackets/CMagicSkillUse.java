/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;
import lombok.Builder;

@Builder(toBuilder = true)
public record CMagicSkillUse(int skillId, boolean ctrlPressed, boolean shiftPressed) {
    public static CMagicSkillUse decode(ByteBuf body) {
        return Bodies.parse(
                "CMagicSkillUse",
                body,
                in -> CMagicSkillUse.builder()
                        .skillId(in.readIntLE())
                        .ctrlPressed(in.readIntLE() != 0)
                        .shiftPressed(in.readByte() != 0)
                        .build());
    }

    public void encode(ByteBuf out) {
        out.writeByte(GameClientOpcode.MAGIC_SKILL_USE.opcode());
        out.writeIntLE(skillId);
        out.writeIntLE(ctrlPressed ? 1 : 0);
        out.writeByte(shiftPressed ? 1 : 0);
    }
}
