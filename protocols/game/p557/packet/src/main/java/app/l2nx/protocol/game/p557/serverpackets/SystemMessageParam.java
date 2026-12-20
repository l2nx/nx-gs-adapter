/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.PacketDecodeException;
import app.l2nx.protocol.codec.Wire;
import io.netty.buffer.ByteBuf;
import lombok.Builder;

public sealed interface SystemMessageParam {
    int TEXT = 0;
    int INT_NUMBER = 1;
    int NPC_NAME = 2;
    int ITEM_NAME = 3;
    int SKILL_NAME = 4;
    int CASTLE_NAME = 5;
    int LONG_NUMBER = 6;
    int ZONE_NAME = 7;
    int ELEMENT_NAME = 9;
    int INSTANCE_NAME = 10;
    int DOOR_NAME = 11;
    int PLAYER_NAME = 12;
    int SYSTEM_STRING = 13;
    int CLASS_NAME = 15;
    int POPUP = 16;
    int BYTE_NUMBER = 20;

    /** The type code and the shortest value, one byte. */
    int MIN_BYTES = 1 + 1;

    int type();

    void writeValue(ByteBuf out);

    static SystemMessageParam read(ByteBuf in) {
        final int type = in.readUnsignedByte();
        return switch (type) {
            case TEXT -> new Text(Wire.readString(in));
            case INT_NUMBER -> new IntNumber(in.readIntLE());
            case NPC_NAME -> new NpcName(in.readIntLE());
            case ITEM_NAME -> new ItemName(in.readIntLE());
            case SKILL_NAME ->
                SkillName.builder()
                        .id(in.readIntLE())
                        .level(in.readUnsignedShortLE())
                        .subLevel(in.readUnsignedShortLE())
                        .build();
            case CASTLE_NAME -> new CastleName(in.readUnsignedShortLE());
            case LONG_NUMBER -> new LongNumber(in.readLongLE());
            case ZONE_NAME ->
                ZoneName.builder()
                        .x(in.readIntLE())
                        .y(in.readIntLE())
                        .z(in.readIntLE())
                        .build();
            case ELEMENT_NAME -> new ElementName(in.readUnsignedByte());
            case INSTANCE_NAME -> new InstanceName(in.readUnsignedShortLE());
            case DOOR_NAME -> new DoorName(in.readIntLE());
            case PLAYER_NAME -> new PlayerName(Wire.readString(in));
            case SYSTEM_STRING -> new SystemString(in.readUnsignedShortLE());
            case CLASS_NAME -> new ClassName(in.readUnsignedShortLE());
            case POPUP ->
                Popup.builder()
                        .targetObjectId(in.readIntLE())
                        .attackerObjectId(in.readIntLE())
                        .value(in.readIntLE())
                        .build();
            case BYTE_NUMBER -> new ByteNumber(in.readUnsignedByte());
            default -> throw new PacketDecodeException("Unknown SSystemMsg parameter type " + type);
        };
    }

    record Text(String value) implements SystemMessageParam {
        @Override
        public int type() {
            return TEXT;
        }

        @Override
        public void writeValue(ByteBuf out) {
            Wire.writeString(out, value);
        }
    }

    record IntNumber(int value) implements SystemMessageParam {
        @Override
        public int type() {
            return INT_NUMBER;
        }

        @Override
        public void writeValue(ByteBuf out) {
            out.writeIntLE(value);
        }
    }

    /** @param npcId as sent: the template id plus 1000000 */
    record NpcName(int npcId) implements SystemMessageParam {
        @Override
        public int type() {
            return NPC_NAME;
        }

        @Override
        public void writeValue(ByteBuf out) {
            out.writeIntLE(npcId);
        }
    }

    record ItemName(int itemId) implements SystemMessageParam {
        @Override
        public int type() {
            return ITEM_NAME;
        }

        @Override
        public void writeValue(ByteBuf out) {
            out.writeIntLE(itemId);
        }
    }

    @Builder(toBuilder = true)
    record SkillName(int id, int level, int subLevel) implements SystemMessageParam {
        @Override
        public int type() {
            return SKILL_NAME;
        }

        @Override
        public void writeValue(ByteBuf out) {
            out.writeIntLE(id);
            out.writeShortLE(level);
            out.writeShortLE(subLevel);
        }
    }

    record CastleName(int castleId) implements SystemMessageParam {
        @Override
        public int type() {
            return CASTLE_NAME;
        }

        @Override
        public void writeValue(ByteBuf out) {
            out.writeShortLE(castleId);
        }
    }

    record LongNumber(long value) implements SystemMessageParam {
        @Override
        public int type() {
            return LONG_NUMBER;
        }

        @Override
        public void writeValue(ByteBuf out) {
            out.writeLongLE(value);
        }
    }

    @Builder(toBuilder = true)
    record ZoneName(int x, int y, int z) implements SystemMessageParam {
        @Override
        public int type() {
            return ZONE_NAME;
        }

        @Override
        public void writeValue(ByteBuf out) {
            out.writeIntLE(x);
            out.writeIntLE(y);
            out.writeIntLE(z);
        }
    }

    record ElementName(int element) implements SystemMessageParam {
        @Override
        public int type() {
            return ELEMENT_NAME;
        }

        @Override
        public void writeValue(ByteBuf out) {
            out.writeByte(element);
        }
    }

    record InstanceName(int instanceId) implements SystemMessageParam {
        @Override
        public int type() {
            return INSTANCE_NAME;
        }

        @Override
        public void writeValue(ByteBuf out) {
            out.writeShortLE(instanceId);
        }
    }

    record DoorName(int doorId) implements SystemMessageParam {
        @Override
        public int type() {
            return DOOR_NAME;
        }

        @Override
        public void writeValue(ByteBuf out) {
            out.writeIntLE(doorId);
        }
    }

    record PlayerName(String name) implements SystemMessageParam {
        @Override
        public int type() {
            return PLAYER_NAME;
        }

        @Override
        public void writeValue(ByteBuf out) {
            Wire.writeString(out, name);
        }
    }

    record SystemString(int stringId) implements SystemMessageParam {
        @Override
        public int type() {
            return SYSTEM_STRING;
        }

        @Override
        public void writeValue(ByteBuf out) {
            out.writeShortLE(stringId);
        }
    }

    record ClassName(int classId) implements SystemMessageParam {
        @Override
        public int type() {
            return CLASS_NAME;
        }

        @Override
        public void writeValue(ByteBuf out) {
            out.writeShortLE(classId);
        }
    }

    /** The number shown over the target; servers append it to the parameters of the text. */
    @Builder(toBuilder = true)
    record Popup(int targetObjectId, int attackerObjectId, int value) implements SystemMessageParam {
        @Override
        public int type() {
            return POPUP;
        }

        @Override
        public void writeValue(ByteBuf out) {
            out.writeIntLE(targetObjectId);
            out.writeIntLE(attackerObjectId);
            out.writeIntLE(value);
        }
    }

    record ByteNumber(int value) implements SystemMessageParam {
        @Override
        public int type() {
            return BYTE_NUMBER;
        }

        @Override
        public void writeValue(ByteBuf out) {
            out.writeByte(value);
        }
    }
}
