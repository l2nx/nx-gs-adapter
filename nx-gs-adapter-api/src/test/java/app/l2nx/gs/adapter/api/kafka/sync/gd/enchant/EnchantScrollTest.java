package app.l2nx.gs.adapter.api.kafka.sync.gd.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import app.l2nx.gs.adapter.api.domain.item.EnchantFailureOutcome;
import app.l2nx.gs.adapter.api.domain.item.EnchantScrollType;
import app.l2nx.gs.adapter.api.domain.item.EtcItemType;
import app.l2nx.gs.adapter.api.domain.item.ItemGrade;
import app.l2nx.gs.adapter.api.domain.item.ItemType;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.module.paramnames.ParameterNamesModule;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

class EnchantScrollTest {

    private static EnchantScroll fullyPopulated() {
        return EnchantScroll.builder()
                .itemTemplateId(6577)
                .targetItemType(ItemType.WEAPON)
                .type(EnchantScrollType.SAFE)
                .failureOutcome(EnchantFailureOutcome.DECREASE)
                .decreaseSteps(1)
                .targetGrade(ItemGrade.S)
                .minEnchantLevel(3)
                .maxEnchantLevel(15)
                .stepMin(1)
                .stepMax(2)
                .targetItemTemplateIds(Arrays.asList(6364, 6365))
                .build();
    }

    private static EnchantScroll.Builder scroll() {
        return EnchantScroll.builder()
                .itemTemplateId(959)
                .targetItemType(ItemType.ARMOR)
                .type(EnchantScrollType.REGULAR)
                .failureOutcome(EnchantFailureOutcome.DESTROY)
                .targetGrade(ItemGrade.NONE)
                .stepMin(1)
                .stepMax(1);
    }

    private static ObjectMapper mapper() {
        return new ObjectMapper().registerModule(new ParameterNamesModule());
    }

    static Stream<Arguments> invalidScrolls() {
        return Stream.of(
                Arguments.of("itemTemplateId 0", scroll().itemTemplateId(0)),
                Arguments.of("no targetItemType", scroll().targetItemType(null)),
                Arguments.of("ETC targetItemType", scroll().targetItemType(ItemType.ETC)),
                Arguments.of("no type", scroll().type(null)),
                Arguments.of("no failureOutcome", scroll().failureOutcome(null)),
                Arguments.of("decreaseSteps without DECREASE", scroll().decreaseSteps(1)),
                Arguments.of("DECREASE without decreaseSteps", scroll().failureOutcome(EnchantFailureOutcome.DECREASE)),
                Arguments.of(
                        "decreaseSteps 0",
                        scroll().failureOutcome(EnchantFailureOutcome.DECREASE).decreaseSteps(0)),
                Arguments.of("no targetGrade", scroll().targetGrade(null)),
                Arguments.of("negative minEnchantLevel", scroll().minEnchantLevel(-1)),
                Arguments.of(
                        "maxEnchantLevel below min", scroll().minEnchantLevel(4).maxEnchantLevel(3)),
                Arguments.of("stepMin 0", scroll().stepMin(0).stepMax(1)),
                Arguments.of("stepMax below stepMin", scroll().stepMin(2).stepMax(1)),
                Arguments.of("no targetItemTemplateIds", scroll().targetItemTemplateIds(null)),
                Arguments.of("target id 0", scroll().targetItemTemplateIds(Collections.singletonList(0))),
                Arguments.of("null target id", scroll().targetItemTemplateIds(Arrays.asList(1, null))),
                Arguments.of("repeated target id", scroll().targetItemTemplateIds(Arrays.asList(1, 1))));
    }

    @Nested
    class Json {

        @Test
        void toJson_shouldCarryTheContractFieldNames() {
            JsonObject actual = new Gson().toJsonTree(fullyPopulated()).getAsJsonObject();

            assertEquals(6577, actual.get("itemTemplateId").getAsInt());
            assertEquals("WEAPON", actual.get("targetItemType").getAsString());
            assertEquals("SAFE", actual.get("type").getAsString());
            assertEquals("DECREASE", actual.get("failureOutcome").getAsString());
            assertEquals(1, actual.get("decreaseSteps").getAsInt());
            assertEquals("S", actual.get("targetGrade").getAsString());
            assertEquals(3, actual.get("minEnchantLevel").getAsInt());
            assertEquals(15, actual.get("maxEnchantLevel").getAsInt());
            assertEquals(1, actual.get("stepMin").getAsInt());
            assertEquals(2, actual.get("stepMax").getAsInt());
            assertEquals(2, actual.getAsJsonArray("targetItemTemplateIds").size());
            assertFalse(actual.has("etcItemType"), "etcItemType is derived, not a wire field");
        }

