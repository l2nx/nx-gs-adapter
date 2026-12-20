/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.scenario;

import java.util.List;

/** @param changedItemIds every item the server changed, the named one included, in the order of their first change */
public record SetItemEquippedOutcome(List<Long> changedItemIds) {
    public SetItemEquippedOutcome {
        changedItemIds = List.copyOf(changedItemIds);
    }
}
