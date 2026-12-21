/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.html;

import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * @param number its position among the clickables of the page, from 0
 * @param label {@code null} when the player sees no text, such as on a link around an image
 * @param bypass the action after {@code bypass [-h]}; {@code null} for one the client keeps to itself, such as
 *     {@code link}
 */
public record Clickable(
        int number, @Nullable String label, @Nullable String bypass, List<String> variables) {}
