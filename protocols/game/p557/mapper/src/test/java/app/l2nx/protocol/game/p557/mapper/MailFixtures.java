/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import app.l2nx.gs.adapter.api.domain.mail.MailRef;
import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.gs.adapter.api.kafka.commands.mail.model.MailRefusalReason;
import app.l2nx.protocol.game.p557.clientpackets.GameClientPacket;
import app.l2nx.protocol.game.p557.serverpackets.GameServerPacket;
import app.l2nx.protocol.game.p557.serverpackets.SSystemMsg;
import app.l2nx.protocol.game.scenario.Step;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import java.util.UUID;
import java.util.function.Consumer;

final class MailFixtures {
    static final CommandInitiator INITIATOR = CommandInitiator.builder()
            .source(CommandInitiator.USER_SOURCE)
            .userId(new UUID(0, 2))
            .build();

    private MailFixtures() {}

    static byte[] bytes(GameServerPacket packet) {
        return written(packet::write);
    }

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

    private static byte[] written(Consumer<ByteBuf> writer) {
        final ByteBuf out = Unpooled.buffer();
        writer.accept(out);
        return ByteBufUtil.getBytes(out);
    }
}
