package app.l2nx.gs.mobius.essence.client;

import app.l2nx.gs.adapter.api.localization.LocalizedText;
import app.l2nx.gs.mobius.essence.client.ItemNames.ClientItem;
import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;

/** Item and skill display texts of the Essence client, one language directory per locale ({@code eu} is English). */
public final class ClientDisplay {

    private final Map<String, Language> languages;

    private ClientDisplay(Map<String, Language> languages) {
        this.languages = languages;
    }

    private record Language(Map<Integer, ClientItem> items, SkillNames skills) {}

    public static ClientDisplay load(Map<String, Path> langDirByLocale) throws IOException {
        final Map<String, Language> languages = new TreeMap<>();
        for (final Map.Entry<String, Path> entry : langDirByLocale.entrySet()) {
            final Path langDir = entry.getValue();
            languages.put(entry.getKey(), new Language(ItemNames.read(langDir), SkillNames.read(langDir)));
        }
        return new ClientDisplay(languages);
    }

    /** A locale the client lacks keeps the client's other texts; English falls back to the datapack name. */
    public static @Nullable LocalizedText withDatapackEnglish(
            @Nullable LocalizedText client, @Nullable String datapackName) {
        final Map<String, String> values = new TreeMap<>(client == null ? Map.of() : client.values());
        if (datapackName != null && !datapackName.isBlank()) {
            values.putIfAbsent("en", datapackName);
        }
        return LocalizedText.of(values);
    }

    public @Nullable LocalizedText itemName(int itemId) {
        return text(language -> {
            final ClientItem item = language.items().get(itemId);
            return item == null ? null : item.name();
        });
    }

    public @Nullable LocalizedText itemDescription(int itemId) {
        return text(language -> {
            final ClientItem item = language.items().get(itemId);
            return item == null ? null : item.description();
        });
    }

    public @Nullable LocalizedText skillName(int skillId, int level, int subLevel) {
        return text(language -> language.skills().name(skillId, level, subLevel));
    }

    public @Nullable LocalizedText skillDescription(int skillId, int level, int subLevel) {
        return text(language -> language.skills().description(skillId, level, subLevel));
    }

    private @Nullable LocalizedText text(Function<Language, @Nullable String> field) {
        final Map<String, String> values = new LinkedHashMap<>();
        languages.forEach((locale, language) -> {
            final String value = field.apply(language);
            if (value != null) {
                values.put(locale, value);
            }
        });
        return LocalizedText.of(values);
    }
}
