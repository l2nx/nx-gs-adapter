/*
 * SPDX-FileCopyrightText: 2026 L2NX contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package app.l2nx.protocol.game.p557.mapper;

import static app.l2nx.protocol.game.p557.mapper.PacketFixtures.bytes;
import static app.l2nx.protocol.game.p557.mapper.PacketFixtures.written;
import static org.assertj.core.api.Assertions.assertThat;

import app.l2nx.protocol.game.p557.clientpackets.CUseItem;
import app.l2nx.protocol.game.p557.serverpackets.Item;
import app.l2nx.protocol.game.p557.serverpackets.SInventoryUpdate;
import app.l2nx.protocol.game.p557.serverpackets.SInventoryUpdate.Change;
import app.l2nx.protocol.game.p557.serverpackets.SInventoryUpdate.ChangeType;
import app.l2nx.protocol.game.p557.serverpackets.SSystemMsg;
import app.l2nx.protocol.game.p557.serverpackets.SystemMessageParam;
import app.l2nx.protocol.game.scenario.Step;
import java.util.List;

final class ItemUseFixtures {
    static final int ITEM = 0x10014a2c;
    static final int OTHER_ITEM = 0x10014a2f;
    static final int ITEM_TEMPLATE = 1539;
    static final int OTHER_ITEM_TEMPLATE = 728;

    private ItemUseFixtures() {}

    static byte[] update(Change... changes) {
        return bytes(new SInventoryUpdate(0, 1, List.of(changes)));
    }

    static Change worn(int objectId) {
        return new Change(ChangeType.MODIFIED, item(objectId).equipped(1).build());
    }

    static Change notWorn(int objectId) {
        return new Change(ChangeType.MODIFIED, item(objectId).build());
    }

    static Change counted(ChangeType type, int objectId, long count) {
        return new Change(type, item(objectId).count(count).build());
    }

    static byte[] message(int id, SystemMessageParam... params) {
        return bytes(new SSystemMsg(id, List.of(params)));
    }

    static void assertUses(Step<?, ?> step, int objectId) {
        assertThat(step).isInstanceOf(Step.Send.class);
        assertThat(((Step.Send<?, ?>) step).packets()).containsExactly(written(new CUseItem(objectId, false)::encode));
    }

    static void assertWaits(Step<?, ?> step) {
        assertThat(step).isEqualTo(new Step.Wait<>());
    }

    private static Item.ItemBuilder item(int objectId) {
        return Item.builder()
                .objectId(objectId)
                .itemId(ITEM_TEMPLATE)
                .count(1)
                .mana(-1)
                .timeSec(-9999)
                .available(true);
    }
}
