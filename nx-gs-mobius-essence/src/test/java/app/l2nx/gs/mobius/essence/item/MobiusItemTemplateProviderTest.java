package app.l2nx.gs.mobius.essence.item;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.domain.item.ArmorType;
import app.l2nx.gs.adapter.api.domain.item.EtcItemType;
import app.l2nx.gs.adapter.api.domain.item.ItemClass;
import app.l2nx.gs.adapter.api.domain.item.ItemEquipSlot;
import app.l2nx.gs.adapter.api.domain.item.ItemSkillType;
import app.l2nx.gs.adapter.api.domain.item.WeaponType;
import app.l2nx.gs.adapter.api.kafka.sync.gd.itemtemplate.ItemSkillRef;
import app.l2nx.gs.adapter.api.kafka.sync.gd.itemtemplate.ItemTemplate;
import app.l2nx.gs.adapter.core.kafka.gson.AdapterGson;
import app.l2nx.gs.mobius.essence.client.EssenceClient;
import app.l2nx.gs.mobius.essence.engine.MobiusDatapack;
import com.google.gson.Gson;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MobiusItemTemplateProviderTest {

    private static Map<Integer, ItemTemplate> items;

    @BeforeAll
    static void snapshot() {
        MobiusDatapack.load();
        items = new MobiusItemTemplateProvider(EssenceClient.display())
                .snapshot().stream().collect(Collectors.toMap(ItemTemplate::getId, Function.identity()));
    }

    @Nested
    class Snapshot {

        @Test
        void snapshot_shouldEmitEveryDatapackItem() {
            assertTrue(items.size() > 10_000, () -> "items: " + items.size());
        }

        @Test
        void snapshot_shouldSendNoEmptyString() {
            final Gson gson = AdapterGson.create();
            final List<Integer> withEmpty = items.values().stream()
                    .filter(item -> gson.toJson(item).contains("\"\""))
                    .map(ItemTemplate::getId)
                    .toList();

            assertTrue(withEmpty.isEmpty(), () -> "items with an empty string: " + withEmpty);
        }
    }

    @Nested
    class Display {

        @ParameterizedTest(name = "item {0} -> {1}")
        @CsvSource({
            "143, Mystic Sword", // the client renamed the datapack's Sword of Mystic
            "728, Mana Potion" // absent from the client: the datapack name
        })
        void snapshot_shouldTakeClientNameOverDatapackName(int itemId, String expected) {
            assertEquals(expected, items.get(itemId).getName().get("en"));
        }
    }

    @Nested
    class Weapon {

        @Test
        void snapshot_shouldMapWeaponTypeGradeStatsAndMechanics() {
            final ItemTemplate actual = items.get(124); // Two-handed Sword

            assertAll(
                    () -> assertEquals(ItemClass.WEAPON, actual.getType()),
                    () -> assertEquals(WeaponType.SWORD, actual.getWeaponType()),
                    () -> assertEquals("D", actual.getGrade()),
                    () -> assertEquals(ItemEquipSlot.LR_HAND, actual.getEquipSlot()),
                    () -> assertEquals("FINE_STEEL", actual.getMaterial()),
                    () -> assertEquals("Two-handed Sword", actual.getName().get("en")),
                    () -> assertEquals("icon.weapon_two_handed_sword_i00", actual.getIcon()),
                    () -> assertEquals(483_500L, actual.getNpcSellPrice()),
                    () -> assertEquals(78d, actual.getStats().getStats().get("P_ATK")),
                    () -> assertEquals(44d, actual.getStats().getStats().get("P_ATK_RADIUS")),
                    () -> assertEquals(120d, actual.getStats().getStats().get("P_ATK_ANGLE")),
                    () -> assertEquals(1d, actual.getStats().getStats().get("SOULSHOT_COUNT")),
                    () -> assertFalse(actual.getStats().getMagicWeapon()),
                    () -> assertEquals(1758, actual.getUpgrade().getCrystalCount()),
                    () -> assertNull(actual.getGearScore()));
        }
    }

    @Nested
    class Armor {

        @Test
        void snapshot_shouldMapArmorAndItsSkillsByWhatTheEngineDoes() {
            final ItemTemplate actual = items.get(365); // Dark Crystal Breastplate

            assertAll(
                    () -> assertEquals(ItemClass.ARMOR, actual.getType()),
                    () -> assertEquals(ArmorType.HEAVY, actual.getArmorType()),
                    () -> assertEquals(ItemEquipSlot.CHEST, actual.getEquipSlot()),
                    () -> assertEquals("A", actual.getGrade()),
                    () -> assertEquals(171d, actual.getStats().getStats().get("P_DEF")),
                    () -> assertEquals(
                            skill(50221, 1, ItemSkillType.EQUIPPED, "NORMAL", null), skill(actual, 50221, 1)),
                    () -> assertEquals(
                            skill(50261, 1, ItemSkillType.EQUIPPED_ENCHANT, "ON_ENCHANT", 5), skill(actual, 50261, 1)),
                    () -> assertEquals(
                            skill(83216, 1, ItemSkillType.EQUIPPED_BLESSED, "ON_BLESSING", null),
                            skill(actual, 83216, 1)),
                    // Blessed and enchanted to +6 at once: no canonical type holds both.
                    () -> assertEquals(skill(83119, 1, null, "ON_BLESSING", null), skill(actual, 83119, 1)));
        }
    }

    @Nested
    class Etc {

        @Test
        void snapshot_shouldMapEtcItemAndItsUseSkill() {
            final ItemTemplate actual = items.get(1060); // HP Replenishing Potion

            assertAll(
                    () -> assertEquals(ItemClass.ETC, actual.getType()),
                    () -> assertEquals(EtcItemType.POTION, actual.getEtcItemType()),
                    () -> assertEquals("ItemSkills", actual.getUseHandler()),
                    () -> assertEquals("SKILL_REDUCE", actual.getDefaultAction()),
                    () -> assertEquals(10_000, actual.getReuseDelayMs()),
                    () -> assertTrue(actual.getStackable()),
                    () -> assertTrue(actual.getPetUsable()),
                    () -> assertTrue(actual.getRestrictions().getOlympiadRestricted()),
                    () -> assertNull(actual.getNpcSellPrice()),
                    () -> assertNull(actual.getEquipSlot()),
                    () -> assertNull(actual.getStats()),
                    () -> assertEquals(
                            List.of(skill(2031, 1, ItemSkillType.ON_USE, "NORMAL", null)), actual.getSkills()));
        }
    }

    private static ItemSkillRef skill(ItemTemplate item, int id, int level) {
        return item.getSkills().stream()
                .filter(ref -> ref.getId() == id && ref.getLevel() == level)
                .findFirst()
                .orElseThrow(
                        () -> new AssertionError("item " + item.getId() + " has no skill " + id + " lvl " + level));
    }

    private static ItemSkillRef skill(int id, int level, ItemSkillType type, String typeRaw, Integer minEnchantLevel) {
        return ItemSkillRef.builder()
                .id(id)
                .level(level)
                .type(type)
                .typeRaw(typeRaw)
                .minEnchantLevel(minEnchantLevel)
                .build();
    }
}
