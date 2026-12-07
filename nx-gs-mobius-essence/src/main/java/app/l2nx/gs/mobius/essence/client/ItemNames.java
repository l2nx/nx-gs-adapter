package app.l2nx.gs.mobius.essence.client;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;

final class ItemNames {

    private static final int TOOLTIP_TEXTURES = 4;
    private static final int FLAGS = 7;
    private static final int MACRO_BYTES = 5;
    private static final int ITEM_EX_BYTES = 11;

    private ItemNames() {}

    record ClientItem(@Nullable String name, @Nullable String description) {}

    static Map<Integer, ClientItem> read(Path langDir) throws IOException {
        final String[] names = gameDataNames(langDir.resolve("L2GameDataName.dat"));
        // The Essence client reads the ClassicAden data set; the plain ItemName file is the other game line.
        final DatReader in = DatReader.open(langDir.resolve("ItemName_ClassicAden-" + langDir.getFileName() + ".dat"));
        final int count = in.count();
        final Map<Integer, ClientItem> items = HashMap.newHashMap(count);
        for (int i = 0; i < count; i++) {
            final int id = in.int32();
            final int name = in.int32();
            in.ascf(); // additional name
            final String description = in.ascf();
            in.int16(); // popup
            in.int32(); // default action
            in.int32(); // use order
            in.int16(); // name class
            in.uint8(); // color
            in.skip(TOOLTIP_TEXTURES * 4 + FLAGS);
            in.int32(); // enchant bless
            in.compactInt(); // create items list
            in.uint8(); // sort order
            in.int32(); // auction category
            if (name < 0 || name >= names.length) {
                throw in.fail("item " + id + " names index " + name + " outside " + names.length + " names");
            }
            if (items.put(id, new ClientItem(ClientText.render(names[name]), ClientText.render(description))) != null) {
                throw in.fail("item " + id + " appears twice");
            }
        }
        in.skip(Math.multiplyExact(in.compactInt(), MACRO_BYTES));
        in.skip(Math.multiplyExact(in.count(), ITEM_EX_BYTES));
        in.requireEnd();
        return items;
    }

    private static String[] gameDataNames(Path file) throws IOException {
        final DatReader in = DatReader.open(file);
        final String[] names = new String[in.count()];
        for (int i = 0; i < names.length; i++) {
            names[i] = in.utf16(in.int32());
        }
        in.requireEnd();
        return names;
    }
}
