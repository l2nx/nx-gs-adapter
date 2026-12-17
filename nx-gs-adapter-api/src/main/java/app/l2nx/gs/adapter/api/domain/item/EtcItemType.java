package app.l2nx.gs.adapter.api.domain.item;

/**
 * {@code null} on the wire when the source type has no counterpart. {@code ENCHANT_*} and {@link #ATTRIBUTE_STONE} mark
 * only items in the server's enchant or attribute stone registry; others are {@link #SCROLL} or {@link #NONE}.
 * {@link #LIFE_STONE} marks only items in the life stone registry; others keep the host-mapped engine subtype.
 */
public enum EtcItemType {
    ARROW,
    ATTRIBUTE_CHANGE_ITEM,
    ATTRIBUTE_STONE,
    BOLT,
    CASTLE_GUARD,
    COUPON,
    CROP,
    DYE,
    ELIXIR,
    ENCHANT_SCROLL_ARMOR,
    ENCHANT_SCROLL_WEAPON,
    ENCHANT_SUPPORT_ITEM_ARMOR,
    ENCHANT_SUPPORT_ITEM_WEAPON,
    ENSOUL_STONE,
    HARVEST,
    HERB,
    LIFE_STONE,
    LOTTO,
    LURE,
    MATERIAL,
    MATURE_CROP,
    MONEY,
    NONE,
    PET_COLLAR,
    POTION,
    RACE_TICKET,
    RECIPE,
    RUNE,
    RUNE_SELECT,
    SCROLL,
    SEED,
    SEED_2,
    SHOT,
    SPELLBOOK,
    TICKET_OF_LORD
}
