package app.l2nx.gs.mobius.essence.skill;

import app.l2nx.gs.adapter.api.domain.skill.SkillRewardKind;
import app.l2nx.gs.adapter.api.kafka.sync.gd.skill.produced.SkillProducedItem;
import app.l2nx.gs.adapter.api.kafka.sync.gd.skill.produced.SkillProducedItemGroup;
import app.l2nx.gs.mobius.essence.engine.EngineFields;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.l2jmobius.gameserver.entity.item.holders.ExtractableProductItem;
import org.l2jmobius.gameserver.entity.item.holders.RestorationItemHolder;
import org.l2jmobius.gameserver.mechanics.effects.AbstractEffect;
import org.l2jmobius.gameserver.mechanics.skill.EffectScope;
import org.l2jmobius.gameserver.mechanics.skill.Skill;

/** Items granted by the {@code Restoration} / {@code RestorationRandom} effects of a skill level. */
final class SkillProducedItems {

    private SkillProducedItems() {}

    static @Nullable List<SkillProducedItemGroup> of(Skill skill) {
        final List<SkillProducedItemGroup> out = new ArrayList<>();
        for (EffectScope scope : EffectScope.values()) {
            final List<AbstractEffect> effects = skill.getEffects(scope);
            if (effects == null) {
                continue;
            }
            for (AbstractEffect effect : effects) {
                switch (effect.getClass().getSimpleName()) {
                    case "Restoration" -> out.add(restoration(effect));
                    case "RestorationRandom" -> restorationRandom(effect, out);
                    default -> {}
                }
            }
        }
        return out.isEmpty() ? null : out;
    }

    static @Nullable SkillRewardKind rewardKind(int itemId) {
        if (itemId > 0) {
            return SkillRewardKind.ITEM;
        }
        return switch (itemId) {
            case -100 -> SkillRewardKind.PC_CAFE_POINTS;
            case -200 -> SkillRewardKind.CLAN_REPUTATION;
            case -300 -> SkillRewardKind.FAME;
            default -> null;
        };
    }

    private static SkillProducedItemGroup restoration(AbstractEffect effect) {
        final int itemId = (Integer) EngineFields.require(effect, "_itemId");
        final int enchant = (Integer) EngineFields.require(effect, "_itemEnchantmentLevel");
        return SkillProducedItemGroup.builder()
                .enchantLevel(enchant > 0 ? enchant : null)
                .items(List.of(item(itemId, (Long) EngineFields.require(effect, "_itemCount"))))
                .build();
    }

    @SuppressWarnings("unchecked")
    private static void restorationRandom(AbstractEffect effect, List<SkillProducedItemGroup> out) {
        for (ExtractableProductItem product :
                (List<ExtractableProductItem>) EngineFields.require(effect, "_products")) {
            final List<SkillProducedItem> items =
                    new ArrayList<>(product.getItems().size());
            for (RestorationItemHolder holder : product.getItems()) {
                items.add(item(holder.getId(), holder.getCount()));
            }
            out.add(SkillProducedItemGroup.builder()
                    .chancePercent(product.getChance())
                    .enchantLevel(groupEnchant(product.getItems()))
                    .items(items)
                    .build());
        }
    }

    // The group carries one fixed enchant level, so items that differ or roll a [min, max] range have no exact value.
    private static @Nullable Integer groupEnchant(List<RestorationItemHolder> items) {
        final int level = items.getFirst().getMaxEnchant();
        for (RestorationItemHolder holder : items) {
            if (holder.getMinEnchant() != level || holder.getMaxEnchant() != level) {
                return null;
            }
        }
        return level > 0 ? level : null;
    }

    private static SkillProducedItem item(int itemId, long count) {
        return SkillProducedItem.builder()
                .itemTemplateId(itemId)
                .rewardKind(rewardKind(itemId))
                .minCount(count)
                .build();
    }
}
