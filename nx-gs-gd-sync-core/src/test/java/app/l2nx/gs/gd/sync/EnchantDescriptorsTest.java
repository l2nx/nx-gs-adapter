package app.l2nx.gs.gd.sync;

import static org.junit.jupiter.api.Assertions.assertEquals;

import app.l2nx.gs.adapter.api.domain.item.EnchantFailureOutcome;
import app.l2nx.gs.adapter.api.domain.item.EnchantScrollType;
import app.l2nx.gs.adapter.api.domain.item.ItemGrade;
import app.l2nx.gs.adapter.api.domain.item.ItemType;
import app.l2nx.gs.adapter.api.kafka.sync.gd.GameDataSyncEvent;
import app.l2nx.gs.adapter.api.kafka.sync.gd.enchant.EnchantScroll;
import app.l2nx.gs.adapter.api.kafka.sync.gd.enchant.EnchantSupportItem;
import app.l2nx.gs.adapter.api.rest.SyncTopics;
import app.l2nx.gs.adapter.api.spi.ConnectContext;
import app.l2nx.gs.gd.sync.provider.TestEnchantScrollProvider;
import app.l2nx.gs.gd.sync.provider.TestEnchantSupportItemProvider;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.producer.Callback;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class EnchantDescriptorsTest {

    private static final String TOPIC = "kbt.gd.sync";

    private List<GameDataSyncEvent<?>> recorded;
    private GameDataSyncModule module;

    @BeforeEach
    void setUp() {
        recorded = new ArrayList<GameDataSyncEvent<?>>();
        GameDataSender sender = new GameDataSender() {
            @Override
            public void send(ProducerRecord<byte[], Object> record, Callback callback) {
                recorded.add((GameDataSyncEvent<?>) record.value());
                callback.onCompletion(null, null);
            }
        };
        module = new GameDataSyncModule(GameDataSyncModule.defaultDescriptors(), sender);
    }

    @AfterEach
    void tearDown() {
        TestEnchantScrollProvider.snapshot = Collections.emptyList();
        TestEnchantSupportItemProvider.snapshot = Collections.emptyList();
    }

    private void connectAndSnapshot() {
        Map<String, String> gd = new HashMap<String, String>();
        gd.put("enchantscroll", TOPIC);
        gd.put("enchantsupportitem", TOPIC);
        ConnectContext ctx = ConnectContext.builder()
                .tenantId(UUID.randomUUID())
                .tenantSlug("kbt")
                .serverId(UUID.randomUUID())
                .serverSlug("kbt-x1")
                .serverName("x1")
                .adapterVersion("test")
                .syncTopics(SyncTopics.builder().gd(gd).build())
                .build();
        module.onConnect(ctx);
        module.start();
    }

    private List<GameDataSyncEvent<?>> eventsOf(String entityName) {
        List<GameDataSyncEvent<?>> out = new ArrayList<GameDataSyncEvent<?>>();
        for (GameDataSyncEvent<?> e : recorded) {
            if (entityName.equals(e.getEntityName())) {
                out.add(e);
            }
        }
        return out;
    }

    private static void assertKeyedBurst(List<GameDataSyncEvent<?>> events, long expectedPk, Object expectedPayload) {
        assertEquals(2, events.size(), "1 UPSERT + 1 SNAPSHOT_COMPLETE");
        assertEquals(GameDataSnapshotPublisher.OP_UPSERT, events.get(0).getOp());
        assertEquals(Long.valueOf(expectedPk), events.get(0).getPk());
        assertEquals(expectedPayload, events.get(0).getPayload());
        assertEquals(
                GameDataSnapshotPublisher.OP_SNAPSHOT_COMPLETE, events.get(1).getOp());
        assertEquals(Integer.valueOf(1), events.get(1).getCount());
    }

    @Nested
    class PublishSnapshot {

        @Test
        void start_shouldKeyScrollByItemTemplateId() {
            EnchantScroll scroll = EnchantScroll.builder()
                    .itemTemplateId(959)
                    .targetItemType(ItemType.WEAPON)
                    .type(EnchantScrollType.REGULAR)
                    .failureOutcome(EnchantFailureOutcome.DESTROY)
                    .targetGrade(ItemGrade.S)
                    .stepMin(1)
                    .stepMax(1)
                    .build();
            TestEnchantScrollProvider.snapshot = Collections.singletonList(scroll);

            connectAndSnapshot();

            assertKeyedBurst(eventsOf("enchantscroll"), 959L, scroll);
        }

        @Test
        void start_shouldKeySupportItemByItemTemplateId() {
            EnchantSupportItem supportItem = EnchantSupportItem.builder()
                    .itemTemplateId(12362)
                    .targetItemType(ItemType.ARMOR)
                    .targetGrade(ItemGrade.A)
                    .baseChanceBonusPercent(10.0)
                    .build();
            TestEnchantSupportItemProvider.snapshot = Collections.singletonList(supportItem);

            connectAndSnapshot();

            assertKeyedBurst(eventsOf("enchantsupportitem"), 12362L, supportItem);
        }
    }
}
