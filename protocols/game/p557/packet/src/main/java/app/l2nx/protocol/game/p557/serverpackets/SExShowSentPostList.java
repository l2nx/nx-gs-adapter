/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import app.l2nx.protocol.codec.Wire;
import app.l2nx.protocol.game.p557.OptionalText;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.Builder;

/** @param serverTime the server's clock in Unix seconds */
@Builder(toBuilder = true)
public record SExShowSentPostList(int serverTime, List<Mail> mails) implements GameServerPacket {
    public SExShowSentPostList {
        mails = List.copyOf(Objects.requireNonNull(mails, "mails"));
    }

    public static SExShowSentPostList read(ByteBuf body) {
        return Bodies.parse("SExShowSentPostList", body, in -> {
            final int serverTime = in.readIntLE();
            final int count = Bodies.count(in.readIntLE(), in, Mail.MIN_BYTES);
            final List<Mail> mails = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                mails.add(Mail.read(in));
            }
            return new SExShowSentPostList(serverTime, mails);
        });
    }

    @Override
    public void write(ByteBuf out) {
        GameServerExOpcode.EX_SHOW_SENT_POST_LIST.write(out);
        out.writeIntLE(serverTime);
        out.writeIntLE(mails.size());
        mails.forEach(mail -> mail.write(out));
    }

    /**
     * @param subject {@code null} when the mail has none
     * @param receiverName {@code null} when the server does not know the name
     * @param expiresAt Unix seconds
     * @param unknown1 servers disagree: always 1, or 0 for a player's mail and 1 for any other
     */
    @Builder(toBuilder = true)
    public record Mail(
            int mailId,
            String subject,
            String receiverName,
            boolean codPending,
            int expiresAt,
            boolean unread,
            int unknown1,
            boolean withItems) {
        private static final int MIN_BYTES = Integer.BYTES + (2 * Short.BYTES) + (6 * Integer.BYTES);

        public Mail {
            OptionalText.requireNotEmpty(subject, "subject");
            OptionalText.requireNotEmpty(receiverName, "receiverName");
        }

        private static Mail read(ByteBuf in) {
            final Mail mail = Mail.builder()
                    .mailId(in.readIntLE())
                    .subject(OptionalText.read(in))
                    .receiverName(OptionalText.read(in))
                    .codPending(in.readIntLE() != 0)
                    .expiresAt(in.readIntLE())
                    .unread(in.readIntLE() != 0)
                    .unknown1(in.readIntLE())
                    .withItems(in.readIntLE() != 0)
                    .build();
            in.skipBytes(4);
            return mail;
        }

        private void write(ByteBuf out) {
            out.writeIntLE(mailId);
            Wire.writeString(out, subject);
            Wire.writeString(out, receiverName);
            out.writeIntLE(codPending ? 1 : 0);
            out.writeIntLE(expiresAt);
            out.writeIntLE(unread ? 1 : 0);
            out.writeIntLE(unknown1);
            out.writeIntLE(withItems ? 1 : 0);
            out.writeIntLE(0);
        }
    }
}
