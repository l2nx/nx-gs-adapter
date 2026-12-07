package app.l2nx.gs.mobius.essence.export;

import app.l2nx.gs.adapter.api.kafka.sync.gd.GameDataSyncEvent;
import app.l2nx.gs.adapter.core.kafka.gson.AdapterGson;
import app.l2nx.gs.kafka.serde.GsonSerializer;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.apache.kafka.clients.producer.Callback;
import org.apache.kafka.clients.producer.ProducerRecord;

/** Dry run: one JSON line per record in {@code <entity>.jsonl}, the bytes the topic would get. */
final class FileCatalogTarget implements CatalogTarget {

    private static final System.Logger LOG = System.getLogger(FileCatalogTarget.class.getName());

    private final Path dir;
    private final GsonSerializer serializer = new GsonSerializer(AdapterGson.create());
    private final Map<String, BufferedWriter> writers = new HashMap<>();
    private final Map<String, Integer> maxRecordBytes = new HashMap<>();

    FileCatalogTarget(Path dir) throws IOException {
        this.dir = Files.createDirectories(dir);
    }

    @Override
    public void send(ProducerRecord<byte[], Object> record, Callback callback) {
        String entity = ((GameDataSyncEvent<?>) record.value()).getEntityName();
        byte[] bytes = serializer.serialize(record.topic(), record.value());
        maxRecordBytes.merge(entity, bytes.length, Math::max);
        try {
            BufferedWriter writer = writers.computeIfAbsent(entity, this::open);
            writer.write(new String(bytes, StandardCharsets.UTF_8));
            writer.newLine();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        callback.onCompletion(null, null);
    }

    private BufferedWriter open(String entity) {
        try {
            return Files.newBufferedWriter(dir.resolve(entity + ".jsonl"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void finish() throws IOException {
        for (BufferedWriter writer : writers.values()) {
            writer.flush();
        }
        maxRecordBytes.forEach(
                (entity, bytes) -> LOG.log(System.Logger.Level.INFO, "{0}: largest record {1} bytes", entity, bytes));
    }

    @Override
    public void close() {
        for (BufferedWriter writer : writers.values()) {
            try {
                writer.close();
            } catch (IOException e) {
                LOG.log(System.Logger.Level.WARNING, "closing a dry-run file failed", e);
            }
        }
    }
}
