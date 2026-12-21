/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.html;

public sealed interface BypassResult {
    record Filled(String bypass) implements BypassResult {}

    enum Refusal implements BypassResult {
        INPUT_REQUIRED,
        INPUT_INVALID,
        NOT_A_BYPASS
    }
}
