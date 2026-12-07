package app.l2nx.gs.mobius.essence.skill;

import app.l2nx.gs.adapter.api.Vocabularies;
import app.l2nx.gs.adapter.api.domain.character.CharacterRace;
import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassRef;
import app.l2nx.gs.adapter.api.domain.clan.SocialClass;
import app.l2nx.gs.adapter.api.domain.skill.SkillTreeKind;
import app.l2nx.gs.adapter.api.kafka.sync.gd.skill.learn.SkillLearn;
import app.l2nx.gs.adapter.api.kafka.sync.gd.skill.learn.SkillLearnItem;
import app.l2nx.gs.adapter.api.kafka.sync.gd.skill.learn.SkillLearnItemSet;
import app.l2nx.gs.adapter.api.kafka.sync.gd.skill.learn.SkillLevelRef;
import app.l2nx.gs.mobius.essence.engine.EngineFields;
import app.l2nx.gs.mobius.essence.vocab.CharacterClassVocabulary;
import app.l2nx.gs.mobius.essence.vocab.CreatureVocabulary;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;
import org.l2jmobius.gameserver.data.xml.SkillTreeData;
import org.l2jmobius.gameserver.entity.actor.enums.creature.Race;
import org.l2jmobius.gameserver.entity.actor.enums.player.PlayerClass;
import org.l2jmobius.gameserver.entity.actor.enums.player.SubclassType;
import org.l2jmobius.gameserver.entity.item.holders.ItemHolder;
import org.l2jmobius.gameserver.mechanics.skill.holders.SkillHolder;

/** The awakening-save tree is not emitted: the engine keeps only its skill ids, without the level a learn needs. */
final class SkillLearnIndex {

    private static final System.Logger LOG = System.getLogger(SkillLearnIndex.class.getName());

    private static final Comparator<SkillLearn> ORDER = Comparator.comparing(
                    SkillLearn::getTreeKind, Comparator.nullsFirst(Comparator.<SkillTreeKind>naturalOrder()))
            .thenComparing(SkillLearn::getTreeName, Comparator.nullsFirst(Comparator.<String>naturalOrder()))
            .thenComparing(
                    (SkillLearn learn) ->
                            learn.getClazz() == null ? null : learn.getClazz().getClazz(),
                    Comparator.nullsFirst(Comparator.naturalOrder()))
            .thenComparing(
                    (SkillLearn learn) ->
                            learn.getClazz() == null ? null : learn.getClazz().getTier(),
                    Comparator.nullsFirst(Comparator.naturalOrder()))
            .thenComparing(SkillLearn::getSkillLevel);

    private final Map<Integer, List<SkillLearn>> bySkill = new HashMap<>();

    private SkillLearnIndex() {}

