/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.commands.mail.CancelMailCommand;
import app.l2nx.gs.adapter.api.kafka.commands.mail.model.MailRefusalReason;
import app.l2nx.protocol.game.p557.clientpackets.CExCancelSendPost;
import app.l2nx.protocol.game.p557.serverpackets.PostState;
import app.l2nx.protocol.game.scenario.Step;
import org.jspecify.annotations.Nullable;

public final class CancelMailScenario extends MailActionScenario {
    /** @throws ArithmeticException the id of the mail does not fit the wire */
    public CancelMailScenario(CancelMailCommand command) {
        super(command.getMail(), new CExCancelSendPost(wireId(command.getMail())), false);
    }

    @Override
    @Nullable
    Step<MailRef, MailRefusalReason> endingOf(int message) {
        return MailMessages.ofCancel(message);
    }

    @Override
    boolean provesWithState(PostState state) {
        return state == PostState.DELETED;
    }
}
