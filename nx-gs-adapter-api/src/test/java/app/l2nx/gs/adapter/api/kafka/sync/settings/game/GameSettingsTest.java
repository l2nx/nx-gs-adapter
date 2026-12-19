package app.l2nx.gs.adapter.api.kafka.sync.settings.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.domain.Attribute;
import app.l2nx.gs.adapter.api.domain.item.AttributeStoneType;
import app.l2nx.gs.adapter.api.domain.item.AttributeTarget;
import app.l2nx.gs.adapter.api.domain.item.ItemGrade;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.module.paramnames.ParameterNamesModule;
import java.io.IOException;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class GameSettingsTest {

    private static final Instant NOW = Instant.parse("2026-10-25T12:00:00Z");
    private static final FishingSettings FISHING =
            new FishingSettings(new FishingLimits(true, false, true), new FishingLimits(true, true, false), 10);

    @Test
    void build_shouldRejectNullUpdatedAt() {
        assertThrows(NullPointerException.class, () -> GameSettings.builder().build());
    }

    @Test
    void entityName_shouldBeTheWireName() {
        assertEquals("gamesettings", GameSettings.ENTITY_NAME);
    }

    @Nested
    class Json {

        /** ISO-8601 instants, as the platform's mapper writes them; jackson-datatype-jsr310 is not on this classpath. */
        private ObjectMapper mapper() {
            SimpleModule instants = new SimpleModule()
                    .addSerializer(Instant.class, new JsonSerializer<Instant>() {
                        @Override
                        public void serialize(Instant value, JsonGenerator gen, SerializerProvider serializers)
                                throws IOException {
                            gen.writeString(value.toString());
                        }
                    })
                    .addDeserializer(Instant.class, new JsonDeserializer<Instant>() {
                        @Override
                        public Instant deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
                            return Instant.parse(p.getValueAsString());
                        }
                    });
            return new ObjectMapper().registerModule(new ParameterNamesModule()).registerModule(instants);
        }

        @Test
        void writeValue_shouldWriteEveryOmittedGroupAsNull() throws IOException {
            GameSettings settings = GameSettings.builder().updatedAt(NOW).build();

            JsonNode actual = mapper().readTree(mapper().writeValueAsString(settings));

            for (String group : Arrays.asList("enchant", "attribute", "mail", "privateStore", "fishing")) {
                assertTrue(actual.has(group), group);
                assertTrue(actual.get(group).isNull(), group);
            }
            assertEquals("2026-10-25T12:00:00Z", actual.get("updatedAt").asText());
        }

        @Test
        void writeValue_shouldWriteFishingRulesOfBothSides() throws IOException {
            GameSettings settings =
                    GameSettings.builder().fishing(FISHING).updatedAt(NOW).build();

            JsonNode actual = mapper().readTree(mapper().writeValueAsString(settings));

            JsonNode expected = mapper().readTree(
                            "{\"game\":{\"accountLimit\":true,\"hwidLimit\":false,\"ipLimit\":true},"
                                    + "\"app\":{\"accountLimit\":true,\"hwidLimit\":true,\"ipLimit\":false},"
                                    + "\"gameReleaseDelaySeconds\":10}");
            assertEquals(expected, actual.get("fishing"));
        }

        @Test
        void readValue_shouldRoundTripEveryGroup() throws IOException {
            AttributeSettings attribute = AttributeSettings.builder()
                    .maxWeaponAttributes(1)
                    .maxArmorAttributes(3)
                    .oppositePairs(
                            Collections.singletonList(new AttributeOppositePair(Attribute.FIRE, Attribute.WATER)))
                    .chances(Arrays.asList(
                            new AttributeChance(null, AttributeStoneType.STONE, null, 50.0),
                            new AttributeChance(ItemGrade.S, AttributeStoneType.CRYSTAL, AttributeTarget.ARMOR, 30.0)))
                    .limits(Collections.singletonList(
                            new AttributeLimit(ItemGrade.C, AttributeStoneType.STONE, AttributeTarget.WEAPON, 150)))
                    .build();
            GameSettings expected = GameSettings.builder()
                    .enchant(new EnchantSettings(16, null, 12))
                    .attribute(attribute)
                    .mail(new MailSettings(100L, 10L, 128, null, 8))
                    .privateStore(new PrivateStoreSettings(57, 1000L, 24))
                    .fishing(FISHING)
                    .updatedAt(NOW)
                    .build();
            GameSettings withoutGroups = GameSettings.builder().updatedAt(NOW).build();

            GameSettings actual = mapper().readValue(mapper().writeValueAsString(expected), GameSettings.class);

            assertEquals(expected, actual);
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(new EnchantSettings(16, null, 12), actual.getEnchant());
            assertEquals(attribute, actual.getAttribute());
            assertEquals(new MailSettings(100L, 10L, 128, null, 8), actual.getMail());
            assertEquals(new PrivateStoreSettings(57, 1000L, 24), actual.getPrivateStore());
            assertEquals(FISHING, actual.getFishing());
            assertEquals(NOW, actual.getUpdatedAt());
            assertNotEquals(expected, expected.toBuilder().mail(null).build());
            assertNotEquals(expected, expected.toBuilder().fishing(null).build());
            assertEquals(
                    withoutGroups, mapper().readValue(mapper().writeValueAsString(withoutGroups), GameSettings.class));
            assertEquals(1, attribute.getMaxWeaponAttributes());
            assertEquals(3, attribute.getMaxArmorAttributes());
            assertEquals(16, actual.getEnchant().getMaxWeapon());
            assertNull(actual.getEnchant().getMaxArmor());
            assertEquals(12, actual.getEnchant().getMaxJewelry());
            assertEquals(Attribute.FIRE, attribute.getOppositePairs().get(0).getAttribute());
            assertEquals(Attribute.WATER, attribute.getOppositePairs().get(0).getOpposite());
            assertNull(attribute.getChances().get(0).getGrade());
            assertEquals(AttributeStoneType.STONE, attribute.getChances().get(0).getType());
            assertNull(attribute.getChances().get(0).getTarget());
            assertEquals(50.0, attribute.getChances().get(0).getChancePercent());
            assertEquals(ItemGrade.S, attribute.getChances().get(1).getGrade());
            assertEquals(AttributeTarget.ARMOR, attribute.getChances().get(1).getTarget());
            assertEquals(ItemGrade.C, attribute.getLimits().get(0).getGrade());
            assertEquals(AttributeStoneType.STONE, attribute.getLimits().get(0).getType());
            assertEquals(AttributeTarget.WEAPON, attribute.getLimits().get(0).getTarget());
            assertEquals(150, attribute.getLimits().get(0).getMaxPower());
            assertEquals(100, actual.getMail().getFeeAdena());
            assertEquals(10, actual.getMail().getFeeAdenaPerAttachment());
            assertEquals(57, actual.getPrivateStore().getOfflineFeeItemTemplateId());
            assertEquals(1000L, actual.getPrivateStore().getOfflineFeeItemTemplateCount());
            assertEquals(24, actual.getPrivateStore().getOfflineFeePeriodHours());
            assertEquals(10, FISHING.getGameReleaseDelaySeconds());
            assertEquals(new FishingLimits(true, true, false), FISHING.getApp());
            FishingLimits game = FISHING.getGame();
            assertTrue(game.isAccountLimit());
            assertFalse(game.isHwidLimit());
            assertTrue(game.isIpLimit());
        }
    }
}
