package app.l2nx.gs.gd.sync;

import static org.junit.jupiter.api.Assertions.assertEquals;

import app.l2nx.gs.adapter.api.domain.shop.ShopType;
import app.l2nx.gs.adapter.api.kafka.sync.gd.GameDataSyncEvent;
import app.l2nx.gs.adapter.api.kafka.sync.gd.shop.Shop;
import app.l2nx.gs.adapter.api.kafka.sync.gd.shop.ShopEntry;
import app.l2nx.gs.adapter.api.kafka.sync.gd.shop.ShopOpener;
import app.l2nx.gs.adapter.api.rest.SyncTopics;
import app.l2nx.gs.adapter.api.spi.ConnectContext;
import app.l2nx.gs.gd.sync.provider.TestShopProvider;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.apache.kafka.clients.producer.Callback;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ShopDescriptorTest {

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
        TestShopProvider.snapshot = Collections.emptyList();
    }

    private void connectAndSnapshot() {
        ConnectContext ctx = ConnectContext.builder()
                .tenantId(UUID.randomUUID())
                .tenantSlug("kbt")
                .serverId(UUID.randomUUID())
                .serverSlug("kbt-x1")
                .serverName("x1")
                .adapterVersion("test")
                .syncTopics(SyncTopics.builder()
                        .gd(Collections.singletonMap("shop", TOPIC))
                        .build())
                .build();
        module.onConnect(ctx);
        module.start();
    }

    private List<GameDataSyncEvent<?>> shopEvents() {
        List<GameDataSyncEvent<?>> out = new ArrayList<GameDataSyncEvent<?>>();
        for (GameDataSyncEvent<?> e : recorded) {
            if ("shop".equals(e.getEntityName())) {
                out.add(e);
            }
        }
        return out;
    }

    private static Shop shop(ShopType type, int id) {
        return Shop.builder()
                .type(type)
                .id(id)
                .entries(Collections.<ShopEntry>emptyList())
                .openers(Collections.<ShopOpener>emptyList())
                .build();
    }

    @Nested
    class PublishSnapshot {

        @Test
        void start_shouldKeyShopsOfOneIdApartByType() {
            Shop multisell = shop(ShopType.MULTISELL, 7);
            Shop buyList = shop(ShopType.BUY_LIST, 7);
            TestShopProvider.snapshot = Arrays.asList(multisell, buyList);

            connectAndSnapshot();

            List<GameDataSyncEvent<?>> actual = shopEvents();
            assertEquals(3, actual.size(), "2 UPSERT + 1 SNAPSHOT_COMPLETE");
            assertEquals(Long.valueOf(7L), actual.get(0).getPk());
            assertEquals(multisell, actual.get(0).getPayload());
            assertEquals(Long.valueOf(10_000_000_007L), actual.get(1).getPk());
            assertEquals(buyList, actual.get(1).getPayload());
            assertEquals(
                    GameDataSnapshotPublisher.OP_SNAPSHOT_COMPLETE,
                    actual.get(2).getOp());
            assertEquals(Integer.valueOf(2), actual.get(2).getCount());
        }
    }
}
