package app.l2nx.gs.adapter.api.domain.item;

import app.l2nx.gs.adapter.api.Vocabularies;
import org.jspecify.annotations.Nullable;

/**
 * Why a character's item count changed; the wire value is the constant name. A host never invents a token: what
 * no value explains travels as an untracked row. Delta sign is the character's view: {@code +} gained, {@code -} lost.
 */
public enum ItemSource {

    /** Picked up or looted ({@code +}); thrown on the ground ({@code -}). */
    DROP,

    SWEEP,

    FISHING,

    QUEST,

    REWARD,

    CRAFT,

    CONSUME,

    /** Scrolls, stones and items lost to a failed enchant ({@code -}); what the attempt returned ({@code +}). */
    ENCHANT,

    CRYSTALLIZE,

    /** Dropped on death; the row names the killer when known. */
    DEATH_DROP,

    /** A fee the game charged: teleport, service, tax. The fee of a private store sale is not one. */
    FEE,

    NPC_BUY,

    NPC_SELL,

    MULTISELL,

    EXCHANGE,

    PRIVATE_STORE,

    MAIL,

    /** Loot handed out by the party rule; names the member whose kill or pickup gave it, when another's. */
    PARTY_DISTRIBUTE,

    WAREHOUSE,

    PET,

    FREIGHT,

    ADMIN,

    DONATE,

    PLATFORM;

    public static @Nullable ItemSource fromToken(@Nullable String token) {
        return Vocabularies.fromToken(ItemSource.class, token);
    }
}
