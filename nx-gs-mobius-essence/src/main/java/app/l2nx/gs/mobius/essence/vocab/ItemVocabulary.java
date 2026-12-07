package app.l2nx.gs.mobius.essence.vocab;

import app.l2nx.gs.adapter.api.Vocabularies;
import app.l2nx.gs.adapter.api.domain.item.EtcItemType;
import app.l2nx.gs.adapter.api.domain.item.ItemEquipSlot;
import app.l2nx.gs.adapter.api.domain.item.ItemGrade;
import org.jspecify.annotations.Nullable;
import org.l2jmobius.gameserver.entity.item.enums.BodyPart;
import org.l2jmobius.gameserver.entity.item.type.CrystalType;

/**
 * Mobius etc item types, body parts and crystal types to canonical tokens; a token with no exact canonical meaning
 * (giant, cursed and multi enchant scrolls, shape shifting, single ear or finger slots, artifacts) has none.
 */
public final class ItemVocabulary {

    private ItemVocabulary() {}

    public static @Nullable EtcItemType etcItemType(org.l2jmobius.gameserver.entity.item.type.EtcItemType type) {
        return switch (type) {
            case SEED2 -> EtcItemType.SEED_2;
            case MATURECROP -> EtcItemType.MATURE_CROP;
            case ENCHT_WP -> EtcItemType.SCROLL_ENCHANT_WEAPON;
            case ENCHT_AM -> EtcItemType.SCROLL_ENCHANT_ARMOR;
            case BLESS_ENCHT_WP -> EtcItemType.BLESS_SCROLL_ENCHANT_WEAPON;
            case BLESS_ENCHT_AM -> EtcItemType.BLESS_SCROLL_ENCHANT_ARMOR;
            case ENCHT_ATTR -> EtcItemType.SCROLL_ENCHANT_ATTR;
            case ENCHT_ATTR_INC_PROP_ENCHT_WP -> EtcItemType.SCROLL_INC_ENCHANT_PROP_WEAPON;
            case ENCHT_ATTR_INC_PROP_ENCHT_AM -> EtcItemType.SCROLL_INC_ENCHANT_PROP_ARMOR;
            case ENCHT_ATTR_ANCIENT_CRYSTAL_ENCHANT_WP -> EtcItemType.ANCIENT_CRYSTAL_ENCHANT_WEAPON;
            case ENCHT_ATTR_ANCIENT_CRYSTAL_ENCHANT_AM -> EtcItemType.ANCIENT_CRYSTAL_ENCHANT_ARMOR;
            // Items whose passive skills hold while they lie in the inventory, as the rune of other builds.
            case ENCHT_ATTR_RUNE -> EtcItemType.RUNE;
            case ENCHT_ATTRT_RUNE_SELECT -> EtcItemType.RUNE_SELECT;
            case SOULSHOT -> EtcItemType.SHOT;
            default -> Vocabularies.fromToken(EtcItemType.class, type.name());
        };
    }

    public static @Nullable ItemEquipSlot equipSlot(BodyPart bodyPart) {
        return switch (bodyPart) {
            case LR_EAR -> ItemEquipSlot.EAR;
            case LR_FINGER -> ItemEquipSlot.FINGER;
            case ALLDRESS -> ItemEquipSlot.ALL_DRESS;
            case HAIR2 -> ItemEquipSlot.HAIR_2;
            case HAIRALL -> ItemEquipSlot.HAIR_ALL;
            case DECO -> ItemEquipSlot.DECORATION;
            case BABYPET -> ItemEquipSlot.BABY_PET;
            case GREATWOLF -> ItemEquipSlot.GREAT_WOLF;
            default -> Vocabularies.fromToken(ItemEquipSlot.class, bodyPart.name());
        };
    }

    public static @Nullable ItemGrade grade(CrystalType crystalType) {
        return Vocabularies.fromToken(ItemGrade.class, crystalType.name());
    }
}