        @Test
        void readValue_shouldReadAbsentCapAndDecreaseAsNull() throws IOException {
            String json = "{\"itemTemplateId\":959,\"targetItemType\":\"ARMOR\",\"type\":\"REGULAR\","
                    + "\"failureOutcome\":\"DESTROY\",\"targetGrade\":\"NONE\",\"minEnchantLevel\":0,"
                    + "\"stepMin\":1,\"stepMax\":1,\"targetItemTemplateIds\":[]}";

            EnchantScroll actual = mapper().readValue(json, EnchantScroll.class);

            assertNull(actual.getMaxEnchantLevel());
            assertNull(actual.getDecreaseSteps());
        }

        @Test
        void readValue_shouldRejectScroll_whenTargetItemTypeIsEtc() {
            String json = "{\"itemTemplateId\":959,\"targetItemType\":\"ETC\",\"type\":\"REGULAR\","
                    + "\"failureOutcome\":\"DESTROY\",\"targetGrade\":\"NONE\",\"minEnchantLevel\":0,"
                    + "\"stepMin\":1,\"stepMax\":1,\"targetItemTemplateIds\":[]}";

            JsonMappingException actual =
                    assertThrows(JsonMappingException.class, () -> mapper().readValue(json, EnchantScroll.class));

            assertInstanceOf(IllegalArgumentException.class, actual.getCause());
        }
    }

    @Nested
    class Validate {

        @ParameterizedTest(name = "{0}")
        @MethodSource("app.l2nx.gs.adapter.api.kafka.sync.gd.enchant.EnchantScrollTest#invalidScrolls")
        void build_shouldReject_whenScrollBreaksTheContract(String reason, EnchantScroll.Builder builder) {
            assertThrows(IllegalArgumentException.class, builder::build);
        }

        @ParameterizedTest(name = "{0}")
        @EnumSource(
                value = ItemGrade.class,
                names = {"S80", "S84", "R95", "R99", "EVENT"})
        void build_shouldRejectTargetGrade_whenNotAMainGrade(ItemGrade grade) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> scroll().targetGrade(grade).build());
        }

        @ParameterizedTest(name = "{0}")
        @EnumSource(
                value = ItemGrade.class,
                names = {"NONE", "D", "C", "B", "A", "S", "R"})
        void build_shouldAcceptTargetGrade_whenAMainGrade(ItemGrade grade) {
            assertEquals(grade, scroll().targetGrade(grade).build().getTargetGrade());
        }

        @Test
        void build_shouldAcceptMaxEnchantLevel_whenEqualToMin() {
            assertEquals(
                    Integer.valueOf(4),
                    scroll().minEnchantLevel(4).maxEnchantLevel(4).build().getMaxEnchantLevel());
        }

        @Test
        void build_shouldNotFollowTheCallersList() {
            List<Integer> ids = new ArrayList<Integer>(Collections.singletonList(6364));
            EnchantScroll actual = scroll().targetItemTemplateIds(ids).build();

            ids.add(6365);

            assertEquals(Collections.singletonList(6364), actual.getTargetItemTemplateIds());
            assertThrows(
                    UnsupportedOperationException.class,
                    () -> actual.getTargetItemTemplateIds().add(1));
        }
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("app.l2nx.gs.adapter.api.kafka.sync.gd.enchant.EnchantScrollTest#subtypes")
    void etcItemType_shouldNameTheEnchantScrollOfTheTargetType(ItemType targetItemType, EtcItemType expected) {
        assertEquals(expected, scroll().targetItemType(targetItemType).build().etcItemType());
    }

    static Stream<Arguments> subtypes() {
        return Stream.of(
                Arguments.of(ItemType.WEAPON, EtcItemType.ENCHANT_SCROLL_WEAPON),
                Arguments.of(ItemType.ARMOR, EtcItemType.ENCHANT_SCROLL_ARMOR));
    }

    @Test
    void toBuilderAndJackson_shouldRoundTripEveryField() throws IOException {
        EnchantScroll expected = fullyPopulated();

        EnchantScroll actual = expected.toBuilder().build();

        assertEquals(expected, actual);
        assertEquals(expected.hashCode(), actual.hashCode());
        assertEquals(6577, actual.getItemTemplateId());
        assertEquals(ItemType.WEAPON, actual.getTargetItemType());
        assertEquals(EnchantScrollType.SAFE, actual.getType());
        assertEquals(EnchantFailureOutcome.DECREASE, actual.getFailureOutcome());
        assertEquals(Integer.valueOf(1), actual.getDecreaseSteps());
        assertEquals(ItemGrade.S, actual.getTargetGrade());
        assertEquals(3, actual.getMinEnchantLevel());
        assertEquals(Integer.valueOf(15), actual.getMaxEnchantLevel());
        assertEquals(1, actual.getStepMin());
        assertEquals(2, actual.getStepMax());
        assertEquals(Arrays.asList(6364, 6365), actual.getTargetItemTemplateIds());

        assertEquals(expected, mapper().readValue(mapper().writeValueAsString(expected), EnchantScroll.class));
    }
}
