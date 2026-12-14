package app.l2nx.gs.adapter.api.kafka.commands.item.enchant;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.domain.fee.Fee;
import app.l2nx.gs.adapter.api.domain.item.EnchantFailureOutcome;
import app.l2nx.gs.adapter.api.domain.item.EnchantScrollType;
import app.l2nx.gs.adapter.api.domain.item.ItemLocation;
import app.l2nx.gs.adapter.api.domain.item.ReceivedItem;
import app.l2nx.gs.adapter.api.kafka.commands.TestInitiators;
import app.l2nx.gs.adapter.api.kafka.commands.item.enchant.model.EnchantItemRefusalReason;
import app.l2nx.gs.adapter.api.kafka.sync.db.item.ItemDbDto;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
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

class EnchantItemCommandTest {

    private static final Instant DEADLINE = Instant.parse("2026-12-10T12:00:30Z");
    private static final Instant OBSERVED_AT = Instant.parse("2026-12-10T12:00:01Z");
    private static final UUID KEY = UUID.fromString("6c1f3a0e-5d0b-5b8e-9a51-0e2f1c4d7a10");
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    Instant.class, (JsonSerializer<Instant>) (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(
                    Instant.class, (JsonDeserializer<Instant>) (json, type, ctx) -> Instant.parse(json.getAsString()))
            .create();

    private static EnchantItemCommand.Builder command() {
        return EnchantItemCommand.builder()
                .characterId(268_481_234L)
                .itemId(268_512_001L)
                .itemTemplateId(81L)
                .expectedEnchantLevel(5)
                .scrollItemId(268_512_090L)
                .scrollItemTemplateId(959L)
                .supportItemId(268_512_095L)
                .supportItemTemplateId(12_362L)
                .ownerVerified(true)
                .deadline(DEADLINE)
                .idempotencyKey(KEY)
                .initiator(TestInitiators.USER);
    }

    private static EnchantItemResult.Builder destroyed() {
        return EnchantItemResult.builder()
                .success(false)
                .failureOutcome(EnchantFailureOutcome.DESTROY)
                .previousEnchantLevel(5)
                .enchantLevel(null)
                .received(Collections.singletonList(new ReceivedItem(1_461L, 1_293L)))
                .items(Collections.singletonList(ItemDbDto.builder()
                        .id(268_512_300L)
                        .itemTemplateId(1_461L)
                        .ownerId(268_481_234L)
                        .count(1_293L)
                        .location(ItemLocation.INVENTORY)
                        .build()))
                .deletedItemIds(Arrays.asList(268_512_001L, 268_512_090L))
                .observedAt(OBSERVED_AT)
                .appFee(Fee.of(57, 50_000L));
    }

    private static EnchantItemResult.Builder succeeded() {
        return destroyed()
                .success(true)
                .failureOutcome(null)
                .enchantLevel(6)
                .received(Collections.<ReceivedItem>emptyList())
                .deletedItemIds(Collections.<Long>emptyList());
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
                        "scrollItemId 0",
                        IllegalArgumentException.class,
                        () -> command().scrollItemId(0).build()),
                invalid(
                        "scrollItemTemplateId 0",
                        IllegalArgumentException.class,
                        () -> command().scrollItemTemplateId(0).build()),
                invalid(
                        "supportItemId 0",
                        IllegalArgumentException.class,
                        () -> command().supportItemId(0L).build()),
                invalid(
                        "supportItemTemplateId 0",
                        IllegalArgumentException.class,
                        () -> command().supportItemTemplateId(0L).build()),
                invalid(
                        "negative expectedEnchantLevel",
                        IllegalArgumentException.class,
                        () -> command().expectedEnchantLevel(-1).build()),
                invalid(
                        "support id without template",
                        IllegalArgumentException.class,
                        () -> command().supportItemTemplateId(null).build()),
                invalid(
                        "support template without id",
                        IllegalArgumentException.class,
                        () -> command().supportItemId(null).build()),
                invalid(
                        "item named as the scroll",
                        IllegalArgumentException.class,
                        () -> command().scrollItemId(268_512_001L).build()),
                invalid(
                        "item named as the support item",
                        IllegalArgumentException.class,
                        () -> command().supportItemId(268_512_001L).build()),
                invalid(
                        "scroll named as the support item",
                        IllegalArgumentException.class,
                        () -> command().supportItemId(268_512_090L).build()),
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
                        "success with a failure outcome",
                        IllegalArgumentException.class,
                        () -> succeeded()
                                .failureOutcome(EnchantFailureOutcome.RETAIN)
                                .build()),
                invalid(
                        "failure without an outcome",
                        IllegalArgumentException.class,
                        () -> destroyed().failureOutcome(null).build()),
                invalid(
                        "destroyed with a level",
                        IllegalArgumentException.class,
                        () -> destroyed().enchantLevel(0).build()),
                invalid(
                        "not destroyed without a level",
                        IllegalArgumentException.class,
                        () -> destroyed()
                                .failureOutcome(EnchantFailureOutcome.RESET)
                                .build()),
                invalid(
                        "success without a level",
                        IllegalArgumentException.class,
                        () -> succeeded().enchantLevel(null).build()),
                invalid(
                        "null received",
                        NullPointerException.class,
                        () -> destroyed().received(null).build()),
                invalid(
                        "null items",
                        NullPointerException.class,
                        () -> destroyed().items(null).build()),
                invalid(
                        "null deletedItemIds",
                        NullPointerException.class,
                        () -> destroyed().deletedItemIds(null).build()),
                invalid(
                        "null element in deletedItemIds",
                        NullPointerException.class,
                        () -> destroyed()
                                .deletedItemIds(Arrays.asList(1L, null))
                                .build()),
                invalid(
                        "null observedAt",
                        NullPointerException.class,
                        () -> destroyed().observedAt(null).build()),
                invalid("received count 0", IllegalArgumentException.class, () -> new ReceivedItem(1_461L, 0L)),
                invalid("received template 0", IllegalArgumentException.class, () -> new ReceivedItem(0L, 1L)));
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
        void build_shouldAccept_whenNoSupportItemIsNamed() {
            EnchantItemCommand actual =
                    command().supportItemId(null).supportItemTemplateId(null).build();

            assertNull(actual.getSupportItemId());
            assertNull(actual.getSupportItemTemplateId());
        }

        @Test
        void gson_shouldRoundtripAllFields() {
            EnchantItemCommand expected = command().build();

            assertEquals(268_481_234L, expected.getCharacterId());
            assertEquals(268_512_001L, expected.getItemId());
            assertEquals(81L, expected.getItemTemplateId());
            assertEquals(5, expected.getExpectedEnchantLevel());
            assertEquals(268_512_090L, expected.getScrollItemId());
            assertEquals(959L, expected.getScrollItemTemplateId());
            assertEquals(Long.valueOf(268_512_095L), expected.getSupportItemId());
            assertEquals(Long.valueOf(12_362L), expected.getSupportItemTemplateId());
            assertTrue(expected.isOwnerVerified());
            assertEquals(DEADLINE, expected.getDeadline());
            assertEquals(KEY, expected.getIdempotencyKey());
            assertEquals(TestInitiators.USER, expected.getInitiator());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), EnchantItemCommand.class));
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(EnchantItemCommand.class).verify();
        }
    }

    @Nested
    class Result {

        @Test
        void gson_shouldRoundtripADestroyedItem() {
            EnchantItemResult expected = destroyed().build();

            assertFalse(expected.isSuccess());
            assertEquals(EnchantFailureOutcome.DESTROY, expected.getFailureOutcome());
            assertEquals(5, expected.getPreviousEnchantLevel());
            assertNull(expected.getEnchantLevel());
            assertEquals(Collections.singletonList(new ReceivedItem(1_461L, 1_293L)), expected.getReceived());
            assertEquals(1_293L, expected.getItems().get(0).getCount());
            assertEquals(Arrays.asList(268_512_001L, 268_512_090L), expected.getDeletedItemIds());
            assertEquals(OBSERVED_AT, expected.getObservedAt());
            assertEquals(Fee.of(57, 50_000L), expected.getAppFee());
            assertEquals(expected, expected.toBuilder().build());
            assertEquals(expected, GSON.fromJson(GSON.toJson(expected), EnchantItemResult.class));
        }

        @Test
        void build_shouldAccept_whenASuccessKeepsTheLevelAtACap() {
            EnchantItemResult actual = succeeded().enchantLevel(5).build();

            assertTrue(actual.isSuccess());
            assertNull(actual.getFailureOutcome());
            assertEquals(Integer.valueOf(5), actual.getEnchantLevel());
        }

        @Test
        void lists_shouldBeUnmodifiable() {
            List<Long> deleted = destroyed().build().getDeletedItemIds();

            assertThrows(UnsupportedOperationException.class, () -> deleted.add(1L));
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(EnchantItemResult.class).verify();
            EqualsVerifier.forClass(ReceivedItem.class).verify();
        }
    }

    @Nested
    class Refusal {

        @Test
        void reasons_shouldMatchTheContractedSet() {
            Set<String> expected = new HashSet<String>(Arrays.asList(
                    "ITEM_NOT_FOUND",
                    "MATERIAL_NOT_FOUND",
                    "ITEM_CHANGED",
                    "SCROLL_NOT_APPLICABLE",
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
            for (EnchantItemRefusalReason reason : EnchantItemRefusalReason.values()) {
                actual.add(reason.name());
            }

            assertEquals(expected, actual);
        }

        @Test
        void outcomesAndScrollTypes_shouldMatchTheContractedSets() {
            assertEquals(
                    Arrays.asList("DESTROY", "RESET", "DECREASE", "RETAIN"), names(EnchantFailureOutcome.values()));
            assertEquals(Arrays.asList("REGULAR", "BLESSED", "SAFE", "CURSED"), names(EnchantScrollType.values()));
        }

        @Test
        void extensionKeys_shouldBeTheWireNames() {
            assertEquals("reason", EnchantItemRefusal.REASON);
            assertEquals("appFee", EnchantItemRefusal.APP_FEE);
        }

        private List<String> names(Enum<?>[] values) {
            String[] names = new String[values.length];
            for (int i = 0; i < values.length; i++) {
                names[i] = values[i].name();
            }
            return Arrays.asList(names);
        }
    }
}
