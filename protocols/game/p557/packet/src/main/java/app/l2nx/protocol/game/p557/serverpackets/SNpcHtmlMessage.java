/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import app.l2nx.protocol.codec.Wire;
import app.l2nx.protocol.game.p557.OptionalText;
import io.netty.buffer.ByteBuf;
import lombok.Builder;

/**
 * @param npcObjectId 0 when the page is not an NPC's
 * @param html {@code null} when the server sends an empty page
 * @param itemId the item that opened the page, 0 when none did
 * @param soundMode 0 plays the sound of an opened window
 * @param windowSize 0 for the usual size
 */
@Builder(toBuilder = true)
public record SNpcHtmlMessage(int npcObjectId, String html, int itemId, int soundMode, int windowSize)
        implements GameServerPacket {
    public SNpcHtmlMessage {
        OptionalText.requireNotEmpty(html, "html");
    }

    public static SNpcHtmlMessage read(ByteBuf body) {
        return Bodies.parse(
                "SNpcHtmlMessage",
                body,
                in -> new SNpcHtmlMessage(
                        in.readIntLE(), OptionalText.read(in), in.readIntLE(), in.readIntLE(), in.readUnsignedByte()));
    }

    @Override
    public void write(ByteBuf out) {
        out.writeByte(GameServerOpcode.NPC_HTML_MESSAGE.opcode());
        out.writeIntLE(npcObjectId);
        Wire.writeString(out, html);
        out.writeIntLE(itemId);
        out.writeIntLE(soundMode);
        out.writeByte(windowSize);
    }
}
