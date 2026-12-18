/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import io.netty.buffer.ByteBuf;

public record CExRequestLuckyGameInfo() implements GameClientPacket {
    public static final CExRequestLuckyGameInfo INSTANCE = new CExRequestLuckyGameInfo();

    public static CExRequestLuckyGameInfo decode(ByteBuf body) {
        return INSTANCE;
    }

    @Override
    public void encode(ByteBuf out) {
        GameClientExOpcode.EX_REQUEST_LUCKY_GAME_INFO.write(out);
    }
}
