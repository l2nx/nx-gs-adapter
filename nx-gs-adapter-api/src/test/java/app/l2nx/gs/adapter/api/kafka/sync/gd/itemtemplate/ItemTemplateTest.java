package app.l2nx.gs.adapter.api.kafka.sync.gd.itemtemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import app.l2nx.gs.adapter.api.domain.item.ItemType;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ItemTemplateTest {

    private static final Gson GSON = new Gson();

    private static ItemTemplate.Builder template() {
        return ItemTemplate.builder().id(1539).type(ItemType.ETC);
    }

    @ParameterizedTest(name = "equippable {0}, usable {1}")
    @CsvSource({"true, false", "false, true"})
    void gson_shouldRoundtripTheUseFlags(boolean equippable, boolean usable) {
        ItemTemplate expected = template().equippable(equippable).usable(usable).build();

        assertEquals(equippable, expected.getEquippable());
        assertEquals(usable, expected.getUsable());
        assertEquals(expected, expected.toBuilder().build());
        assertEquals(expected, GSON.fromJson(GSON.toJson(expected), ItemTemplate.class));
    }

    @Test
    void gson_shouldOmitTheUseFlags_whenTheHostDoesNotKnow() {
        ItemTemplate actual = template().build();
        JsonObject json = GSON.toJsonTree(actual).getAsJsonObject();

        assertNull(actual.getEquippable());
        assertNull(actual.getUsable());
        assertFalse(json.has("equippable"));
        assertFalse(json.has("usable"));
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(ItemTemplate.class).verify();
    }
}
