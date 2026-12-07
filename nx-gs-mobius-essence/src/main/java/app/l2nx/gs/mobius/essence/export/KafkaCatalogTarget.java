package app.l2nx.gs.mobius.essence.export;

import app.l2nx.gs.adapter.core.kafka.KafkaInitializer;
import app.l2nx.gs.adapter.core.kafka.gson.AdapterGson;
import app.l2nx.gs.kafka.serde.GsonSerializer;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.kafka.clients.producer.Callback;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.ByteArraySerializer;

final class KafkaCatalogTarget implements CatalogTarget {

    private final KafkaProducer<byte[], Object> producer;
    private final AtomicReference<Exception> firstFailure = new AtomicReference<>();

    KafkaCatalogTarget(Properties connection) {
        Properties props = new Properties();
        props.putAll(connection);
        props.put(ProducerConfig.ACKS_CONFIG, "all");
        props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);
        props.put(ProducerConfig.COMPRESSION_TYPE_CONFIG, "zstd");
        props.put(ProducerConfig.LINGER_MS_CONFIG, 50);
        this.producer = new KafkaProducer<>(props, new ByteArraySerializer(), new GsonSerializer(AdapterGson.create()));
    }

    /** The loader's own SCRAM user; the password comes from the environment only, never from a file or argument. */
    static KafkaCatalogTarget fromEnvironment() {
        Properties props = new Properties();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, requireEnv("L2NX_GD_LOADER_BOOTSTRAP"));
        props.put("security.protocol", "SASL_SSL");
        props.put("sasl.mechanism", "SCRAM-SHA-512");
        props.put(
                "sasl.jaas.config",
                KafkaInitializer.buildJaas(
                        requireEnv("L2NX_GD_LOADER_USERNAME"), requireEnv("L2NX_GD_LOADER_PASSWORD")));
        return new KafkaCatalogTarget(props);
    }

    @Override
    public void send(ProducerRecord<byte[], Object> record, Callback callback) {
        // Stops the burst at the first failure: an unreachable broker would otherwise block max.block.ms per record.
        Exception failure = firstFailure.get();
        if (failure != null) {
            throw new IllegalStateException("an earlier record was not written", failure);
        }
        producer.send(record, (metadata, exception) -> {
            if (exception != null) {
                firstFailure.compareAndSet(null, exception);
            }
            callback.onCompletion(metadata, exception);
        });
    }

    @Override
    public void finish() throws Exception {
        producer.flush();
        Exception failure = firstFailure.get();
        if (failure != null) {
            throw failure;
        }
    }

    @Override
    public void close() {
        producer.close();
    }

    private static String requireEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("environment variable " + name + " is not set");
        }
        return value;
    }
}
