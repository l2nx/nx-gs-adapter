/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.clientpackets;

import app.l2nx.protocol.codec.Wire;
import io.netty.buffer.ByteBuf;
import java.util.Objects;

/** Sent instead of {@code CSay2} for a chat line starting with {@code //}; {@code command} excludes those two characters. */
public record CSysCmd2(String command) {
    public CSysCmd2 {
        Objects.requireNonNull(command, "command");
    }

    /** Lenient like the legacy packet: a command without its terminator still runs. */
    public static CSysCmd2 decode(ByteBuf body) {
        return new CSysCmd2(Wire.readStringToEnd(body));
    }

    public void encode(ByteBuf out) {
        out.writeByte(GameClientOpcode.SYS_CMD_2.opcode());
        Wire.writeString(out, command);
    }
}
