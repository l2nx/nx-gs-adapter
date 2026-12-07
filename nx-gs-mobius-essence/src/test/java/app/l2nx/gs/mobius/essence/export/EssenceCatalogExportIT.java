package app.l2nx.gs.mobius.essence.export;

import static org.junit.jupiter.api.Assertions.assertEquals;

import app.l2nx.gs.adapter.api.domain.item.ItemClass;
import app.l2nx.gs.adapter.api.kafka.NxHeaders;
import app.l2nx.gs.adapter.api.kafka.sync.gd.itemtemplate.ItemTemplate;
import app.l2nx.gs.adapter.api.kafka.sync.gd.skill.Skill;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.ConfluentKafkaContainer;

@Testcontainers
class EssenceCatalogExportIT {

    @Container
    static final ConfluentKafkaContainer KAFKA = new ConfluentKafkaContainer("confluentinc/cp-kafka:7.9.11");

    @Test
    void export_shouldSendEachEntityAsOneOrderedBurstAddressedToTheCatalog() throws Exception {
        Properties connection = new Properties();
        connection.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        try (KafkaCatalogTarget target = new KafkaCatalogTarget(connection)) {
            EssenceCatalogExport.export(
                    target,
                    List.of(item(17), item(18)),
                    List.of(Skill.builder().id(52048).build()));
        }

        List<ConsumerRecord<byte[], String>> records = readAll(5);
        List<String> ops = new ArrayList<>();
        for (ConsumerRecord<byte[], String> record : records) {
            assertEquals("essence", header(record, EssenceCatalogExport.CATALOG_SLUG_HEADER));
            assertEquals("GameDataSyncEvent", header(record, NxHeaders.MESSAGE_TYPE));
            assertEquals(records.get(0).partition(), record.partition());
            JsonObject event = JsonParser.parseString(record.value()).getAsJsonObject();
            ops.add(event.get("entityName").getAsString() + ":"
                    + event.get("op").getAsString()
                    + (event.has("count") ? "=" + event.get("count").getAsInt() : ""));
        }
        assertEquals(
                List.of(
                        "itemtemplate:UPSERT",
                        "itemtemplate:UPSERT",
                        "itemtemplate:SNAPSHOT_COMPLETE=2",
                        "skill:UPSERT",
                        "skill:SNAPSHOT_COMPLETE=1"),
                ops);
    }

    private static ItemTemplate item(int id) {
        return ItemTemplate.builder().id(id).type(ItemClass.ETC).build();
    }

    private static List<ConsumerRecord<byte[], String>> readAll(int expected) {
        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "test");
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        List<ConsumerRecord<byte[], String>> records = new ArrayList<>();
        try (KafkaConsumer<byte[], String> consumer =
                new KafkaConsumer<>(props, new ByteArrayDeserializer(), new StringDeserializer())) {
            consumer.subscribe(List.of(EssenceCatalogExport.TOPIC));
            long deadline = System.currentTimeMillis() + 30_000;
            while (records.size() < expected && System.currentTimeMillis() < deadline) {
                consumer.poll(Duration.ofMillis(500)).forEach(records::add);
            }
        }
        return records;
    }

    private static String header(ConsumerRecord<?, ?> record, String name) {
        return new String(record.headers().lastHeader(name).value(), StandardCharsets.UTF_8);
    }
}
