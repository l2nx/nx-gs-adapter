package app.l2nx.gs.mobius.essence.item;

import app.l2nx.gs.adapter.api.domain.item.ArmorType;
import app.l2nx.gs.adapter.api.domain.item.EtcItemType;
import app.l2nx.gs.adapter.api.domain.item.ItemClass;
import app.l2nx.gs.adapter.api.domain.item.ItemEquipSlot;
import app.l2nx.gs.adapter.api.domain.item.ItemGrade;
import app.l2nx.gs.adapter.api.domain.item.WeaponType;
import app.l2nx.gs.adapter.api.kafka.sync.gd.itemtemplate.ItemRestrictions;
import app.l2nx.gs.adapter.api.kafka.sync.gd.itemtemplate.ItemTemplate;
import app.l2nx.gs.adapter.api.kafka.sync.gd.itemtemplate.ItemUpgrade;
import app.l2nx.gs.adapter.api.localization.LocalizedText;
import app.l2nx.gs.adapter.api.spi.provider.ItemTemplateProvider;
import app.l2nx.gs.mobius.essence.client.ClientDisplay;
import app.l2nx.gs.mobius.essence.vocab.ItemTypeVocabulary;
import app.l2nx.gs.mobius.essence.vocab.ItemVocabulary;
import java.util.Arrays;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import org.jspecify.annotations.Nullable;
import org.l2jmobius.gameserver.config.custom.MerchantZeroSellPriceConfig;
import org.l2jmobius.gameserver.data.xml.ItemData;
import org.l2jmobius.gameserver.entity.item.Armor;
import org.l2jmobius.gameserver.entity.item.EtcItem;
import org.l2jmobius.gameserver.entity.item.Weapon;
import org.l2jmobius.gameserver.entity.item.enums.BodyPart;

/**
 * The wire has no raw field for the item vocabularies, so a token without a canonical value is sent as {@code null}
 * and logged once per snapshot.
 */
public final class MobiusItemTemplateProvider implements ItemTemplateProvider {

    private static final System.Logger LOG = System.getLogger(MobiusItemTemplateProvider.class.getName());

    private final ClientDisplay display;

    public MobiusItemTemplateProvider(ClientDisplay display) {
        this.display = display;
    }

    @Override
    public String entityName() {
        return "itemtemplate";
    }

    @Override
    public Collection<ItemTemplate> snapshot() {
        final Map<String, Integer> unmapped = new TreeMap<>();
        final Collection<ItemTemplate> items = Arrays.stream(
                        ItemData.getInstance().getAllItems())
                .filter(Objects::nonNull)
                .map(item -> map(item, unmapped))
                .toList();
        if (!unmapped.isEmpty()) {
            LOG.log(System.Logger.Level.WARNING, "Item tokens without a canonical value, sent as null: {0}", unmapped);
        }
        return items;
    }

    private ItemTemplate map(org.l2jmobius.gameserver.entity.item.ItemTemplate item, Map<String, Integer> unmapped) {
        final LocalizedText clientName = display.itemName(item.getId());
        return ItemTemplate.builder()
                .id(item.getId())
                .type(item.isWeapon() ? ItemClass.WEAPON : item.isArmor() ? ItemClass.ARMOR : ItemClass.ETC)
                .icon(blankToNull(item.getIcon()))
                .name(ClientDisplay.withDatapackEnglish(clientName, item.getName()))
                .weight(item.getWeight())
                .referencePrice((long) item.getReferencePrice())
                .npcSellPrice(npcSellPrice(item))
                .material(item.getMaterialType().name())
                .grade(grade(item, unmapped))
                .equipSlot(equipSlot(item, unmapped))
                .weaponType(item instanceof Weapon weapon ? weaponType(weapon, unmapped) : null)
                .armorType(item instanceof Armor armor ? armorType(armor, unmapped) : null)
                .etcItemType(item instanceof EtcItem etcItem ? etcItemType(etcItem, unmapped) : null)
                .stackable(item.isStackable())
                .questItem(item.isQuestItem())
                .petUsable(item.isForNpc())
                .defaultAction(item.getDefaultAction().name())
                .useHandler(item instanceof EtcItem etcItem ? blankToNull(etcItem.getHandlerName()) : null)
                .duration(item.getDuration() == -1 ? null : item.getDuration())
                .reuseDelayMs(item.getReuseDelay())
                .skills(ItemSkillRefs.of(item))
                .stats(ItemStatsMapper.of(item, stat -> miss(unmapped, "stat " + stat)))
                .restrictions(restrictions(item))
                .upgrade(upgrade(item))
                .gearScore(item.getGearScore() > 0 ? item.getGearScore() : null)
                .build();
    }

