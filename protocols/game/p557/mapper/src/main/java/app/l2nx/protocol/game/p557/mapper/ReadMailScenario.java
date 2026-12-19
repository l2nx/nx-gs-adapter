/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.commands.mail.ReadMailCommand;
import app.l2nx.gs.adapter.api.kafka.commands.mail.model.MailRefusalReason;
import app.l2nx.protocol.game.p557.clientpackets.CExRequestReceivedPost;
import app.l2nx.protocol.game.p557.serverpackets.PostState;
import app.l2nx.protocol.game.scenario.Step;
import org.jspecify.annotations.Nullable;

/** Opens the mail. The server also sends the mail itself, which proves nothing the state change does not. */
public final class ReadMailScenario extends MailActionScenario {
    /** @throws ArithmeticException the id of the mail does not fit the wire */
    public ReadMailScenario(ReadMailCommand command) {
        super(command.getMail(), new CExRequestReceivedPost(wireId(command.getMail())), true);
    }

    @Override
    @Nullable
    Step<MailRef, MailRefusalReason> endingOf(int message) {
        return null;
    }

    @Override
    boolean provesWithState(PostState state) {
        return state == PostState.READ;
    }
}
