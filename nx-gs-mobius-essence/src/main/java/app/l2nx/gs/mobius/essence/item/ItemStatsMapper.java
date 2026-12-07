package app.l2nx.gs.mobius.essence.item;

import app.l2nx.gs.adapter.api.domain.stat.Stat;
import app.l2nx.gs.adapter.api.domain.stat.StatOperation;
import app.l2nx.gs.adapter.api.kafka.sync.gd.itemtemplate.ItemStats;
import app.l2nx.gs.mobius.essence.engine.EngineFields;
import app.l2nx.gs.mobius.essence.vocab.StatVocabulary;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;
import org.l2jmobius.gameserver.entity.item.ItemTemplate;
import org.l2jmobius.gameserver.entity.item.Weapon;
import org.l2jmobius.gameserver.mechanics.stats.functions.FuncTemplate;

/**
 * The item's stat functions (all additive in the datapack) and the weapon mechanics the engine reads from the weapon
 * itself. The weapon's own attack range is not one: the engine reads the range from the stat function only.
 */
final class ItemStatsMapper {

    private ItemStatsMapper() {}

    @SuppressWarnings("unchecked")
    static @Nullable ItemStats of(ItemTemplate item, Consumer<String> unmappedStat) {
        final Map<String, Double> stats = new LinkedHashMap<>();
        final Map<org.l2jmobius.gameserver.mechanics.stats.Stat, FuncTemplate> funcs =
                (Map<org.l2jmobius.gameserver.mechanics.stats.Stat, FuncTemplate>)
                        EngineFields.require(item, "_funcTemplates");
        if (funcs != null) {
            funcs.forEach((stat, func) -> add(stats, stat.name(), func.getValue(), unmappedStat));
        }
        if (!(item instanceof Weapon weapon)) {
            return stats.isEmpty() ? null : ItemStats.builder().stats(stats).build();
        }
        mechanic(stats, Stat.P_ATK_RADIUS, weapon.getBaseAttackRadius());
        mechanic(stats, Stat.P_ATK_ANGLE, weapon.getBaseAttackAngle());
        mechanic(stats, Stat.SOULSHOT_COUNT, weapon.getSoulShotCount());
        mechanic(stats, Stat.SPIRITSHOT_COUNT, weapon.getSpiritShotCount());
        mechanic(stats, Stat.MP_CONSUME, weapon.getMpConsume());
        reducedConsumption(
                stats,
                Stat.REDUCED_SOULSHOT_COUNT,
                weapon.getReducedSoulShot(),
                Stat.REDUCED_SOULSHOT_CHANCE,
                weapon.getReducedSoulShotChance());
        reducedConsumption(
                stats,
                Stat.REDUCED_MP_CONSUME_COUNT,
                weapon.getReducedMpConsume(),
                Stat.REDUCED_MP_CONSUME_CHANCE,
                weapon.getReducedMpConsumeChance());
        return ItemStats.builder()
                .magicWeapon(weapon.isMagicWeapon())
                .stats(stats.isEmpty() ? null : stats)
                .build();
    }

    // The map holds additive values only: an engine stat the vocabulary inverts has no key here.
    private static void add(Map<String, Double> stats, String statRaw, double value, Consumer<String> unmappedStat) {
        boolean mapped = false;
        for (StatVocabulary.Canonical canonical : StatVocabulary.canonical(statRaw, StatOperation.ADD, value)) {
            if (canonical.stat() != null && canonical.operation() == StatOperation.ADD) {
                stats.putIfAbsent(canonical.stat().name(), value);
                mapped = true;
            }
        }
        if (!mapped) {
            unmappedStat.accept(statRaw);
        }
    }

    private static void mechanic(Map<String, Double> stats, Stat stat, int value) {
        if (value != 0) {
            stats.putIfAbsent(stat.name(), (double) value);
        }
    }

    private static void reducedConsumption(
            Map<String, Double> stats, Stat countStat, int count, Stat chanceStat, int chance) {
        if (count > 0) {
            stats.put(countStat.name(), (double) count);
            stats.put(chanceStat.name(), (double) chance);
        }
    }
}
