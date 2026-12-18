/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.clientpackets;

import app.l2nx.protocol.codec.Bodies;
import io.netty.buffer.ByteBuf;

public record CExAdenlabTranscendProb(int bossId) implements GameClientPacket {
    public static CExAdenlabTranscendProb decode(ByteBuf body) {
        return Bodies.parse("CExAdenlabTranscendProb", body, in -> new CExAdenlabTranscendProb(in.readIntLE()));
    }

    @Override
    public void encode(ByteBuf out) {
        GameClientExOpcode.EX_ADENLAB_TRANSCEND_PROB.write(out);
        out.writeIntLE(bossId);
    }
}
