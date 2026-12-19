/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.commands.mail.DeleteMailCommand;
import app.l2nx.gs.adapter.api.kafka.commands.mail.model.MailRefusalReason;
import app.l2nx.gs.adapter.api.kafka.events.mail.model.MailDeletionSide;
import app.l2nx.protocol.game.p557.clientpackets.CExDeleteReceivedPost;
import app.l2nx.protocol.game.p557.clientpackets.CExDeleteSentPost;
import app.l2nx.protocol.game.p557.clientpackets.GameClientPacket;
import app.l2nx.protocol.game.p557.serverpackets.PostState;
import app.l2nx.protocol.game.scenario.Step;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** The runner has verified that the mail holds no attachments and is not deleted yet: the server answers with silence. */
public final class DeleteMailScenario extends MailActionScenario {
    /** @throws ArithmeticException the id of the mail does not fit the wire */
    public DeleteMailScenario(DeleteMailCommand command) {
        super(command.getMail(), request(command), command.getSide() == MailDeletionSide.RECEIVER);
    }

    @Override
    @Nullable
    Step<MailRef, MailRefusalReason> endingOf(int message) {
        return MailMessages.ofDelete(message);
    }

    @Override
    boolean provesWithState(PostState state) {
        return state == PostState.DELETED;
    }

    private static GameClientPacket request(DeleteMailCommand command) {
        final List<Integer> mailIds = List.of(wireId(command.getMail()));
        return switch (command.getSide()) {
            case RECEIVER -> new CExDeleteReceivedPost(mailIds);
            case SENDER -> new CExDeleteSentPost(mailIds);
        };
    }
}
