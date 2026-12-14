package app.l2nx.gs.adapter.api.kafka.commands.item.attribute;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.domain.Attribute;
import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.domain.item.ItemLocation;
import app.l2nx.gs.adapter.api.domain.item.ReceivedItem;
import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import app.l2nx.gs.adapter.api.kafka.commands.item.attribute.model.AttributeEnchantStopReason;
import app.l2nx.gs.adapter.api.kafka.commands.item.attribute.model.EnchantItemAttributeRefusalReason;
import app.l2nx.gs.adapter.api.kafka.sync.db.item.ItemDbDto;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class EnchantItemAttributeCommandTest {

    private static final Instant DEADLINE = Instant.parse("2026-12-12T12:00:30Z");
    private static final Instant OBSERVED_AT = Instant.parse("2026-12-12T12:00:01Z");
    private static final UUID KEY = UUID.fromString("0b6f4a8e-2c1d-5e3f-8a90-1d2e3f4a5b6c");
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    Instant.class, (JsonSerializer<Instant>) (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(
                    Instant.class, (JsonDeserializer<Instant>) (json, type, ctx) -> Instant.parse(json.getAsString()))
            .create();

    private static EnchantItemAttributeCommand.Builder command() {
        return EnchantItemAttributeCommand.builder()
                .characterId(268_481_234L)
                .itemId(268_512_001L)
                .itemTemplateId(81L)
                .stoneItemId(268_512_090L)
                .stoneItemTemplateId(9_546L)
                .count(10)
                .ownerVerified(true)
                .deadline(DEADLINE)
                .idempotencyKey(KEY)
                .initiator(TestInitiators.USER);
    }

    private static EnchantItemAttributeResult.Builder result() {
        Map<Attribute, Integer> attributes = new EnumMap<Attribute, Integer>(Attribute.class);
        attributes.put(Attribute.FIRE, 175);
        return EnchantItemAttributeResult.builder()
                .attribute(Attribute.FIRE)
                .previousPower(150)
                .power(175)
                .successCount(5)
                .failCount(2)
                .stopReason(AttributeEnchantStopReason.LIMIT_REACHED)
                .received(Collections.<ReceivedItem>emptyList())
                .items(Collections.singletonList(ItemDbDto.builder()
                        .id(268_512_001L)
                        .itemTemplateId(81L)
                        .ownerId(268_481_234L)
                        .count(1L)
                        .location(ItemLocation.INVENTORY)
                        .attributes(attributes)
                        .build()))
                .deletedItemIds(Collections.singletonList(268_512_090L))
                .observedAt(OBSERVED_AT)
                .appFee(Fee.of(57, 350_000L));
    }

    static Stream<Arguments> invalid() {
        return Stream.of(
                invalid(
                        "characterId 0",
                        IllegalArgumentException.class,
                        () -> command().characterId(0).build()),
                invalid(
                        "itemId 0",
                        IllegalArgumentException.class,
                        () -> command().itemId(0).build()),
                invalid(
                        "itemTemplateId negative",
                        IllegalArgumentException.class,
                        () -> command().itemTemplateId(-1).build()),
                invalid(
                        "stoneItemId 0",
                        IllegalArgumentException.class,
                        () -> command().stoneItemId(0).build()),
                invalid(
                        "stoneItemTemplateId 0",
                        IllegalArgumentException.class,
                        () -> command().stoneItemTemplateId(0).build()),
                invalid(
                        "count 0",
                        IllegalArgumentException.class,
                        () -> command().count(0).build()),
                invalid(
                        "item named as the stone",
                        IllegalArgumentException.class,
                        () -> command().stoneItemId(268_512_001L).build()),
                invalid(
                        "null deadline",
                        NullPointerException.class,
                        () -> command().deadline(null).build()),
                invalid(
                        "null idempotencyKey",
                        NullPointerException.class,
                        () -> command().idempotencyKey(null).build()),
                invalid(
                        "null initiator",
                        NullPointerException.class,
                        () -> command().initiator(null).build()),
                invalid(
                        "null attribute",
                        NullPointerException.class,
                        () -> result().attribute(null).build()),
                invalid(
                        "negative previousPower",
                        IllegalArgumentException.class,
                        () -> result().previousPower(-1).build()),
                invalid(
                        "power below previousPower",
                        IllegalArgumentException.class,
                        () -> result().power(149).build()),
                invalid(
                        "negative successCount",
                        IllegalArgumentException.class,
                        () -> result().successCount(-1).build()),
                invalid(
                        "negative failCount",
                        IllegalArgumentException.class,
                        () -> result().failCount(-1).build()),
                invalid(
                        "no attempt",
                        IllegalArgumentException.class,
                        () -> result().power(150).successCount(0).failCount(0).build()),
                invalid(
                        "null stopReason",
                        NullPointerException.class,
                        () -> result().stopReason(null).build()),
                invalid(
                        "null received",
                        NullPointerException.class,
                        () -> result().received(null).build()),
                invalid(
                        "null items",
                        NullPointerException.class,
                        () -> result().items(null).build()),
                invalid(
                        "null deletedItemIds",
                        NullPointerException.class,
                        () -> result().deletedItemIds(null).build()),
                invalid(
                        "null element in deletedItemIds",
                        NullPointerException.class,
                        () -> result().deletedItemIds(Arrays.asList(1L, null)).build()),
                invalid(
                        "null observedAt",
                        NullPointerException.class,
                        () -> result().observedAt(null).build()));
    }

    private static Arguments invalid(String name, Class<? extends Exception> expected, Executable build) {
        return Arguments.of(name, expected, build);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalid")
    void build_shouldReject_whenAContractRuleIsBroken(
            String name, Class<? extends Exception> expected, Executable build) {
        assertThrows(expected, build);
    }

    @Nested
    class Command {

        @Test
        void gson_shouldRoundtripAllFields() {
            EnchantItemAttributeCommand expected = command().build();

            assertEquals(268_481_234L, expected.getCharacterId());
            assertEquals(268_512_001L, expected.getItemId());
            assertEquals(81L, expected.getItemTemplateId());
            assertEquals(268_512_090L, expected.getStoneItemId());
            assertEquals(9_546L, expected.getStoneItemTemplateId());
            assertEquals(10, expected.getCount());
            assertTrue(expected.isOwnerVerified());
            assertEquals(DEADLINE, expected.getDeadline());
            assertEquals(KEY, expected.getIdempotencyKey());
            assertEquals(TestInitiators.USER, expected.getInitiator());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), EnchantItemAttributeCommand.class));
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(EnchantItemAttributeCommand.class).verify();
        }
    }

    @Nested
    class Result {

        @Test
        void gson_shouldRoundtripAllFields() {
            EnchantItemAttributeResult expected = result().build();

            assertEquals(Attribute.FIRE, expected.getAttribute());
            assertEquals(150, expected.getPreviousPower());
            assertEquals(175, expected.getPower());
            assertEquals(5, expected.getSuccessCount());
            assertEquals(2, expected.getFailCount());
            assertEquals(AttributeEnchantStopReason.LIMIT_REACHED, expected.getStopReason());
            assertEquals(Collections.emptyList(), expected.getReceived());
            assertEquals(
                    Integer.valueOf(175),
                    expected.getItems().get(0).getAttributes().get(Attribute.FIRE));
            assertEquals(Collections.singletonList(268_512_090L), expected.getDeletedItemIds());
            assertEquals(OBSERVED_AT, expected.getObservedAt());
            assertEquals(Fee.of(57, 350_000L), expected.getAppFee());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), EnchantItemAttributeResult.class));
        }

        @Test
        void build_shouldAccept_whenEveryAttemptFailed() {
            EnchantItemAttributeResult actual = result().power(150)
                    .successCount(0)
                    .failCount(3)
                    .stopReason(AttributeEnchantStopReason.STONES_EXHAUSTED)
                    .build();

            assertEquals(actual.getPreviousPower(), actual.getPower());
            assertEquals(3, actual.getFailCount());
        }

        @Test
        void lists_shouldBeUnmodifiable() {
            List<Long> deleted = result().build().getDeletedItemIds();

            assertThrows(UnsupportedOperationException.class, () -> deleted.add(1L));
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(EnchantItemAttributeResult.class).verify();
        }
    }

    @Nested
    class Vocabulary {

        @Test
        void refusalReasons_shouldMatchTheContractedSet() {
            Set<String> expected = new HashSet<String>(Arrays.asList(
                    "ITEM_NOT_FOUND",
                    "MATERIAL_NOT_FOUND",
                    "STONE_NOT_APPLICABLE",
                    "CHARACTER_ONLINE",
                    "NO_HEADLESS_SESSION",
                    "STORE_OR_TRADE_OPEN",
                    "ACTIONS_DISABLED",
                    "ITEM_LOCKED",
                    "INSUFFICIENT_FEE",
                    "FEATURE_DISABLED",
                    "CHARACTER_BANNED",
                    "CHARACTER_JAILED",
                    "CHARACTER_BUSY",
                    "OUTCOME_UNKNOWN"));
            Set<String> actual = new HashSet<String>();
            for (EnchantItemAttributeRefusalReason reason : EnchantItemAttributeRefusalReason.values()) {
                actual.add(reason.name());
            }

            assertEquals(expected, actual);
        }

        @Test
        void stopReasons_shouldBeTheContractedSetInPrecedenceOrder() {
            String[] actual = new String[AttributeEnchantStopReason.values().length];
            for (int i = 0; i < actual.length; i++) {
                actual[i] = AttributeEnchantStopReason.values()[i].name();
            }

            assertEquals(
                    Arrays.asList("LIMIT_REACHED", "COUNT_DONE", "STONES_EXHAUSTED", "INSUFFICIENT_FEE"),
                    Arrays.asList(actual));
        }

        @Test
        void extensionKeys_shouldBeTheWireNames() {
            assertEquals("reason", EnchantItemAttributeRefusal.REASON);
            assertEquals("appFee", EnchantItemAttributeRefusal.APP_FEE);
        }
    }
}
