package app.l2nx.gs.adapter.api.kafka.sync.settings.app;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.kafka.sync.settings.SettingsSyncEvent;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import com.google.gson.reflect.TypeToken;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import nl.jqno.equalsverifier.Warning;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class AppSettingsTest {

    private static final Instant NOW = Instant.parse("2026-11-15T12:29:53.609Z");
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    Instant.class, (JsonSerializer<Instant>) (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(
                    Instant.class, (JsonDeserializer<Instant>) (json, type, ctx) -> Instant.parse(json.getAsString()))
            .create();

    private static final List<Long> ADENA = Collections.singletonList(57L);

    private static FishingSessionSettings.Builder fishing() {
        return FishingSessionSettings.builder()
                .enabled(true)
                .startCooldownMinutes(15)
                .minDurationMs(1_800_000L)
                .maxDurationMs(86_400_000L);
    }

    private static AppSessionSettings.Builder appSession() {
        return AppSessionSettings.builder()
                .recentlyLeftGameMinutes(2)
                .returnThresholdMinutes(30)
                .restartWindowMinutes(15)
                .fishing(fishing().build())
                .trade(new TradeSessionSettings(true, 5));
    }

    private static FeeSettings.Builder fee() {
        return FeeSettings.builder().enabled(true).itemTemplateId(57L).itemTemplateCount(50_000L);
    }

    private static FeeSettings noFee() {
        return FeeSettings.builder().enabled(false).build();
    }

    private static AppSettings.Builder valid() {
        return AppSettings.builder()
                .appSession(appSession().build())
                .character(new CharacterSettings(
                        new ReviveSettings(true),
                        new ClassChangeSettings(false),
                        new ItemEnchantSettings(true, fee().build()),
                        new ItemAttributeSettings(true, noFee()),
                        new ItemAugmentationSettings(
                                true, fee().itemTemplateCount(10_000L).build()),
                        new ShopSettings(
                                true, true, Arrays.asList(30_047L, 30_081L), new PercentFeeSettings(true, 2.5, ADENA))))
                .chat(new ChatSettings(
                        true, Arrays.asList("WHISPER", "PARTY", "CLAN", "ALLIANCE"), Arrays.asList("WHISPER", "CLAN")))
                .mail(new AppMailSettings(fee().build(), noFee()))
                .updatedAt(NOW);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidSettings")
    void build_shouldReject_whenSettingIsInvalid(String name, Class<? extends Exception> expected, Executable build) {
        assertThrows(expected, build);
    }

    static Stream<Arguments> invalidSettings() {
        return Stream.of(
                invalid(
                        "negative recentlyLeftGameMinutes",
                        IllegalArgumentException.class,
                        () -> appSession().recentlyLeftGameMinutes(-1).build()),
                invalid(
                        "negative returnThresholdMinutes",
                        IllegalArgumentException.class,
                        () -> appSession().returnThresholdMinutes(-1).build()),
                invalid(
                        "negative restartWindowMinutes",
                        IllegalArgumentException.class,
                        () -> appSession().restartWindowMinutes(-1).build()),
                invalid(
                        "negative fishing startCooldownMinutes",
                        IllegalArgumentException.class,
                        () -> fishing().startCooldownMinutes(-1).build()),
                invalid(
                        "negative fishing minDurationMs",
                        IllegalArgumentException.class,
                        () -> fishing().minDurationMs(-1L).build()),
                invalid(
                        "fishing maxDurationMs below minDurationMs",
                        IllegalArgumentException.class,
                        () -> fishing().minDurationMs(10L).maxDurationMs(9L).build()),
                invalid(
                        "negative trade startCooldownMinutes",
                        IllegalArgumentException.class,
                        () -> new TradeSessionSettings(true, -1)),
                invalid(
                        "null appSession.fishing",
                        NullPointerException.class,
                        () -> appSession().fishing(null).build()),
                invalid(
                        "null appSession.trade",
                        NullPointerException.class,
                        () -> appSession().trade(null).build()),
                invalid(
                        "null character.revive",
                        NullPointerException.class,
                        () -> new CharacterSettings(null, null, null, null, null, null)),
                invalid(
                        "null character",
                        NullPointerException.class,
                        () -> valid().character(null).build()),
                invalid(
                        "null chat",
                        NullPointerException.class,
                        () -> valid().chat(null).build()),
                invalid(
                        "null updatedAt",
                        NullPointerException.class,
                        () -> valid().updatedAt(null).build()),
                invalid(
                        "fee enabled without an item",
                        IllegalArgumentException.class,
                        () -> fee().itemTemplateId(null).build()),
                invalid(
                        "fee enabled without a count",
                        IllegalArgumentException.class,
                        () -> fee().itemTemplateCount(null).build()),
                invalid(
                        "fee item 0",
                        IllegalArgumentException.class,
                        () -> fee().enabled(false).itemTemplateId(0L).build()),
                invalid(
                        "fee count 0",
                        IllegalArgumentException.class,
                        () -> fee().enabled(false).itemTemplateCount(0L).build()),
                invalid("null mail.sendFee", NullPointerException.class, () -> new AppMailSettings(null, noFee())),
                invalid("null mail.acceptFee", NullPointerException.class, () -> new AppMailSettings(noFee(), null)),
                invalid(
                        "null itemAttribute.attemptFee",
                        NullPointerException.class,
                        () -> new ItemAttributeSettings(true, null)),
                invalid(
                        "null itemAugmentation.rollFee",
                        NullPointerException.class,
                        () -> new ItemAugmentationSettings(true, null)),
                invalid(
                        "percent fee enabled without a percent",
                        IllegalArgumentException.class,
                        () -> new PercentFeeSettings(true, null, ADENA)),
                invalid(
                        "percent fee enabled without items",
                        IllegalArgumentException.class,
                        () -> new PercentFeeSettings(true, 2.5, Collections.<Long>emptyList())),
                invalid(
                        "percent fee of 2.55",
                        IllegalArgumentException.class,
                        () -> new PercentFeeSettings(false, 2.55, ADENA)));
    }

    private static Arguments invalid(String name, Class<? extends Exception> expected, Executable build) {
        return Arguments.of(name, expected, build);
    }

    @Test
    void gson_shouldWriteTheGroupedShape() {
        String actual = GSON.toJson(valid().build());

        assertEquals(
                "{\"appSession\":{\"recentlyLeftGameMinutes\":2,\"returnThresholdMinutes\":30,"
                        + "\"restartWindowMinutes\":15,\"fishing\":{\"enabled\":true,\"startCooldownMinutes\":15,"
                        + "\"minDurationMs\":1800000,\"maxDurationMs\":86400000},"
                        + "\"trade\":{\"enabled\":true,\"startCooldownMinutes\":5}},"
                        + "\"character\":{\"revive\":{\"enabled\":true},\"classChange\":{\"enabled\":false},"
                        + "\"itemEnchant\":{\"enabled\":true,\"attemptFee\":{\"enabled\":true,\"itemTemplateId\":57,"
                        + "\"itemTemplateCount\":50000}},"
                        + "\"itemAttribute\":{\"enabled\":true,\"attemptFee\":{\"enabled\":false}},"
                        + "\"itemAugmentation\":{\"enabled\":true,\"rollFee\":{\"enabled\":true,"
                        + "\"itemTemplateId\":57,\"itemTemplateCount\":10000}},"
                        + "\"shop\":{\"enabled\":true,\"communityBoard\":true,\"npcTemplateIds\":[30047,30081],"
                        + "\"buyFee\":{\"enabled\":true,\"percent\":2.5,\"itemTemplateIds\":[57]}}},"
                        + "\"chat\":{\"enabled\":true,\"onlineSendChannels\":[\"WHISPER\",\"PARTY\",\"CLAN\","
                        + "\"ALLIANCE\"],\"offlineSendChannels\":[\"WHISPER\",\"CLAN\"]},"
                        + "\"mail\":{\"sendFee\":{\"enabled\":true,\"itemTemplateId\":57,\"itemTemplateCount\":50000},"
                        + "\"acceptFee\":{\"enabled\":false}},"
                        + "\"updatedAt\":\"2026-11-15T12:29:53.609Z\"}",
                actual);
    }

    @Test
    void gson_shouldReadNoCharacterFeatureGroup_whenTheHostPredatesTheGroups() {
        String json = GSON.toJson(
                valid().character(new CharacterSettings(new ReviveSettings(true), null, null, null, null, null))
                        .build());

        AppSettings actual = GSON.fromJson(json, AppSettings.class);

        assertFalse(json.contains("classChange"), json);
        assertFalse(json.contains("itemEnchant"), json);
        assertNull(actual.getCharacter().getClassChange());
        assertNull(actual.getCharacter().getItemEnchant());
        assertFalse(json.contains("itemAttribute"), json);
        assertNull(actual.getCharacter().getItemAttribute());
        assertFalse(json.contains("itemAugmentation"), json);
        assertNull(actual.getCharacter().getItemAugmentation());
        assertFalse(json.contains("shop"), json);
        assertNull(actual.getCharacter().getShop());
        assertEquals(new ReviveSettings(true), actual.getCharacter().getRevive());
    }

    @Test
    void gson_shouldReadNoFees_whenTheHostPredatesThem() {
        String json = GSON.toJson(valid().character(new CharacterSettings(
                        new ReviveSettings(true), null, new ItemEnchantSettings(true, null), null, null, null))
                .mail(null)
                .build());

        AppSettings actual = GSON.fromJson(json, AppSettings.class);

        assertFalse(json.contains("attemptFee"), json);
        assertFalse(json.contains("mail"), json);
        assertNull(actual.getMail());
        assertNull(actual.getCharacter().getItemEnchant().getAttemptFee());
        assertTrue(actual.getCharacter().getItemEnchant().isEnabled());
    }

    @Test
    void feeSettings_shouldKeepTheValuesOfADisabledFee() {
        FeeSettings actual = fee().enabled(false).build();

        assertFalse(actual.isEnabled());
        assertEquals(Long.valueOf(57L), actual.getItemTemplateId());
        assertEquals(Long.valueOf(50_000L), actual.getItemTemplateCount());
    }

    @Test
    void gson_shouldReadNoAppSessions_whenTheHostRunsNone() {
        String json = GSON.toJson(valid().appSession(null).build());

        AppSettings actual = GSON.fromJson(json, AppSettings.class);

        assertFalse(json.contains("appSession"), json);
        assertNull(actual.getAppSession());
        assertEquals(valid().appSession(null).build(), actual);
    }

    @Test
    void gson_shouldKeepEmptyChatChannelLists() {
        ChatSettings original =
                new ChatSettings(true, Collections.<String>emptyList(), Collections.<String>emptyList());

        String json = GSON.toJson(original);
        ChatSettings actual = GSON.fromJson(json, ChatSettings.class);

        assertTrue(json.contains("\"onlineSendChannels\":[]"), json);
        assertEquals(original, actual);
    }

    @Test
    void chatSettings_shouldBeEmptyAndFrozen_whenChannelsOmitted() {
        ChatSettings actual = ChatSettings.builder().enabled(true).build();

        assertTrue(actual.getOnlineSendChannels().isEmpty());
        assertThrows(
                UnsupportedOperationException.class,
                () -> actual.getOfflineSendChannels().add("CLAN"));
    }

    @Test
    void chatSettings_shouldStayEmptyAndEqual_whenGsonOmitsTheLists() {
        ChatSettings actual = GSON.fromJson("{\"enabled\":true}", ChatSettings.class);

        assertTrue(actual.getOnlineSendChannels().isEmpty());
        assertTrue(actual.getOfflineSendChannels().isEmpty());
        assertEquals(ChatSettings.builder().enabled(true).build(), actual);
        assertEquals(ChatSettings.builder().enabled(true).build().hashCode(), actual.hashCode());
        assertEquals("ChatSettings[enabled=true, onlineSendChannels=[], offlineSendChannels=[]]", actual.toString());
    }

    @Test
    void chatSettings_shouldHandOutFrozenLists_whenGsonFillsThem() {
        ChatSettings actual = GSON.fromJson(
                "{\"enabled\":true,\"onlineSendChannels\":[\"CLAN\"],\"offlineSendChannels\":[\"WHISPER\"]}",
                ChatSettings.class);

        assertThrows(
                UnsupportedOperationException.class,
                () -> actual.getOnlineSendChannels().add("PARTY"));
        assertThrows(
                UnsupportedOperationException.class,
                () -> actual.getOfflineSendChannels().clear());
        assertEquals(new ChatSettings(true, Arrays.asList("CLAN"), Arrays.asList("WHISPER")), actual);
    }

    @Test
    void entityName_shouldBeTheWireName() {
        assertEquals("appsettings", AppSettings.ENTITY_NAME);
    }

    @Test
    void gson_shouldRoundtripEnvelopeWithPayload() {
        SettingsSyncEvent<AppSettings> original =
                new SettingsSyncEvent<AppSettings>(AppSettings.ENTITY_NAME, valid().build(), 1_760_000_000_000L);

        String json = GSON.toJson(original);
        SettingsSyncEvent<AppSettings> actual =
                GSON.fromJson(json, new TypeToken<SettingsSyncEvent<AppSettings>>() {}.getType());

        assertEquals(original, actual);
        assertEquals(original, original.toBuilder().build());
        assertEquals("appsettings", actual.getEntityName());
        assertEquals(1_760_000_000_000L, actual.getTimestampEpochMs());
        assertEquals(valid().build(), actual.getPayload().toBuilder().build());
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(
            classes = {
                AppSettings.class,
                AppSessionSettings.class,
                FishingSessionSettings.class,
                TradeSessionSettings.class,
                CharacterSettings.class,
                ReviveSettings.class,
                ClassChangeSettings.class,
                ItemEnchantSettings.class,
                ItemAttributeSettings.class,
                ItemAugmentationSettings.class,
                FeeSettings.class,
                ShopSettings.class,
                PercentFeeSettings.class,
                ChatSettings.class,
                AppMailSettings.class
            })
    void equals_shouldFollowTheContract(Class<?> type) {
        EqualsVerifier.forClass(type).suppress(Warning.NULL_FIELDS).verify();
    }

    @Test
    void settingsSyncEvent_shouldRejectNullEntityNameAndPayload() {
        assertThrows(NullPointerException.class, () -> new SettingsSyncEvent<String>(null, "p", 1L));
        assertThrows(NullPointerException.class, () -> new SettingsSyncEvent<String>("e", null, 1L));
    }
}
