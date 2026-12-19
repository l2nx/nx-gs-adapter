/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.commands.mail.AcceptMailCommand;
import app.l2nx.gs.adapter.api.kafka.commands.mail.model.MailRefusalReason;
import app.l2nx.protocol.game.p557.clientpackets.CExReceivePost;
import app.l2nx.protocol.game.p557.serverpackets.PostState;
import app.l2nx.protocol.game.scenario.Step;
import org.jspecify.annotations.Nullable;

/**
 * The runner has checked the cash on delivery and the fee against the player's consent. {@link PostState#READ} alone
 * proves nothing, opening a mail sends it too; it counts only with the received-item message.
 */
public final class AcceptMailScenario extends MailActionScenario {
    private boolean read;
    private boolean itemReceived;

    /** @throws ArithmeticException the id of the mail does not fit the wire */
    public AcceptMailScenario(AcceptMailCommand command) {
        super(command.getMail(), new CExReceivePost(wireId(command.getMail())), true);
    }

    @Override
    @Nullable
    Step<MailRef, MailRefusalReason> endingOf(int message) {
        return MailMessages.ofAccept(message);
    }

    @Override
    boolean provesWithMessage(int message) {
        itemReceived |= message == MailMessages.MSG_ITEM_RECEIVED;
        return read && itemReceived;
    }

    @Override
    boolean provesWithState(PostState state) {
        read |= state == PostState.READ;
        return (state == PostState.ATTACHMENTS_TAKEN) || (read && itemReceived);
    }
}
