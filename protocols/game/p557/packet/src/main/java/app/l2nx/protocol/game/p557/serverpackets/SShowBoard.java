/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.serverpackets;

import app.l2nx.protocol.codec.Bodies;
import app.l2nx.protocol.codec.Wire;
import app.l2nx.protocol.game.p557.OptionalText;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A community board page always comes as three packets, part ids 101, 102 and 103. Join their {@link #partHtml()} in
 * that order before parsing: the cuts fall anywhere, inside a tag too.
 *
 * @param shown {@code false} closes the window
 * @param content the part's id, {@code \b} and its html; {@code null} when the window closes
 */
public record SShowBoard(boolean shown, List<String> menu, String content) implements GameServerPacket {
    private static final int MENU_SIZE = 8;
    private static final char ID_END = '\b';
    private static final String ABSENT_HTML = "null";

    public SShowBoard {
        menu = List.copyOf(Objects.requireNonNull(menu, "menu"));
        if (menu.size() != MENU_SIZE) {
            throw new IllegalArgumentException(MENU_SIZE + " menu commands, not " + menu.size());
        }
        OptionalText.requireNotEmpty(content, "content");
    }

    /** @return {@code null} when the content names no part */
    public String partId() {
        final int end = idEnd();
        return (end < 0) ? null : content.substring(0, end);
    }

    /** @return {@code null} for a part the page does not need: servers send it empty or as the text {@code null} */
    public String partHtml() {
        final int end = idEnd();
        if (end < 0) {
            return null;
        }
        final String html = content.substring(end + 1);
        return (html.isEmpty() || html.equals(ABSENT_HTML)) ? null : html;
    }

    private int idEnd() {
        return (content == null) ? -1 : content.indexOf(ID_END);
    }

    public static SShowBoard read(ByteBuf body) {
        return Bodies.parse("SShowBoard", body, in -> {
            final boolean shown = in.readBoolean();
            final List<String> menu = new ArrayList<>(MENU_SIZE);
            for (int i = 0; i < MENU_SIZE; i++) {
                menu.add(Wire.readString(in));
            }
            return new SShowBoard(shown, menu, OptionalText.read(in));
        });
    }

    @Override
    public void write(ByteBuf out) {
        out.writeByte(GameServerOpcode.SHOW_BOARD.opcode());
        out.writeBoolean(shown);
        menu.forEach(command -> Wire.writeString(out, command));
        Wire.writeString(out, content);
    }
}