    @SuppressWarnings("unchecked")
    static Map<Integer, List<SkillLearn>> build() {
        final SkillTreeData trees = SkillTreeData.getInstance();
        final SkillLearnIndex index = new SkillLearnIndex();
        for (PlayerClass playerClass : PlayerClass.values()) {
            final CharacterClassRef clazz = CharacterClassVocabulary.ref(playerClass);
            final Map<Long, org.l2jmobius.gameserver.mechanics.skill.holders.SkillLearn> complete =
                    trees.getCompleteClassSkillTree(playerClass);
            final Map<Long, org.l2jmobius.gameserver.mechanics.skill.holders.SkillLearn> transfer =
                    trees.getTransferSkillTree(playerClass);
            if (clazz == null) {
                if (!complete.isEmpty() || (transfer != null && !transfer.isEmpty())) {
                    LOG.log(
                            System.Logger.Level.WARNING,
                            "class {0} has no api class token, its learns are not emitted",
                            playerClass);
                }
                continue;
            }
            index.add(complete.values(), SkillTreeKind.CLASS, "classSkillTree", null, clazz, null);
            if (transfer != null) {
                index.add(transfer.values(), SkillTreeKind.TRANSFER, "transferSkillTree", null, clazz, null);
            }
        }
        for (Race race : Race.values()) {
            index.add(trees.getRaceSkillTree(race), SkillTreeKind.RACE, "raceSkillTree", null, null, race);
        }
        ((Map<SubclassType, Map<Long, org.l2jmobius.gameserver.mechanics.skill.holders.SkillLearn>>)
                        EngineFields.requireStatic(SkillTreeData.class, "_revelationSkillTree"))
                .forEach((type, tree) -> index.add(
                        tree.values(), SkillTreeKind.REVELATION, "revelationSkillTree", type.name(), null, null));
        index.add(trees.getCollectSkillTree(), SkillTreeKind.COLLECTION, "collectSkillTree");
        index.add(trees.getFishingSkillTree(), SkillTreeKind.FISHING, "fishingSkillTree");
        index.add(trees.getPledgeSkillTree(), SkillTreeKind.CLAN, "pledgeSkillTree");
        index.add(trees.getSubPledgeSkillTree(), SkillTreeKind.CLAN_SUBUNIT, "subPledgeSkillTree");
        index.add(trees.getSubClassSkillTree(), SkillTreeKind.SUB_CLASS, "subClassSkillTree");
        index.add(trees.getTransformSkillTree(), SkillTreeKind.TRANSFORMATION, "transformSkillTree");
        index.add(trees.getAbilitySkillTree(), SkillTreeKind.ABILITY, "abilitySkillTree");
        index.add(trees.getAlchemySkillTree(), SkillTreeKind.ALCHEMY, "alchemySkillTree");
        index.add(staticTree("_dualClassSkillTree"), SkillTreeKind.DUAL_CLASS, "dualClassSkillTree");
        index.add(staticTree("_nobleSkillTree"), SkillTreeKind.NOBLESSE, "nobleSkillTree");
        index.add(staticTree("_heroSkillTree"), SkillTreeKind.HERO, "heroSkillTree");
        index.add(staticTree("_gameMasterSkillTree"), SkillTreeKind.GAME_MASTER, "gameMasterSkillTree");
        index.add(staticTree("_gameMasterAuraSkillTree"), SkillTreeKind.GAME_MASTER_AURA, "gameMasterAuraSkillTree");
        index.bySkill.values().forEach(learns -> learns.sort(ORDER));
        return index.bySkill;
    }

    @SuppressWarnings("unchecked")
    private static Map<Long, org.l2jmobius.gameserver.mechanics.skill.holders.SkillLearn> staticTree(String field) {
        return (Map<Long, org.l2jmobius.gameserver.mechanics.skill.holders.SkillLearn>)
                EngineFields.requireStatic(SkillTreeData.class, field);
    }

    private void add(
            Map<Long, org.l2jmobius.gameserver.mechanics.skill.holders.SkillLearn> tree,
            SkillTreeKind kind,
            String kindRaw) {
        add(tree.values(), kind, kindRaw, null, null, null);
    }

    private void add(
            Collection<org.l2jmobius.gameserver.mechanics.skill.holders.SkillLearn> entries,
            SkillTreeKind kind,
            String kindRaw,
            @Nullable String treeName,
            @Nullable CharacterClassRef clazz,
            @Nullable Race treeRace) {
        for (org.l2jmobius.gameserver.mechanics.skill.holders.SkillLearn entry : entries) {
            bySkill.computeIfAbsent(entry.getSkillId(), id -> new ArrayList<>())
                    .add(learn(entry, kind, kindRaw, treeName, clazz, treeRace));
        }
    }

