/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;
import lombok.Builder;

/**
 * Outcome of a batch of attribute enchant attempts.
 *
 * @param result 0 when at least one attempt succeeded, 2 when none did
 * @param attribute the one on the item, coded as in {@link SExChooseInventoryAttributeItem}
 */
@Builder(toBuilder = true)
public record SExAttributeEnchantResult(
        int result, boolean weapon, int attribute, int previousPower, int power, int successCount, int failCount)
        implements GameServerPacket {
    public static SExAttributeEnchantResult read(ByteBuf body) {
        return Bodies.parse(
                "SExAttributeEnchantResult",
                body,
                in -> SExAttributeEnchantResult.builder()
                        .result(in.readIntLE())
                        .weapon(in.readByte() != 0)
                        .attribute(in.readUnsignedShortLE())
                        .previousPower(in.readUnsignedShortLE())
                        .power(in.readUnsignedShortLE())
                        .successCount(in.readUnsignedShortLE())
                        .failCount(in.readUnsignedShortLE())
                        .build());
    }

    @Override
    public void write(ByteBuf out) {
        GameServerExOpcode.EX_ATTRIBUTE_ENCHANT_RESULT.write(out);
        out.writeIntLE(result);
        out.writeByte(weapon ? 1 : 0);
        out.writeShortLE(attribute);
        out.writeShortLE(previousPower);
        out.writeShortLE(power);
        out.writeShortLE(successCount);
        out.writeShortLE(failCount);
    }
}
