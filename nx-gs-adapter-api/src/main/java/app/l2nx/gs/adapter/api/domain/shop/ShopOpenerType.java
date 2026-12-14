package app.l2nx.gs.adapter.api.domain.shop;

public enum ShopOpenerType {
    /** An NPC dialog opens the shop; an NPC that only opens the community board is {@link #COMMUNITY_BOARD}. */
    NPC,

    COMMUNITY_BOARD,

    ITEM,

    /** A client window opens the shop with no NPC, as the Essence limit shop. */
    CLIENT_MENU
}
