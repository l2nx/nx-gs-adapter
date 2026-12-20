/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import app.l2nx.protocol.codec.PacketDecodeException;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;

/** @param params null when the parameters of a read frame are unreadable; such a message cannot be written */
public record SSystemMsg(int id, List<SystemMessageParam> params) implements GameServerPacket {
    private static final int MAX_ID = 0xFFFF;

    public SSystemMsg {
        if ((id < 0) || (id > MAX_ID)) {
            throw new IllegalArgumentException("Message id " + id + " is outside 0.." + MAX_ID);
        }
        params = params == null ? null : List.copyOf(params);
    }

    public SSystemMsg(int id) {
        this(id, List.of());
    }

    public static SSystemMsg read(ByteBuf body) {
        return Bodies.parse("SSystemMsg", body, in -> new SSystemMsg(in.readUnsignedShortLE(), readParams(in)));
    }

    /** Most readers need only the id, so a parameter this class does not know must not cost them the message. */
    private static List<SystemMessageParam> readParams(ByteBuf in) {
        try {
            final int count = Bodies.count(in.readUnsignedByte(), in, SystemMessageParam.MIN_BYTES);
            final List<SystemMessageParam> params = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                params.add(SystemMessageParam.read(in));
            }
            return params;
        } catch (PacketDecodeException | IndexOutOfBoundsException e) {
            return null;
        }
    }

    @Override
    public void write(ByteBuf out) {
        out.writeByte(GameServerOpcode.SYSTEM_MSG.opcode());
        out.writeShortLE(id);
        out.writeByte(params.size());
        for (SystemMessageParam param : params) {
            out.writeByte(param.type());
            param.writeValue(out);
        }
    }
}
