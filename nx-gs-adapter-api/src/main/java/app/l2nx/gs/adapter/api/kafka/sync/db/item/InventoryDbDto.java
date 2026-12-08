package app.l2nx.gs.adapter.api.kafka.sync.db.item;

import app.l2nx.gs.adapter.api.domain.item.ItemLocation;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * One character's complete inventory as one sync row: {@link #getItems() items} is everything the character holds in
 * {@link ItemLocation#INVENTORY} and {@link ItemLocation#EQUIP} at the moment of the event, and a consumer replaces the
 * owner's items in those two locations with it; other locations are untouched. Rides the item topic of the db channel,
 * routed by {@value #ENTITY_NAME}. Sent by a provider that sees the server through its client and cannot observe what
 * left the inventory while it was away; a provider that reads the server's database sends per-item rows only.
 */
public final class InventoryDbDto {

    public static final String ENTITY_NAME = "inventory";

    private final long characterId;
    private final List<ItemDbDto> items;

    public InventoryDbDto(long characterId, @Nullable List<ItemDbDto> items) {
        List<ItemDbDto> frozen = items == null
                ? Collections.<ItemDbDto>emptyList()
                : Collections.unmodifiableList(new ArrayList<ItemDbDto>(items));
        requireOwnInventory(characterId, frozen);
        this.characterId = characterId;
        this.items = frozen;
    }

    private static void requireOwnInventory(long characterId, List<ItemDbDto> rows) {
        Set<Long> seen = new HashSet<Long>();
        for (ItemDbDto row : rows) {
            if (row == null) {
                throw new IllegalArgumentException("InventoryDbDto.items must not contain null");
            }
            if (!seen.add(row.getId())) {
                throw new IllegalArgumentException("InventoryDbDto.items holds item " + row.getId() + " twice");
            }
            if (row.getOwnerId() == null || row.getOwnerId() != characterId) {
                throw new IllegalArgumentException(
                        "Item " + row.getId() + " is owned by " + row.getOwnerId() + ", not by " + characterId);
            }
            if (row.getLocation() != ItemLocation.INVENTORY && row.getLocation() != ItemLocation.EQUIP) {
                throw new IllegalArgumentException(
                        "Item " + row.getId() + " lies in " + row.getLocation() + ", outside the inventory");
            }
        }
    }

    public long getCharacterId() {
        return characterId;
    }

    /** Each item once, owned by the character, in {@code INVENTORY} or {@code EQUIP}; empty = the inventory is empty. */
    public List<ItemDbDto> getItems() {
        return items == null ? Collections.<ItemDbDto>emptyList() : items;
    }

    public Builder toBuilder() {
        return new Builder().characterId(characterId).items(items);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof InventoryDbDto)) return false;
        InventoryDbDto that = (InventoryDbDto) o;
        return characterId == that.characterId && Objects.equals(getItems(), that.getItems());
    }

    @Override
    public int hashCode() {
        return Objects.hash(characterId, getItems());
    }

    @Override
    public String toString() {
        return "InventoryDbDto[characterId=" + characterId + ", items=" + items + "]";
    }

    public static final class Builder {
        private long characterId;
        private @Nullable List<ItemDbDto> items;

        public Builder characterId(long characterId) {
            this.characterId = characterId;
            return this;
        }

        public Builder items(@Nullable List<ItemDbDto> items) {
            this.items = items;
            return this;
        }

        public InventoryDbDto build() {
            return new InventoryDbDto(characterId, items);
        }
    }
}
