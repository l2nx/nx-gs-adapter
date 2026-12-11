package app.l2nx.gs.adapter.api.domain.item;

/**
 * Etc-item type of an {@link ItemType#ETC} item. A source type with no counterpart here is
 * {@code null} on the wire.
 *
 * <p>An item carries an {@code ENCHANT_*} constant exactly when the server's enchant registry holds it, and the value
 * is {@code etcItemType()} of its {@code EnchantScroll} or {@code EnchantSupportItem} record; enchant material outside
 * the registry is {@link #SCROLL} (a scroll) or {@link #NONE} (a chance increase item).</p>
 */
public enum EtcItemType {
    ARROW,
    BOLT,
    CASTLE_GUARD,
    CHANGE_ATTR,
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
    SCROLL_ENCHANT_ATTR,
    SEED,
    SEED_2,
    SHOT,
    SPELLBOOK,
    TICKET_OF_LORD
}
