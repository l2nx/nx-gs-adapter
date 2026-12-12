package app.l2nx.gs.gd.sync;

import static org.junit.jupiter.api.Assertions.assertEquals;

import app.l2nx.gs.adapter.api.domain.Attribute;
import app.l2nx.gs.adapter.api.domain.item.AttributeStoneType;
import app.l2nx.gs.adapter.api.kafka.sync.gd.GameDataSyncEvent;
import app.l2nx.gs.adapter.api.kafka.sync.gd.attribute.AttributeStone;
import app.l2nx.gs.adapter.api.rest.SyncTopics;
import app.l2nx.gs.adapter.api.spi.ConnectContext;
import app.l2nx.gs.gd.sync.provider.TestAttributeStoneProvider;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.apache.kafka.clients.producer.Callback;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class AttributeStoneDescriptorTest {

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
        TestAttributeStoneProvider.snapshot = Collections.emptyList();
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
                        .gd(Collections.singletonMap("attributestone", TOPIC))
                        .build())
                .build();
        module.onConnect(ctx);
        module.start();
    }

    private List<GameDataSyncEvent<?>> attributeStoneEvents() {
        List<GameDataSyncEvent<?>> out = new ArrayList<GameDataSyncEvent<?>>();
        for (GameDataSyncEvent<?> e : recorded) {
            if ("attributestone".equals(e.getEntityName())) {
                out.add(e);
            }
        }
        return out;
    }

    @Nested
    class PublishSnapshot {

        @Test
        void start_shouldKeyStoneByItemTemplateId() {
            AttributeStone stone = AttributeStone.builder()
                    .itemTemplateId(9_546)
                    .attribute(Attribute.FIRE)
                    .type(AttributeStoneType.STONE)
                    .build();
            TestAttributeStoneProvider.snapshot = Collections.singletonList(stone);

            connectAndSnapshot();

            List<GameDataSyncEvent<?>> actual = attributeStoneEvents();
            assertEquals(2, actual.size(), "1 UPSERT + 1 SNAPSHOT_COMPLETE");
            assertEquals(GameDataSnapshotPublisher.OP_UPSERT, actual.get(0).getOp());
            assertEquals(Long.valueOf(9_546L), actual.get(0).getPk());
            assertEquals(stone, actual.get(0).getPayload());
            assertEquals(
                    GameDataSnapshotPublisher.OP_SNAPSHOT_COMPLETE,
                    actual.get(1).getOp());
            assertEquals(Integer.valueOf(1), actual.get(1).getCount());
        }
    }
}
