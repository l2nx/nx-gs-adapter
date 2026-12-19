/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.commands.mail.ReturnMailCommand;
import app.l2nx.gs.adapter.api.kafka.commands.mail.model.MailRefusalReason;
import app.l2nx.protocol.game.p557.clientpackets.CExRejectPost;
import app.l2nx.protocol.game.p557.serverpackets.PostState;
import app.l2nx.protocol.game.scenario.Step;
import org.jspecify.annotations.Nullable;

/** The runner has verified that the mail can be returned: the server answers any other with silence. */
public final class ReturnMailScenario extends MailActionScenario {
    /** @throws ArithmeticException the id of the mail does not fit the wire */
    public ReturnMailScenario(ReturnMailCommand command) {
        super(command.getMail(), new CExRejectPost(wireId(command.getMail())), true);
    }

    @Override
    @Nullable
    Step<MailRef, MailRefusalReason> endingOf(int message) {
        return MailMessages.ofReturn(message);
    }

    @Override
    boolean provesWithState(PostState state) {
        return state == PostState.ATTACHMENTS_TAKEN;
    }
}
