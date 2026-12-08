package app.l2nx.gs.gd.sync;

import static org.junit.jupiter.api.Assertions.assertEquals;

import app.l2nx.gs.adapter.api.domain.world.LocationType;
import app.l2nx.gs.adapter.api.kafka.sync.gd.GameDataSyncEvent;
import app.l2nx.gs.adapter.api.kafka.sync.gd.location.Location;
import app.l2nx.gs.adapter.api.localization.LocalizedText;
import app.l2nx.gs.adapter.api.rest.SyncTopics;
import app.l2nx.gs.adapter.api.spi.ConnectContext;
import app.l2nx.gs.gd.sync.provider.TestLocationProvider;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.apache.kafka.clients.producer.Callback;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LocationDescriptorTest {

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
        TestLocationProvider.snapshot = Collections.emptyList();
    }

    private static Location place(String key, LocationType type) {
        return Location.builder()
                .sourceKeys(Collections.singletonList(key))
                .type(type)
                .name(new LocalizedText(Collections.singletonMap("en", key)))
                .build();
    }

    @Test
    void start_shouldKeyEveryPlaceByItsPositionInTheBurst() {
        Location land = place("zonename:7", LocationType.LAND);
        Location ground = place("huntingzone:42", LocationType.HUNTING_GROUND);
        TestLocationProvider.snapshot = Arrays.asList(land, ground);
        ConnectContext ctx = ConnectContext.builder()
                .tenantId(UUID.randomUUID())
                .tenantSlug("kbt")
                .serverId(UUID.randomUUID())
                .serverSlug("kbt-x1")
                .serverName("x1")
                .adapterVersion("test")
                .syncTopics(SyncTopics.builder()
                        .gd(Collections.singletonMap("location", TOPIC))
                        .build())
                .build();

        module.onConnect(ctx);
        module.start();

        List<GameDataSyncEvent<?>> actual = new ArrayList<GameDataSyncEvent<?>>();
        for (GameDataSyncEvent<?> e : recorded) {
            if ("location".equals(e.getEntityName())) {
                actual.add(e);
            }
        }
        assertEquals(3, actual.size(), "2 UPSERT + 1 SNAPSHOT_COMPLETE");
        assertEquals(Long.valueOf(0L), actual.get(0).getPk());
        assertEquals(land, actual.get(0).getPayload());
        assertEquals(Long.valueOf(1L), actual.get(1).getPk());
        assertEquals(ground, actual.get(1).getPayload());
        assertEquals(GameDataSnapshotPublisher.OP_SNAPSHOT_COMPLETE, actual.get(2).getOp());
        assertEquals(Integer.valueOf(2), actual.get(2).getCount());
    }
}
