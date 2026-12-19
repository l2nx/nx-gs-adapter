/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import app.l2nx.protocol.game.p557.clientpackets.GameClientPacket;
import app.l2nx.protocol.game.scenario.Step;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import java.util.List;

final class ClientPackets {
    private ClientPackets() {}

    static <R, F extends Enum<F>> Step<R, F> send(GameClientPacket packet) {
        final ByteBuf out = Unpooled.buffer();
        packet.encode(out);
        return new Step.Send<>(List.of(ByteBufUtil.getBytes(out)));
    }
}