    private static SkillLearn learn(
            org.l2jmobius.gameserver.mechanics.skill.holders.SkillLearn entry,
            SkillTreeKind kind,
            String kindRaw,
            @Nullable String treeName,
            @Nullable CharacterClassRef clazz,
            @Nullable Race treeRace) {
        final boolean clanTree = kind == SkillTreeKind.CLAN || kind == SkillTreeKind.CLAN_SUBUNIT;
        final boolean abilityTree = kind == SkillTreeKind.ABILITY;
        return SkillLearn.builder()
                .treeKind(kind)
                .treeKindRaw(kindRaw)
                .treeName(treeName)
                .clazz(clazz)
                .skillLevel(entry.getSkillLevel())
                .requiredLevel(clanTree ? null : entry.getGetLevel())
                .requiredClanLevel(clanTree ? entry.getGetLevel() : null)
                .learnSp(clanTree ? null : entry.getLevelUpSp())
                .learnClanReputation(clanTree ? entry.getLevelUpSp() : null)
                .autoLearn(entry.isAutoGet())
                .learnedByNpc(entry.isLearnedByNpc())
                .learnedByForgottenScroll(entry.isLearnedByFS())
                .requiredItemSets(itemSets(entry.getRequiredItems()))
                .prerequisites(prerequisites(entry.getPreReqSkills()))
                .races(races(treeRace != null ? List.of(treeRace) : entry.getRaces()))
                .residenceIds(sortedOrNull(entry.getResidenceIds()))
                .socialClass(
                        entry.getSocialClass() == null
                                ? null
                                : Vocabularies.fromToken(
                                        SocialClass.class,
                                        entry.getSocialClass().name()))
                .removedSkillIds(sortedOrNull(entry.getRemoveSkills()))
                .requiredDualClassLevel(kind == SkillTreeKind.DUAL_CLASS ? entry.getDualClassLevel() : null)
                .abilityTreeId(abilityTree ? entry.getTreeId() : null)
                .abilityRow(abilityTree ? entry.getRow() : null)
                .abilityColumn(abilityTree ? entry.getColumn() : null)
                .abilityPointsRequired(abilityTree ? entry.getPointsRequired() : null)
                .build();
    }

    /**
     * The engine requires every element of the outer list and accepts any id of an inner list; the wire is any-of
     * sets of all-of items, so the alternatives multiply out into one set per combination.
     */
    private static @Nullable List<SkillLearnItemSet> itemSets(List<List<ItemHolder>> required) {
        if (required.isEmpty()) {
            return null;
        }
        List<List<SkillLearnItem>> combinations = List.of(List.of());
        for (List<ItemHolder> alternatives : required) {
            final List<List<SkillLearnItem>> next = new ArrayList<>(combinations.size() * alternatives.size());
            for (List<SkillLearnItem> combination : combinations) {
                for (ItemHolder alternative : alternatives) {
                    final List<SkillLearnItem> items = new ArrayList<>(combination);
                    items.add(SkillLearnItem.builder()
                            .itemTemplateId(alternative.getId())
                            .itemTemplateCount(alternative.getCount())
                            .build());
                    next.add(items);
                }
            }
            combinations = next;
        }
        final List<SkillLearnItemSet> out = new ArrayList<>(combinations.size());
        for (List<SkillLearnItem> items : combinations) {
            out.add(SkillLearnItemSet.builder().items(items).build());
        }
        return out;
    }

    private static @Nullable List<SkillLevelRef> prerequisites(Collection<SkillHolder> holders) {
        if (holders.isEmpty()) {
            return null;
        }
        return holders.stream()
                .map(holder -> SkillLevelRef.builder()
                        .skillId(holder.getSkillId())
                        .skillLevel(holder.getSkillLevel())
                        .build())
                .sorted(Comparator.comparingInt(SkillLevelRef::getSkillId)
                        .thenComparingInt(SkillLevelRef::getSkillLevel))
                .toList();
    }

    private static @Nullable List<CharacterRace> races(Collection<Race> races) {
        if (races.isEmpty()) {
            return null;
        }
        return races.stream()
                .map(CreatureVocabulary::characterRace)
                .filter(Objects::nonNull)
                .sorted()
                .toList();
    }

    private static @Nullable List<Integer> sortedOrNull(Collection<Integer> ids) {
        return ids.isEmpty() ? null : ids.stream().sorted().toList();
    }
}
