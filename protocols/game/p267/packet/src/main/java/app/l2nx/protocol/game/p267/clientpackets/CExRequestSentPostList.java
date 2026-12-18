/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.clientpackets;

import io.netty.buffer.ByteBuf;

public record CExRequestSentPostList() {
    public static final CExRequestSentPostList INSTANCE = new CExRequestSentPostList();

    public static CExRequestSentPostList decode(ByteBuf body) {
        return INSTANCE;
    }

    public void encode(ByteBuf out) {
        GameClientExOpcode.EX_REQUEST_SENT_POST_LIST.write(out);
    }
}
