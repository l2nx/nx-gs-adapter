/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import app.l2nx.protocol.codec.PacketDecodeException;
import app.l2nx.protocol.codec.Wire;
import app.l2nx.protocol.game.p557.OptionalText;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.Builder;

/**
 * An opened received mail. The mails of the auction house carry more fields after the sender type and have no record.
 *
 * @param senderType 0 for a player's mail, any other value for a mail of the server
 * @param senderName {@code null} when the mail has none, as are {@code subject} and {@code body}
 * @param codAdena the amount the receiver pays, 0 without cash on delivery
 */
@Builder(toBuilder = true)
public record SExReplyReceivedPost(
        int senderType,
        int mailId,
        boolean codPending,
        String senderName,
        String subject,
        String body,
        List<Item> attachments,
        long codAdena,
        boolean withItems,
        boolean returned)
        implements GameServerPacket {
    private static final int AUCTION_ITEM_RETURNED = 4;
    private static final int AUCTION_ITEM_SOLD = 5;

    public SExReplyReceivedPost {
        OptionalText.requireNotEmpty(senderName, "senderName");
        OptionalText.requireNotEmpty(subject, "subject");
        OptionalText.requireNotEmpty(body, "body");
        attachments = List.copyOf(Objects.requireNonNull(attachments, "attachments"));
    }

    public static SExReplyReceivedPost read(ByteBuf body) {
        return Bodies.parse("SExReplyReceivedPost", body, in -> {
            final int senderType = in.readIntLE();
            if ((senderType == AUCTION_ITEM_RETURNED) || (senderType == AUCTION_ITEM_SOLD)) {
                throw new PacketDecodeException("SExReplyReceivedPost of the auction house, type " + senderType);
            }
            final SExReplyReceivedPostBuilder mail =
                    builder().senderType(senderType).mailId(in.readIntLE()).codPending(in.readIntLE() != 0);
            in.skipBytes(4);
            return mail.senderName(OptionalText.read(in))
                    .subject(OptionalText.read(in))
                    .body(OptionalText.read(in))
                    .attachments(readAttachments(in))
                    .codAdena(in.readLongLE())
                    .withItems(in.readIntLE() != 0)
                    .returned(in.readIntLE() != 0)
                    .build();
        });
    }

    @Override
    public void write(ByteBuf out) {
        GameServerExOpcode.EX_REPLY_RECEIVED_POST.write(out);
        out.writeIntLE(senderType);
        out.writeIntLE(mailId);
        out.writeIntLE(codPending ? 1 : 0);
        out.writeIntLE(0);
        Wire.writeString(out, senderName);
        Wire.writeString(out, subject);
        Wire.writeString(out, body);
        out.writeIntLE(attachments.size());
        for (Item item : attachments) {
            item.write(out);
            out.writeIntLE(item.objectId());
        }
        out.writeLongLE(codAdena);
        out.writeIntLE(withItems ? 1 : 0);
        out.writeIntLE(returned ? 1 : 0);
    }

    private static List<Item> readAttachments(ByteBuf in) {
        final int count = Bodies.count(in.readIntLE(), in, Item.MIN_BYTES + Integer.BYTES);
        final List<Item> attachments = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            attachments.add(Item.read(in));
            in.skipBytes(Integer.BYTES); // the object id once more
        }
        return attachments;
    }
}
