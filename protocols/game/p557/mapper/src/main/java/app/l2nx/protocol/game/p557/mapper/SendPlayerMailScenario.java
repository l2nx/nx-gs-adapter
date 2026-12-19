/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.commands.mail.SendPlayerMailCommand;
import app.l2nx.gs.adapter.api.kafka.commands.mail.model.MailRefusalReason;
import app.l2nx.gs.adapter.api.kafka.commands.mail.model.PlayerMailItem;
import app.l2nx.protocol.codec.PacketDecodeException;
import app.l2nx.protocol.game.p557.clientpackets.CExRequestSentPostList;
import app.l2nx.protocol.game.p557.clientpackets.CExSendPost;
import app.l2nx.protocol.game.p557.serverpackets.GameServerExOpcode;
import app.l2nx.protocol.game.p557.serverpackets.GameServerOpcode;
import app.l2nx.protocol.game.p557.serverpackets.SExReplyWritePost;
import app.l2nx.protocol.game.p557.serverpackets.SExShowSentPostList;
import app.l2nx.protocol.game.p557.serverpackets.SSystemMsg;
import app.l2nx.protocol.game.scenario.Scenario;
import app.l2nx.protocol.game.scenario.Step;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * The reply does not name the mail, so the sent list before and after gives its id. The runner has verified the
 * attachments: the server may drop a list it dislikes and still send the mail.
 */
public final class SendPlayerMailScenario implements Scenario<MailRef, MailRefusalReason> {
    private final CExSendPost request;

    private enum Phase {
        LISTING,
        SENDING,
        LOCATING
    }

    private Phase phase = Phase.LISTING;
    private Set<MailRef> sentBefore = Set.of();
    private boolean itemRejected;
    private Step<MailRef, MailRefusalReason> ending = new Step.Unanswered<>(null);

    /**
     * @param adenaItemId the character's stack of adena, {@code null} only when the command attaches none
     * @throws ArithmeticException an id does not fit the wire
     * @throws IllegalArgumentException the attached adena has no stack, or a text cannot be written to the packet
     */
    public SendPlayerMailScenario(SendPlayerMailCommand command, @Nullable Long adenaItemId) {
        final Long codAdena = command.getCodAdena();
        this.request = CExSendPost.builder()
                .receiverName(command.getReceiverName())
                .cashOnDelivery(codAdena != null)
                .subject(command.getTitle())
                .body(command.getBody())
                .attachments(attachments(command, adenaItemId))
                .codAdena(codAdena == null ? 0 : codAdena)
                .build();
    }

    @Override
    public Step<MailRef, MailRefusalReason> start() {
        return ClientPackets.send(CExRequestSentPostList.INSTANCE);
    }

    @Override
    public Step<MailRef, MailRefusalReason> onPacket(byte[] packet) {
        final ByteBuf body = Unpooled.wrappedBuffer(packet);
        final int opcode = body.readUnsignedByte();
        if (opcode == GameServerExOpcode.PREFIX) {
            return onExPacket(body.readUnsignedShortLE(), body);
        }
        if (phase != Phase.SENDING) {
            return new Step.Wait<>();
        }
        if (opcode == GameServerOpcode.ACTION_FAIL.opcode()) {
            return new Step.Refused<>(MailRefusalReason.ACTIONS_DISABLED);
        }
        if (opcode == GameServerOpcode.SYSTEM_MSG.opcode()) {
            final int message = SSystemMsg.read(body).id();
            itemRejected |= message == MailMessages.MSG_ITEM_CANNOT_BE_SENT;
            final Step<MailRef, MailRefusalReason> told = MailMessages.ofSend(message);
            ending = told != null ? told : ending;
        }
        return new Step.Wait<>();
    }

    @Override
    public Step<MailRef, MailRefusalReason> noMoreReplies() {
        if (phase == Phase.LOCATING) {
            throw new IllegalStateException("The mail was sent and the sent list did not come");
        }
        return ending;
    }

    private Step<MailRef, MailRefusalReason> onExPacket(int exOpcode, ByteBuf body) {
        final boolean sentList = exOpcode == GameServerExOpcode.EX_SHOW_SENT_POST_LIST.opcode();
        return switch (phase) {
            case LISTING -> sentList ? send(body) : new Step.Wait<>();
            case SENDING ->
                exOpcode == GameServerExOpcode.EX_REPLY_WRITE_POST.opcode()
                        ? onReply(SExReplyWritePost.read(body))
                        : new Step.Wait<>();
            case LOCATING -> sentList ? locate(SExShowSentPostList.read(body)) : new Step.Wait<>();
        };
    }

    private Step<MailRef, MailRefusalReason> send(ByteBuf body) {
        final SExShowSentPostList before;
        try {
            before = SExShowSentPostList.read(body);
        } catch (PacketDecodeException e) {
            // Nothing is sent yet, so this is not an unknown outcome.
            return new Step.Unanswered<>(null);
        }
        sentBefore = before.mails().stream().map(SendPlayerMailScenario::ref).collect(Collectors.toUnmodifiableSet());
        phase = Phase.SENDING;
        return ClientPackets.send(request);
    }

    private Step<MailRef, MailRefusalReason> onReply(SExReplyWritePost reply) {
        if (!reply.sent()) {
            return ending;
        }
        if (itemRejected) {
            throw new IllegalStateException("The server rejected an item and sent the mail");
        }
        phase = Phase.LOCATING;
        return ClientPackets.send(CExRequestSentPostList.INSTANCE);
    }

    private Step<MailRef, MailRefusalReason> locate(SExShowSentPostList after) {
        final List<SExShowSentPostList.Mail> sent = after.mails().stream()
                .filter(mail -> !sentBefore.contains(ref(mail)))
                .filter(mail -> request.receiverName().equalsIgnoreCase(mail.receiverName()))
                .toList();
        if (sent.size() != 1) {
            throw new IllegalStateException(sent.size() + " new mails to the receiver in the sent list, not one");
        }
        return new Step.Done<>(ref(sent.getFirst()));
    }

    private static MailRef ref(SExShowSentPostList.Mail mail) {
        return new MailRef(mail.mailId(), Instant.ofEpochSecond(mail.expiresAt()));
    }

    private static List<CExSendPost.Attachment> attachments(SendPlayerMailCommand command, @Nullable Long adenaItemId) {
        final List<CExSendPost.Attachment> attachments = new ArrayList<>();
        for (PlayerMailItem item : command.getItems()) {
            attachments.add(new CExSendPost.Attachment(Math.toIntExact(item.getItemId()), item.getCount()));
        }
        final Long adena = command.getAdena();
        if (adena != null) {
            if (adenaItemId == null) {
                throw new IllegalArgumentException("adenaItemId is required for attached adena");
            }
            attachments.add(new CExSendPost.Attachment(Math.toIntExact(adenaItemId), adena));
        }
        return attachments;
    }
}
