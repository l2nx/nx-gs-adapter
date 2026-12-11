package app.l2nx.gs.adapter.api.kafka.sync.gd.enchant;

import app.l2nx.gs.adapter.api.domain.item.ItemGrade;
import app.l2nx.gs.adapter.api.domain.item.ItemType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/** The target rules {@link EnchantScroll} and {@link EnchantSupportItem} share. */
final class EnchantTargets {

    private static final Set<ItemGrade> MAIN_GRADES = Collections.unmodifiableSet(
            EnumSet.of(ItemGrade.NONE, ItemGrade.D, ItemGrade.C, ItemGrade.B, ItemGrade.A, ItemGrade.S, ItemGrade.R));

    private EnchantTargets() {}

    static int itemTemplateId(int itemTemplateId) {
        if (itemTemplateId <= 0) {
            throw new IllegalArgumentException("itemTemplateId must be positive, got " + itemTemplateId);
        }
        return itemTemplateId;
    }

    static ItemType targetItemType(@Nullable ItemType targetItemType) {
        if (targetItemType != ItemType.WEAPON && targetItemType != ItemType.ARMOR) {
            throw new IllegalArgumentException("targetItemType must be WEAPON or ARMOR, got " + targetItemType);
        }
        return targetItemType;
    }

    static ItemGrade targetGrade(@Nullable ItemGrade targetGrade) {
        if (targetGrade == null || !MAIN_GRADES.contains(targetGrade)) {
            throw new IllegalArgumentException("targetGrade must be a main grade, got " + targetGrade);
        }
        return targetGrade;
    }

    static void enchantLevels(int minEnchantLevel, @Nullable Integer maxEnchantLevel) {
        if (minEnchantLevel < 0) {
            throw new IllegalArgumentException("minEnchantLevel must not be negative, got " + minEnchantLevel);
        }
        if (maxEnchantLevel != null && maxEnchantLevel < minEnchantLevel) {
            throw new IllegalArgumentException(
                    "maxEnchantLevel " + maxEnchantLevel + " is below minEnchantLevel " + minEnchantLevel);
        }
    }

    static List<Integer> targetItemTemplateIds(@Nullable List<Integer> targetItemTemplateIds) {
        if (targetItemTemplateIds == null) {
            throw new IllegalArgumentException("targetItemTemplateIds is required");
        }
        List<Integer> copy = new ArrayList<Integer>(targetItemTemplateIds);
        Set<Integer> seen = new HashSet<Integer>();
        for (Integer id : copy) {
            if (id == null || id <= 0) {
                throw new IllegalArgumentException("targetItemTemplateIds must hold positive ids, got " + id);
            }
            if (!seen.add(id)) {
                throw new IllegalArgumentException("targetItemTemplateIds repeats " + id);
            }
        }
        return Collections.unmodifiableList(copy);
    }
}
