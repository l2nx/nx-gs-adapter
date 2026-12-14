package app.l2nx.gs.adapter.api.kafka.sync.gd.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import app.l2nx.gs.adapter.api.domain.shop.PointsType;
import app.l2nx.gs.adapter.api.domain.shop.ShopIngredient;
import app.l2nx.gs.adapter.api.domain.shop.ShopLimitScope;
import app.l2nx.gs.adapter.api.domain.shop.ShopOpenerType;
import app.l2nx.gs.adapter.api.domain.shop.ShopType;
import app.l2nx.gs.adapter.api.localization.LocalizedText;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.module.paramnames.ParameterNamesModule;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ShopTest {

    private static ShopIngredient.Builder adena() {
        return ShopIngredient.builder().itemTemplateId(57).count(12_000L).consumed(true);
    }

    private static ShopProduct.Builder product() {
        return ShopProduct.builder().itemTemplateId(1_538).count(1L);
    }

    private static ShopEntryLimit.Builder limit() {
        return ShopEntryLimit.builder()
                .scope(ShopLimitScope.CHARACTER)
                .limit(5)
                .resetSchedule("FREQ=DAILY;BYHOUR=6;BYMINUTE=30");
    }

    private static ShopEntry.Builder entry() {
        return ShopEntry.builder()
                .entryId(3L)
                .ingredients(Collections.singletonList(adena().build()))
                .products(Collections.singletonList(product().build()))
                .stockCount(100L)
                .restockDelaySec(86_400)
                .limits(Collections.singletonList(limit().build()));
    }

    private static ShopOpener.Builder npcOpener() {
        return ShopOpener.builder().type(ShopOpenerType.NPC).npcTemplateId(30_001);
    }

    private static Shop.Builder shop() {
        return Shop.builder()
                .type(ShopType.MULTISELL)
                .id(1_001)
                .name(new LocalizedText(Collections.singletonMap("en", "Weapon exchange")))
                .taxed(true)
                .keepEnchantLevel(false)
                .entries(Collections.singletonList(entry().build()))
                .openers(Arrays.asList(
                        npcOpener().build(),
                        ShopOpener.builder()
                                .type(ShopOpenerType.ITEM)
                                .itemTemplateId(9_999)
                                .build(),
                        ShopOpener.builder()
                                .type(ShopOpenerType.COMMUNITY_BOARD)
                                .build()));
    }

    static Stream<Arguments> invalid() {
        return Stream.of(
                invalid(
                        "ingredient with neither item nor points",
                        () -> adena().itemTemplateId(null).build()),
                invalid(
                        "ingredient with item and points",
                        () -> adena().pointsType(PointsType.FAME).build()),
                invalid("ingredient count 0", () -> adena().count(0L).build()),
                invalid(
                        "ingredient itemTemplateId 0",
                        () -> adena().itemTemplateId(0).build()),
                invalid(
                        "product with neither item nor points",
                        () -> product().itemTemplateId(null).build()),
                invalid(
                        "product with item and points",
                        () -> product().pointsType(PointsType.CLAN_REPUTATION).build()),
                invalid("product count 0", () -> product().count(0L).build()),
                invalid(
                        "product itemTemplateId 0",
                        () -> product().itemTemplateId(0).build()),
                invalid("product chance 0", () -> product().chancePercent(0.0).build()),
                invalid(
                        "product chance above 100",
                        () -> product().chancePercent(100.5).build()),
                invalid(
                        "product chance NaN",
                        () -> product().chancePercent(Double.NaN).build()),
                invalid(
                        "ingredient enchantLevel negative",
                        () -> adena().enchantLevel(-1).build()),
                invalid(
                        "product enchantLevel negative",
                        () -> product().enchantLevel(-1).build()),
                invalid("limit without scope", () -> limit().scope(null).build()),
                invalid("limit 0", () -> limit().limit(0).build()),
                invalid(
                        "entry without ingredients",
                        () -> entry().ingredients(Collections.<ShopIngredient>emptyList())
                                .build()),
                invalid(
                        "entry with null ingredients",
                        () -> entry().ingredients(null).build()),
                invalid(
                        "entry with a null ingredient",
                        () -> entry().ingredients(Collections.<ShopIngredient>singletonList(null))
                                .build()),
                invalid(
                        "entry without products",
                        () -> entry().products(Collections.<ShopProduct>emptyList())
                                .build()),
                invalid("entry with null limits", () -> entry().limits(null).build()),
                invalid("entry entryId negative", () -> entry().entryId(-1L).build()),
                invalid(
                        "entry stockCount negative",
                        () -> entry().stockCount(-1L).build()),
                invalid(
                        "entry restockDelaySec 0",
                        () -> entry().restockDelaySec(0).build()),
                invalid(
                        "entry restock without stock",
                        () -> entry().stockCount(null).build()),
                invalid(
                        "entry with two limits of one scope",
                        () -> entry().limits(Arrays.asList(
                                        limit().build(), limit().limit(9).build()))
                                .build()),
                invalid("opener without type", () -> npcOpener().type(null).build()),
                invalid(
                        "NPC opener without npcTemplateId",
                        () -> npcOpener().npcTemplateId(null).build()),
                invalid(
                        "NPC opener with itemTemplateId",
                        () -> npcOpener().itemTemplateId(9_999).build()),
                invalid(
                        "NPC opener npcTemplateId 0",
                        () -> npcOpener().npcTemplateId(0).build()),
                invalid(
                        "ITEM opener without itemTemplateId",
                        () -> ShopOpener.builder().type(ShopOpenerType.ITEM).build()),
                invalid(
                        "ITEM opener with npcTemplateId",
                        () -> ShopOpener.builder()
                                .type(ShopOpenerType.ITEM)
                                .itemTemplateId(9_999)
                                .npcTemplateId(30_001)
                                .build()),
                invalid(
                        "CLIENT_MENU opener with npcTemplateId",
                        () -> ShopOpener.builder()
                                .type(ShopOpenerType.CLIENT_MENU)
                                .npcTemplateId(30_001)
                                .build()),
                invalid(
                        "COMMUNITY_BOARD opener with itemTemplateId",
                        () -> ShopOpener.builder()
                                .type(ShopOpenerType.COMMUNITY_BOARD)
                                .itemTemplateId(9_999)
                                .build()),
                invalid("shop without type", () -> shop().type(null).build()),
                invalid("shop id 0", () -> shop().id(0).build()),
                invalid("shop with null entries", () -> shop().entries(null).build()),
                invalid("shop with null openers", () -> shop().openers(null).build()),
                invalid(
                        "shop repeating an entryId",
                        () -> shop().entries(Arrays.asList(entry().build(), entry().build()))
                                .build()));
    }

    private static Arguments invalid(String name, Executable build) {
        return Arguments.of(name, build);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalid")
    void build_shouldReject_whenAContractRuleIsBroken(String name, Executable build) {
        assertThrows(IllegalArgumentException.class, build);
    }

    @Nested
    class Accept {

        @Test
        void build_shouldAcceptPointsAndAnEmptyShop() {
            ShopIngredient points = ShopIngredient.builder()
                    .pointsType(PointsType.PC_CAFE_POINTS)
                    .count(300L)
                    .consumed(true)
                    .build();
            ShopProduct rolled = product().chancePercent(100.0).build();
            Shop empty = shop().entries(Collections.<ShopEntry>emptyList())
                    .openers(Collections.<ShopOpener>emptyList())
                    .name(null)
                    .build();

            assertNull(points.getItemTemplateId());
            assertEquals(Double.valueOf(100.0), rolled.getChancePercent());
            assertEquals(Collections.emptyList(), empty.getEntries());
        }

        @Test
        void build_shouldAcceptEntryIdZeroAndAnEmptyStock() {
            ShopEntry actual = entry().entryId(0L).stockCount(0L).build();

            assertEquals(0L, actual.getEntryId());
            assertEquals(Long.valueOf(0L), actual.getStockCount());
        }

        @Test
        void build_shouldReadABlankResetScheduleAsUnknown() {
            assertNull(limit().resetSchedule(" ").build().getResetSchedule());
        }

        @Test
        void lists_shouldBeUnmodifiable() {
            List<ShopEntry> entries = shop().build().getEntries();

            assertThrows(UnsupportedOperationException.class, () -> entries.add(entry().build()));
        }
    }

    @Nested
    class Json {

        @Test
        void toJson_shouldCarryTheContractFieldNames() {
            JsonObject actual = new Gson().toJsonTree(shop().build()).getAsJsonObject();

            assertEquals("MULTISELL", actual.get("type").getAsString());
            assertEquals(1_001, actual.get("id").getAsInt());
            JsonObject entry = actual.getAsJsonArray("entries").get(0).getAsJsonObject();
            assertEquals(3L, entry.get("entryId").getAsLong());
            assertEquals(86_400, entry.get("restockDelaySec").getAsInt());
            assertEquals(
                    57,
                    entry.getAsJsonArray("ingredients")
                            .get(0)
                            .getAsJsonObject()
                            .get("itemTemplateId")
                            .getAsInt());
            assertEquals(
                    "CHARACTER",
                    entry.getAsJsonArray("limits")
                            .get(0)
                            .getAsJsonObject()
                            .get("scope")
                            .getAsString());
            assertEquals(
                    "NPC",
                    actual.getAsJsonArray("openers")
                            .get(0)
                            .getAsJsonObject()
                            .get("type")
                            .getAsString());
        }

        @Test
        void toBuilderAndJackson_shouldRoundTripEveryField() throws IOException {
            ObjectMapper mapper = new ObjectMapper().registerModule(new ParameterNamesModule());
            Shop expected = shop().name(null).build();

            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected, mapper.readValue(new Gson().toJson(expected), Shop.class));
        }
    }

    @Test
    void vocabularies_shouldMatchTheContractedSets() {
        assertEquals(Arrays.asList("MULTISELL", "BUY_LIST", "LIMIT_SHOP"), names(ShopType.values()));
        assertEquals(Arrays.asList("NPC", "COMMUNITY_BOARD", "ITEM", "CLIENT_MENU"), names(ShopOpenerType.values()));
        assertEquals(Arrays.asList("CHARACTER", "CLAN", "ACCOUNT"), names(ShopLimitScope.values()));
        assertEquals(Arrays.asList("PC_CAFE_POINTS", "CLAN_REPUTATION", "FAME"), names(PointsType.values()));
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(Shop.class).verify();
        EqualsVerifier.forClass(ShopEntry.class).verify();
        EqualsVerifier.forClass(ShopProduct.class).verify();
        EqualsVerifier.forClass(ShopEntryLimit.class).verify();
        EqualsVerifier.forClass(ShopOpener.class).verify();
        EqualsVerifier.forClass(ShopIngredient.class).verify();
    }

    private static List<String> names(Enum<?>[] values) {
        String[] names = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            names[i] = values[i].name();
        }
        return Arrays.asList(names);
    }
}
