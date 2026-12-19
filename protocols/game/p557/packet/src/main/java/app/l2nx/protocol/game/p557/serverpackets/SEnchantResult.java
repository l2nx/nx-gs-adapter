/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;
import lombok.Builder;

/**
 * @param result one of the constants; a server may send others
 * @param rewardItemTemplateId an item given for a failure; the server may only announce it
 */
@Builder(toBuilder = true)
public record SEnchantResult(
        int result, int crystalItemTemplateId, long crystalCount, int rewardItemTemplateId, long rewardCount, int level)
        implements GameServerPacket {
    public static final int SUCCESS = 0;
    public static final int DESTROYED = 1;
    /** A refusal, or an error after the scroll is gone. */
    public static final int CANCELLED = 2;

    public static final int DESTROYED_WITHOUT_CRYSTALS = 4;
    public static final int FAILED_ITEM_KEPT = 6;

    public static SEnchantResult read(ByteBuf body) {
        return Bodies.parse(
                "SEnchantResult",
                body,
                in -> SEnchantResult.builder()
                        .result(in.readIntLE())
                        .crystalItemTemplateId(in.readIntLE())
                        .crystalCount(in.readLongLE())
                        .rewardItemTemplateId(in.readIntLE())
                        .rewardCount(in.readLongLE())
                        .level(in.readIntLE())
                        .build());
    }

    @Override
    public void write(ByteBuf out) {
        out.writeByte(GameServerOpcode.ENCHANT_RESULT.opcode());
        out.writeIntLE(result);
        out.writeIntLE(crystalItemTemplateId);
        out.writeLongLE(crystalCount);
        out.writeIntLE(rewardItemTemplateId);
        out.writeLongLE(rewardCount);
        out.writeIntLE(level);
    }
}
