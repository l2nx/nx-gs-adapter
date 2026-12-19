/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.commands.mail.model.MailRefusalReason;
import app.l2nx.protocol.game.p557.clientpackets.GameClientPacket;
import app.l2nx.protocol.game.p557.serverpackets.GameServerExOpcode;
import app.l2nx.protocol.game.p557.serverpackets.GameServerOpcode;
import app.l2nx.protocol.game.p557.serverpackets.PostState;
import app.l2nx.protocol.game.p557.serverpackets.SExChangePostState;
import app.l2nx.protocol.game.p557.serverpackets.SSystemMsg;
import app.l2nx.protocol.game.scenario.Scenario;
import app.l2nx.protocol.game.scenario.Step;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.jspecify.annotations.Nullable;

/**
 * One request about one existing mail. Only the state change of that mail proves the action; a message without it is a
 * refusal once the replies end.
 */
abstract class MailActionScenario implements Scenario<MailRef, MailRefusalReason> {
    private final MailRef mail;
    private final GameClientPacket request;
    private final boolean receivedBox;

    private Step<MailRef, MailRefusalReason> ending = new Step.Unanswered<>(null);

    /** @param receivedBox whose list shows the change: the receiver's or the sender's */
    MailActionScenario(MailRef mail, GameClientPacket request, boolean receivedBox) {
        this.mail = mail;
        this.request = request;
        this.receivedBox = receivedBox;
    }

    static int wireId(MailRef mail) {
        return Math.toIntExact(mail.getMailId());
    }

    @Override
    public final Step<MailRef, MailRefusalReason> start() {
        return ClientPackets.send(request);
    }

    @Override
    public final Step<MailRef, MailRefusalReason> onPacket(byte[] packet) {
        final ByteBuf body = Unpooled.wrappedBuffer(packet);
        final int opcode = body.readUnsignedByte();
        if (opcode == GameServerOpcode.ACTION_FAIL.opcode()) {
            return new Step.Refused<>(MailRefusalReason.ACTIONS_DISABLED);
        }
        final boolean done;
        if (opcode == GameServerOpcode.SYSTEM_MSG.opcode()) {
            final int message = SSystemMsg.read(body).id();
            final Step<MailRef, MailRefusalReason> told = endingOf(message);
            ending = told != null ? told : ending;
            done = provesWithMessage(message);
        } else if (opcode == GameServerExOpcode.PREFIX) {
            done = provesWithExPacket(body.readUnsignedShortLE(), body);
        } else {
            done = false;
        }
        return done ? new Step.Done<>(mail) : new Step.Wait<>();
    }

    @Override
    public final Step<MailRef, MailRefusalReason> noMoreReplies() {
        return ending;
    }

    final boolean isMail(int mailId) {
        return mailId == mail.getMailId();
    }

    /** @return {@code null} when the message says nothing about the action */
    abstract @Nullable Step<MailRef, MailRefusalReason> endingOf(int message);

    abstract boolean provesWithState(PostState state);

    boolean provesWithMessage(int message) {
        return false;
    }

    boolean provesWithExPacket(int exOpcode, ByteBuf body) {
        if (exOpcode != GameServerExOpcode.EX_CHANGE_POST_STATE.opcode()) {
            return false;
        }
        final SExChangePostState changed = SExChangePostState.read(body);
        return (changed.receivedBox() == receivedBox)
                && changed.changes().stream()
                        .filter(change -> isMail(change.mailId()))
                        .anyMatch(change -> provesWithState(change.state()));
    }
}
