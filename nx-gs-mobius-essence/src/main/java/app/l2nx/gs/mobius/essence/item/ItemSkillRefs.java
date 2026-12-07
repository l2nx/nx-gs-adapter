package app.l2nx.gs.mobius.essence.item;

import app.l2nx.gs.adapter.api.domain.item.ItemSkillType;
import app.l2nx.gs.adapter.api.kafka.sync.gd.itemtemplate.ItemSkillRef;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.l2jmobius.gameserver.entity.item.EtcItem;
import org.l2jmobius.gameserver.entity.item.ItemTemplate;
import org.l2jmobius.gameserver.entity.item.enums.BodyPart;
import org.l2jmobius.gameserver.entity.item.holders.ItemSkillHolder;
import org.l2jmobius.gameserver.entity.item.type.EtcItemType;

/**
 * Any item with a body part is typed as worn; off the paperdoll only a casting use handler acts on {@code NORMAL}.
 * {@code ON_BLESSING} with a threshold and {@code ON_MAGIC_SKILL} have no exact type and stay untyped.
 */
final class ItemSkillRefs {

    // Handlers that cast the item's NORMAL skills; shot handlers only broadcast their animation.
    private static final Set<String> CASTING_HANDLERS =
            Set.of("ItemSkillsTemplate", "ItemSkills", "Elixir", "SummonItems", "Harvester", "Seed", "PetFood");

    private ItemSkillRefs() {}

    static @Nullable List<ItemSkillRef> of(ItemTemplate item) {
        final List<ItemSkillHolder> holders = item.getAllSkills();
        if (holders == null) {
            return null;
        }
        final Set<ItemSkillRef> refs = new LinkedHashSet<>();
        for (ItemSkillHolder holder : holders) {
            final ItemSkillRef.Builder ref = ItemSkillRef.builder()
                    .id(holder.getSkillId())
                    .level(holder.getSkillLevel())
                    .typeRaw(holder.getType().name());
            if (item.getBodyPart() != null && item.getBodyPart() != BodyPart.NONE) {
                equipped(ref, item, holder);
            } else if (holder.getType() == org.l2jmobius.gameserver.entity.item.enums.ItemSkillType.NORMAL
                    && castsOnUse(item)) {
                ref.type(ItemSkillType.ON_USE);
            }
            refs.add(ref.build());
        }
        return refs.isEmpty() ? null : new ArrayList<>(refs);
    }

    private static void equipped(ItemSkillRef.Builder ref, ItemTemplate item, ItemSkillHolder holder) {
        final int value = holder.getValue();
        switch (holder.getType()) {
            case NORMAL -> ref.type(ItemSkillType.EQUIPPED);
            case ON_ENCHANT -> {
                if (value > 0) {
                    ref.type(ItemSkillType.EQUIPPED_ENCHANT).minEnchantLevel(value);
                } else {
                    ref.type(ItemSkillType.EQUIPPED);
                }
            }
            case ON_BLESSING -> {
                if (value == 0) {
                    ref.type(ItemSkillType.EQUIPPED_BLESSED);
                }
            }
            case ON_EQUIP -> ref.type(ItemSkillType.ON_EQUIP);
            case ON_UNEQUIP -> ref.type(ItemSkillType.ON_UNEQUIP);
            case ON_CRITICAL_SKILL -> {
                if (item.isWeapon()) {
                    ref.type(ItemSkillType.ON_NORMAL_ATTACK_CRITICAL_HIT).chancePercent(holder.getChance());
                }
            }
            case ON_MAGIC_SKILL -> {}
        }
    }

    // A rune holds its passive skills from the inventory; its use handler cannot cast a passive skill.
    private static boolean castsOnUse(ItemTemplate item) {
        return item instanceof EtcItem etcItem
                && etcItem.getItemType() != EtcItemType.ENCHT_ATTR_RUNE
                && etcItem.getHandlerName() != null
                && CASTING_HANDLERS.contains(etcItem.getHandlerName());
    }
}
