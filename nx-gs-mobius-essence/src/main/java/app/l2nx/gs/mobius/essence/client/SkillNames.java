package app.l2nx.gs.mobius.essence.client;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * A record with an empty description shows the one of the previous record in its chain, with its own params or, when
 * empty, those of the record that supplied the text. The file has no link, so the chain follows the client: a base
 * level continues the previous base level, an enchant variant the previous enchant level of its route, the first
 * one its base level. An explicit {@code none} ends the chain with no text.
 */
final class SkillNames {

    private static final int ABSENT = -1;
    private static final int ROUTE_SPAN = 1000;
    private static final int ENCHANT_TEXT_BYTES = 4 * 4;

    private final String[] texts;
    private final Map<Key, Row> rows;

    private SkillNames(String[] texts, Map<Key, Row> rows) {
        this.texts = texts;
        this.rows = rows;
    }

    private record Key(int skillId, int level, int subLevel) {}

    private record Record(Key key, int name, int description, int params) {}

    private record Row(int name, int description, int params) {}

    private record Source(int text, int params) {}

    static SkillNames read(Path langDir) throws IOException {
        // The Essence client reads the ClassicAden data set; the plain SkillName file is the other game line.
        final DatReader in = DatReader.open(langDir.resolve("SkillName_ClassicAden-" + langDir.getFileName() + ".dat"));
        final int textCount = in.compactInt();
        final String[] texts = new String[textCount];
        for (int i = 0; i < textCount; i++) {
            final String text = in.ascf();
            final int index = in.int32();
            if (index < 0 || index >= textCount || texts[index] != null) {
                throw in.fail("text index " + index + " outside " + textCount + " or repeated");
            }
            texts[index] = text;
        }
        final int count = in.count();
        final List<Record> records = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            final Key key = new Key(in.int32(), in.int16(), in.int16());
            final Record record = new Record(key, text(in, textCount), text(in, textCount), text(in, textCount));
            in.skip(ENCHANT_TEXT_BYTES);
            records.add(record);
        }
        in.requireEnd();
        final SkillNames names = new SkillNames(texts, HashMap.newHashMap(count));
        names.resolve(records);
        if (names.rows.size() != count) {
            throw in.fail((count - names.rows.size()) + " skill records repeat a key");
        }
        return names;
    }

    @Nullable
    String name(int skillId, int level, int subLevel) {
        final Row row = rows.get(new Key(skillId, level, subLevel));
        return row == null || row.name() == ABSENT ? null : ClientText.render(texts[row.name()]);
    }

    @Nullable
    String description(int skillId, int level, int subLevel) {
        final Row row = rows.get(new Key(skillId, level, subLevel));
        if (row == null || row.description() == ABSENT) {
            return null;
        }
        return ClientText.render(
                ClientText.substitute(texts[row.description()], row.params() == ABSENT ? null : texts[row.params()]));
    }

    private void resolve(List<Record> records) {
        records.sort(Comparator.comparingInt((Record record) -> record.key().skillId())
                .thenComparingInt(record -> record.key().level())
                .thenComparingInt(record -> record.key().subLevel()));
        Record base = null;
        Source baseSource = null;
        Record previous = null;
        Source previousSource = null;
        for (final Record record : records) {
            final Key key = record.key();
            final Source inherited;
            if (key.subLevel() == 0) {
                inherited = base != null && base.key().skillId() == key.skillId() ? baseSource : null;
            } else if (previous != null && sameRoute(previous.key(), key)) {
                inherited = previousSource;
            } else {
                inherited = base != null && sameLevel(base.key(), key) ? baseSource : null;
            }
            final Source source = source(record, inherited);
            rows.put(key, new Row(record.name(), source == null ? ABSENT : source.text(), params(record, source)));
            if (key.subLevel() == 0) {
                base = record;
                baseSource = source;
            }
            previous = record;
            previousSource = source;
        }
    }

    private @Nullable Source source(Record record, @Nullable Source inherited) {
        final String own = record.description() == ABSENT ? null : texts[record.description()];
        if (own == null || own.isBlank()) {
            return inherited;
        }
        return ClientText.isNone(own) ? null : new Source(record.description(), record.params());
    }

    private int params(Record record, @Nullable Source source) {
        final boolean ownParams = record.params() != ABSENT && !texts[record.params()].isBlank();
        return ownParams || source == null ? record.params() : source.params();
    }

    private static boolean sameLevel(Key a, Key b) {
        return a.skillId() == b.skillId() && a.level() == b.level();
    }

    private static boolean sameRoute(Key a, Key b) {
        return sameLevel(a, b) && a.subLevel() / ROUTE_SPAN == b.subLevel() / ROUTE_SPAN;
    }

    private static int text(DatReader in, int textCount) throws IOException {
        final int index = in.int32();
        if (index != ABSENT && (index < 0 || index >= textCount)) {
            throw in.fail("text index " + index + " outside " + textCount);
        }
        return index;
    }
}
