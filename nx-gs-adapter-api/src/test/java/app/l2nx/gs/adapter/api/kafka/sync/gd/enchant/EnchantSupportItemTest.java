package app.l2nx.gs.adapter.api.kafka.sync.gd.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import app.l2nx.gs.adapter.api.domain.item.EtcItemType;
import app.l2nx.gs.adapter.api.domain.item.ItemGrade;
import app.l2nx.gs.adapter.api.domain.item.ItemType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.module.paramnames.ParameterNamesModule;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class EnchantSupportItemTest {

    private static EnchantSupportItem fullyPopulated() {
        return EnchantSupportItem.builder()
                .itemTemplateId(12362)
                .targetItemType(ItemType.ARMOR)
                .targetGrade(ItemGrade.A)
                .minEnchantLevel(3)
                .maxEnchantLevel(9)
                .baseChanceBonusPercent(10.0)
                .targetItemTemplateIds(Arrays.asList(6383, 6384))
                .build();
    }

    private static EnchantSupportItem.Builder supportItem() {
        return EnchantSupportItem.builder()
                .itemTemplateId(12362)
                .targetItemType(ItemType.WEAPON)
                .targetGrade(ItemGrade.NONE)
                .baseChanceBonusPercent(5.0);
    }

    private static ObjectMapper mapper() {
        return new ObjectMapper().registerModule(new ParameterNamesModule());
    }

    static Stream<Arguments> invalidSupportItems() {
        return Stream.of(
                Arguments.of("itemTemplateId 0", supportItem().itemTemplateId(0)),
                Arguments.of("no targetItemType", supportItem().targetItemType(null)),
                Arguments.of("ETC targetItemType", supportItem().targetItemType(ItemType.ETC)),
                Arguments.of("no targetGrade", supportItem().targetGrade(null)),
                Arguments.of("S80 targetGrade", supportItem().targetGrade(ItemGrade.S80)),
                Arguments.of("negative minEnchantLevel", supportItem().minEnchantLevel(-1)),
                Arguments.of(
                        "maxEnchantLevel below min",
                        supportItem().minEnchantLevel(4).maxEnchantLevel(3)),
                Arguments.of("no targetItemTemplateIds", supportItem().targetItemTemplateIds(null)),
                Arguments.of("target id 0", supportItem().targetItemTemplateIds(Collections.singletonList(0))),
                Arguments.of("repeated target id", supportItem().targetItemTemplateIds(Arrays.asList(7, 7))));
    }

    @Nested
    class Json {

        @Test
        void toJson_shouldCarryTheContractFieldNames() {
            JsonObject actual = new Gson().toJsonTree(fullyPopulated()).getAsJsonObject();

            assertEquals(12362, actual.get("itemTemplateId").getAsInt());
            assertEquals("ARMOR", actual.get("targetItemType").getAsString());
            assertEquals("A", actual.get("targetGrade").getAsString());
            assertEquals(3, actual.get("minEnchantLevel").getAsInt());
            assertEquals(9, actual.get("maxEnchantLevel").getAsInt());
            assertEquals(10.0, actual.get("baseChanceBonusPercent").getAsDouble());
            assertEquals(2, actual.getAsJsonArray("targetItemTemplateIds").size());
            assertFalse(actual.has("etcItemType"), "etcItemType is derived, not a wire field");
        }

        @Test
        void readValue_shouldReadAbsentCapAsNull() throws IOException {
            String json = "{\"itemTemplateId\":12362,\"targetItemType\":\"WEAPON\",\"targetGrade\":\"NONE\","
                    + "\"minEnchantLevel\":0,\"baseChanceBonusPercent\":5.0,\"targetItemTemplateIds\":[]}";

            EnchantSupportItem actual = mapper().readValue(json, EnchantSupportItem.class);

            assertNull(actual.getMaxEnchantLevel());
        }
    }

    @Nested
    class Validate {

        @ParameterizedTest(name = "{0}")
        @MethodSource("app.l2nx.gs.adapter.api.kafka.sync.gd.enchant.EnchantSupportItemTest#invalidSupportItems")
        void build_shouldReject_whenSupportItemBreaksTheContract(String reason, EnchantSupportItem.Builder builder) {
            assertThrows(IllegalArgumentException.class, builder::build);
        }

        @ParameterizedTest(name = "bonus {0}")
        @ValueSource(doubles = {0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY})
        void build_shouldRejectBaseChanceBonus_whenNotPositiveOrNotFinite(double baseChanceBonusPercent) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> supportItem()
                            .baseChanceBonusPercent(baseChanceBonusPercent)
                            .build());
        }

        @ParameterizedTest(name = "{0}")
        @EnumSource(
                value = ItemGrade.class,
                names = {"NONE", "D", "C", "B", "A", "S", "R"})
        void build_shouldAcceptTargetGrade_whenAMainGrade(ItemGrade grade) {
            assertEquals(grade, supportItem().targetGrade(grade).build().getTargetGrade());
        }
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("app.l2nx.gs.adapter.api.kafka.sync.gd.enchant.EnchantSupportItemTest#subtypes")
    void etcItemType_shouldNameTheEnchantSupportItemOfTheTargetType(ItemType targetItemType, EtcItemType expected) {
        assertEquals(
                expected, supportItem().targetItemType(targetItemType).build().etcItemType());
    }

    static Stream<Arguments> subtypes() {
        return Stream.of(
                Arguments.of(ItemType.WEAPON, EtcItemType.ENCHANT_SUPPORT_ITEM_WEAPON),
                Arguments.of(ItemType.ARMOR, EtcItemType.ENCHANT_SUPPORT_ITEM_ARMOR));
    }

    @Test
    void toBuilderAndJackson_shouldRoundTripEveryField() throws IOException {
        EnchantSupportItem expected = fullyPopulated();

        EnchantSupportItem actual = expected.toBuilder().build();

        assertEquals(expected, actual);
        assertEquals(expected.hashCode(), actual.hashCode());
        assertEquals(12362, actual.getItemTemplateId());
        assertEquals(ItemType.ARMOR, actual.getTargetItemType());
        assertEquals(ItemGrade.A, actual.getTargetGrade());
        assertEquals(3, actual.getMinEnchantLevel());
        assertEquals(Integer.valueOf(9), actual.getMaxEnchantLevel());
        assertEquals(10.0, actual.getBaseChanceBonusPercent());
        assertEquals(Arrays.asList(6383, 6384), actual.getTargetItemTemplateIds());

        assertEquals(expected, mapper().readValue(mapper().writeValueAsString(expected), EnchantSupportItem.class));
    }
}
