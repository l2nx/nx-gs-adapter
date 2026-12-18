/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.Builder;

/**
 * A cast started by {@link SMagicSkillUse} takes effect on its targets.
 *
 * @param castingType the client cast bar, as in {@link SMagicSkillUse}
 * @param objectId the caster
 */
@Builder(toBuilder = true)
public record SMagicSkillLaunched(int castingType, int objectId, int skillId, int skillLevel, List<Integer> targetIds)
        implements GameServerPacket {
    public SMagicSkillLaunched {
        targetIds = List.copyOf(Objects.requireNonNull(targetIds, "targetIds"));
    }

    public static SMagicSkillLaunched read(ByteBuf body) {
        return Bodies.parse("SMagicSkillLaunched", body, in -> {
            final SMagicSkillLaunchedBuilder packet = SMagicSkillLaunched.builder()
                    .castingType(in.readIntLE())
                    .objectId(in.readIntLE())
                    .skillId(in.readIntLE())
                    .skillLevel(in.readIntLE());
            final int count = Bodies.count(in.readIntLE(), in, Integer.BYTES);
            final List<Integer> targetIds = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                targetIds.add(in.readIntLE());
            }
            return packet.targetIds(targetIds).build();
        });
    }

    @Override
    public void write(ByteBuf out) {
        out.writeByte(GameServerOpcode.MAGIC_SKILL_LAUNCHED.opcode());
        out.writeIntLE(castingType);
        out.writeIntLE(objectId);
        out.writeIntLE(skillId);
        out.writeIntLE(skillLevel);
        out.writeIntLE(targetIds.size());
        for (int targetId : targetIds) {
            out.writeIntLE(targetId);
        }
    }
}
