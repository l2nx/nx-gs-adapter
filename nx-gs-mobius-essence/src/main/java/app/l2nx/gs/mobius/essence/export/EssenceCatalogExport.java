package app.l2nx.gs.mobius.essence.export;

import app.l2nx.gs.adapter.api.kafka.sync.gd.itemtemplate.ItemTemplate;
import app.l2nx.gs.adapter.api.kafka.sync.gd.skill.Skill;
import app.l2nx.gs.gd.sync.GameDataSender;
import app.l2nx.gs.gd.sync.GameDataSnapshotPublisher;
import app.l2nx.gs.mobius.essence.client.ClientDisplay;
import app.l2nx.gs.mobius.essence.engine.MobiusDatapack;
import app.l2nx.gs.mobius.essence.item.MobiusItemTemplateProvider;
import app.l2nx.gs.mobius.essence.skill.MobiusSkillProvider;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.ToLongFunction;
import org.apache.kafka.clients.producer.Callback;
import org.apache.kafka.clients.producer.ProducerRecord;

/** Publishes the Mobius datapack with the client texts as the common catalog {@code essence}; see {@code USAGE}. */
public final class EssenceCatalogExport {

    static final String TOPIC = "platform.gd.sync";
    static final String CATALOG_SLUG = "essence";
    // The platform reads it from this topic only; the adapter api has no constant because no game server sends it.
    static final String CATALOG_SLUG_HEADER = "Catalog-Slug";
    // One record key for the whole catalog keeps every burst on one partition, so the marker never overtakes its rows.
    static final UUID RECORD_KEY = UUID.nameUUIDFromBytes(("catalog:" + CATALOG_SLUG).getBytes(StandardCharsets.UTF_8));

    private EssenceCatalogExport() {}

    private static final String USAGE = "usage: (--dry-run <dir> | --publish) --client <locale>=<dir> ...";

    public static void main(String[] args) throws Exception {
        Path dryRunDir = null;
        boolean publish = false;
        Map<String, Path> clientDirs = new TreeMap<>();
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--dry-run" -> dryRunDir = Path.of(value(args, ++i));
                case "--publish" -> publish = true;
                case "--client" -> {
                    String[] pair = value(args, ++i).split("=", 2);
                    if (pair.length != 2) {
                        throw new IllegalArgumentException(USAGE);
                    }
                    clientDirs.put(pair[0], Path.of(pair[1]));
                }
                default -> throw new IllegalArgumentException(USAGE);
            }
        }
        if ((dryRunDir == null) == !publish || clientDirs.isEmpty()) {
            throw new IllegalArgumentException(USAGE);
        }

        // Mobius thread pools are not daemon threads and never stop on their own: the exit code is set explicitly.
        int status = 1;
        try (CatalogTarget target = publish ? KafkaCatalogTarget.fromEnvironment() : new FileCatalogTarget(dryRunDir)) {
            ClientDisplay display = ClientDisplay.load(clientDirs);
            MobiusDatapack.load();
            Collection<ItemTemplate> items = new MobiusItemTemplateProvider(display).snapshot();
            Collection<Skill> skills = new MobiusSkillProvider(display).snapshot();
            export(target, items, skills);
            status = 0;
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            System.exit(status);
        }
    }

    private static String value(String[] args, int i) {
        if (i >= args.length) {
            throw new IllegalArgumentException(USAGE);
        }
        return args[i];
    }

    static void export(CatalogTarget target, Collection<ItemTemplate> items, Collection<Skill> skills)
            throws Exception {
        GameDataSnapshotPublisher publisher = new GameDataSnapshotPublisher(withSlug(target));
        publish(publisher, "itemtemplate", items, item -> item.getId());
        publish(publisher, "skill", skills, skill -> skill.getId());
        target.finish();
    }

    private static <T> void publish(
            GameDataSnapshotPublisher publisher, String entity, Collection<T> rows, ToLongFunction<T> pkOf) {
        GameDataSnapshotPublisher.Result result = publisher.publishSnapshot(entity, rows, pkOf, RECORD_KEY, TOPIC);
        if (result == null || !result.complete()) {
            throw new IllegalStateException("snapshot of " + entity + " was not handed over whole");
        }
    }

    private static GameDataSender withSlug(CatalogTarget target) {
        byte[] slug = CATALOG_SLUG.getBytes(StandardCharsets.UTF_8);
        return (ProducerRecord<byte[], Object> record, Callback callback) -> {
            record.headers().add(CATALOG_SLUG_HEADER, slug);
            target.send(record, callback);
        };
    }
}
