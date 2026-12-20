/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.gs.adapter.api.kafka.commands.CommandInitiator;
import app.l2nx.protocol.game.p557.serverpackets.GameServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import java.util.UUID;
import java.util.function.Consumer;

final class PacketFixtures {
    static final CommandInitiator INITIATOR = CommandInitiator.builder()
            .source(CommandInitiator.USER_SOURCE)
            .userId(new UUID(0, 2))
            .build();

    private PacketFixtures() {}

    static byte[] bytes(GameServerPacket packet) {
        return written(packet::write);
    }

    static byte[] written(Consumer<ByteBuf> writer) {
        final ByteBuf out = Unpooled.buffer();
        writer.accept(out);
        return ByteBufUtil.getBytes(out);
    }
}
