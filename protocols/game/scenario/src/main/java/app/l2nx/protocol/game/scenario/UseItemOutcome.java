/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.scenario;

/** @param remainingCount 0 when the last piece was spent and the item is gone */
public record UseItemOutcome(long remainingCount) {}
