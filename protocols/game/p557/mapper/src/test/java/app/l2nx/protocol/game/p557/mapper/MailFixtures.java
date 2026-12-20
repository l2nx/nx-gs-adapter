/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import static app.l2nx.protocol.game.p557.mapper.PacketFixtures.bytes;
import static app.l2nx.protocol.game.p557.mapper.PacketFixtures.written;
import static org.assertj.core.api.Assertions.assertThat;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.commands.mail.model.MailRefusalReason;
import app.l2nx.protocol.game.p557.clientpackets.GameClientPacket;
import app.l2nx.protocol.game.p557.serverpackets.SSystemMsg;
import app.l2nx.protocol.game.scenario.Step;

final class MailFixtures {
    private MailFixtures() {}

    static byte[] message(int id) {
        return bytes(new SSystemMsg(id));
    }

    static void assertSends(Step<MailRef, MailRefusalReason> step, GameClientPacket expected) {
        assertThat(step)
                .isInstanceOfSatisfying(
                        Step.Send.class,
                        send -> assertThat(send.packets()).singleElement().isEqualTo(written(expected::encode)));
    }

    static void assertWaits(Step<MailRef, MailRefusalReason> step) {
        assertThat(step).isEqualTo(new Step.Wait<>());
    }
}