    // The engine pays half the reference price, or nothing on a zero-sell-price server.
    private static @Nullable Long npcSellPrice(org.l2jmobius.gameserver.entity.item.ItemTemplate item) {
        if (!item.isSellable()) {
            return null;
        }
        return MerchantZeroSellPriceConfig.MERCHANT_ZERO_SELL_PRICE ? 0L : item.getReferencePrice() / 2L;
    }

    private static ItemRestrictions restrictions(org.l2jmobius.gameserver.entity.item.ItemTemplate item) {
        return ItemRestrictions.builder()
                .tradable(item.isTradeable())
                .dropable(item.isDropable())
                .sellable(item.isSellable())
                .destroyable(item.isDestroyable())
                .warehouseDepositable(item.isDepositable())
                .freightable(item.isFreightable())
                .olympiadRestricted(item.isOlyRestrictedItem())
                .eventRestricted(item.isEventRestrictedItem())
                .build();
    }

    private static ItemUpgrade upgrade(org.l2jmobius.gameserver.entity.item.ItemTemplate item) {
        return ItemUpgrade.builder()
                .enchantable(item.isEnchantable())
                .defaultEnchantLevel(item.getDefaultEnchantLevel() != 0 ? item.getDefaultEnchantLevel() : null)
                .attributable(item.isElementable())
                .crystallizable(item.isCrystallizable())
                .crystalCount(item.getCrystalCount())
                .build();
    }

    private static @Nullable String grade(
            org.l2jmobius.gameserver.entity.item.ItemTemplate item, Map<String, Integer> unmapped) {
        final ItemGrade grade = ItemVocabulary.grade(item.getCrystalType());
        if (grade == null) {
            miss(unmapped, "grade " + item.getCrystalType());
        }
        return grade == null ? null : grade.name();
    }

    private static @Nullable ItemEquipSlot equipSlot(
            org.l2jmobius.gameserver.entity.item.ItemTemplate item, Map<String, Integer> unmapped) {
        final BodyPart bodyPart = item.getBodyPart();
        if (bodyPart == BodyPart.NONE) {
            return null;
        }
        // The engine keeps no body part for a datapack name it does not know.
        if (bodyPart == null) {
            miss(unmapped, "equipSlot unknown to the engine");
            return null;
        }
        final ItemEquipSlot slot = ItemVocabulary.equipSlot(bodyPart);
        if (slot == null) {
            miss(unmapped, "equipSlot " + bodyPart);
        }
        return slot;
    }

    private static @Nullable WeaponType weaponType(Weapon weapon, Map<String, Integer> unmapped) {
        final WeaponType type =
                ItemTypeVocabulary.weaponType(weapon.getItemType().name());
        if (type == null) {
            miss(unmapped, "weaponType " + weapon.getItemType());
        }
        return type;
    }

    private static @Nullable ArmorType armorType(Armor armor, Map<String, Integer> unmapped) {
        final ArmorType type = ItemTypeVocabulary.armorType(armor.getItemType().name());
        if (type == null) {
            miss(unmapped, "armorType " + armor.getItemType());
        }
        return type;
    }

    private static @Nullable EtcItemType etcItemType(EtcItem etcItem, Map<String, Integer> unmapped) {
        final EtcItemType type = ItemVocabulary.etcItemType(etcItem.getItemType());
        if (type == null) {
            miss(unmapped, "etcItemType " + etcItem.getItemType());
        }
        return type;
    }

    private static void miss(Map<String, Integer> unmapped, String token) {
        unmapped.merge(token, 1, Integer::sum);
    }

    private static @Nullable String blankToNull(@Nullable String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
