package app.l2nx.gs.adapter.api.kafka.sync.db.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.domain.item.ItemLocation;
import com.google.gson.Gson;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class InventoryDbDtoTest {

    private static final long CHARACTER = 269_621_302L;

    private static ItemDbDto.Builder item(long id) {
        return ItemDbDto.builder()
                .id(id)
                .itemTemplateId(57L)
                .ownerId(CHARACTER)
                .count(1L)
                .location(ItemLocation.INVENTORY);
    }

    @Nested
    class Construction {

        @Test
        void constructor_shouldKeepAnEmptyInventory_whenItemsAreNull() {
            assertTrue(new InventoryDbDto(CHARACTER, null).getItems().isEmpty());
        }

        @Test
        void constructor_shouldRefuse_whenAnItemRepeats() {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> new InventoryDbDto(
                            CHARACTER,
                            Arrays.asList(item(1).build(), item(1).count(2L).build())));
        }

        @Test
        void constructor_shouldRefuse_whenAnItemBelongsToAnotherOwner() {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> new InventoryDbDto(
                            CHARACTER,
                            Collections.singletonList(item(1).ownerId(7L).build())));
        }

        @Test
        void constructor_shouldRefuse_whenAnItemLiesOutsideTheInventory() {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> new InventoryDbDto(
                            CHARACTER,
                            Collections.singletonList(
                                    item(1).location(ItemLocation.WH).build())));
        }
    }

    @Test
    void gson_shouldRoundtrip() {
        InventoryDbDto original = new InventoryDbDto(
                CHARACTER,
                Arrays.asList(
                        item(1).build(), item(2).location(ItemLocation.EQUIP).build()));
        Gson gson = new Gson();

        InventoryDbDto actual = gson.fromJson(gson.toJson(original), InventoryDbDto.class);

        assertEquals(original, actual);
        assertEquals(original, original.toBuilder().build());
        assertEquals("inventory", InventoryDbDto.ENTITY_NAME);
    }
}
