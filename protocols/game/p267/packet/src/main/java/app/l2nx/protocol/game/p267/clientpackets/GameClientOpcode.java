/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p267.clientpackets;

import app.l2nx.protocol.codec.CodeTable;

public enum GameClientOpcode {
    CHARACTER_CREATE(0x0C),
    CHARACTER_DELETE(0x0D),
    VERSION(0x0E),
    MOVE_TO_LOCATION(0x0F),
    ENTER_WORLD(0x11),
    CHARACTER_SELECT(0x12),
    ACTION(0x1F),
    LOGIN(0x2B),
    ATTACK_REQUEST(0x32),
    MAGIC_SKILL_USE(0x39),
    APPEARING(0x3A),
    CAN_NOT_MOVE_ANYMORE(0x47),
    SAY2(0x49),
    RESTART(0x57),
    VALIDATE_POSITION(0x59),
    SYS_CMD_2(0x74),
    RESTORE_CHARACTER(0x7B),
    RESTART_POINT(0x7D);

    private static final CodeTable<GameClientOpcode> BY_OPCODE = new CodeTable<>(values(), GameClientOpcode::opcode);

    private final int opcode;

    GameClientOpcode(int opcode) {
        this.opcode = opcode;
    }

    public int opcode() {
        return opcode;
    }

    public static GameClientOpcode of(int opcode) {
        return BY_OPCODE.of(opcode);
    }
}
