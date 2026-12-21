/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;
import lombok.Builder;

/**
 * @param amount how many times the entry is exchanged
 * @param enchantLevel the entry's own, sent back as the server listed it; so are the options
 */
@Builder(toBuilder = true)
public record CMultiSellChoose(
        int listId, int entryId, long amount, int enchantLevel, int option1Id, int option2Id, int option3Id)
        implements GameClientPacket {
    public static CMultiSellChoose decode(ByteBuf body) {
        return Bodies.parse(
                "CMultiSellChoose",
                body,
                in -> builder()
                        .listId(in.readIntLE())
                        .entryId(in.readIntLE())
                        .amount(in.readLongLE())
                        .enchantLevel(in.readUnsignedShortLE())
                        .option1Id(in.readIntLE())
                        .option2Id(in.readIntLE())
                        .option3Id(in.readIntLE())
                        .build());
    }

    @Override
    public void encode(ByteBuf out) {
        out.writeByte(GameClientOpcode.MULTI_SELL_CHOOSE.opcode());
        out.writeIntLE(listId);
        out.writeIntLE(entryId);
        out.writeLongLE(amount);
        out.writeShortLE(enchantLevel);
        out.writeIntLE(option1Id);
        out.writeIntLE(option2Id);
        out.writeIntLE(option3Id);
    }
}
