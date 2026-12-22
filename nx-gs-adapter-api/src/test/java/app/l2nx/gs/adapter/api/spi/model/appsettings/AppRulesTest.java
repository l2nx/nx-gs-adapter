package app.l2nx.gs.adapter.api.spi.model.appsettings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.kafka.events.chat.model.ChatChannel;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import nl.jqno.equalsverifier.Warning;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class AppRulesTest {

    static Stream<Arguments> invalidRules() {
        String seventeen = "12345678901234567";
        return Stream.of(
                invalid("blank title", b -> b.appSession(s -> s.phantom(p -> p.titleText("  ")))),
                invalid("empty title", b -> b.appSession(s -> s.phantom(p -> p.titleText("")))),
                invalid("title of 17 code points", b -> b.appSession(s -> s.phantom(p -> p.titleText(seventeen)))),
                invalid("color above FFFFFF", b -> b.appSession(s -> s.phantom(p -> p.titleColorRgb(0x1000000)))),
                invalid("negative color", b -> b.appSession(s -> s.phantom(p -> p.titleColorRgb(-1)))),
                invalid("recently left game 61", b -> b.appSession(s -> s.recentlyLeftGameMinutes(61))),
                invalid("recently left game -1", b -> b.appSession(s -> s.recentlyLeftGameMinutes(-1))),
                invalid("restart window 121", b -> b.appSession(s -> s.restartWindowMinutes(121))),
                invalid("return threshold -1", b -> b.appSession(s -> s.returnThresholdMinutes(-1))),
                invalid(
                        "trade start cooldown 1441",
                        b -> b.appSession(s -> s.trade(p -> p.startCooldownMinutes(1441)))),
                invalid("trade start cooldown -1", b -> b.appSession(s -> s.trade(p -> p.startCooldownMinutes(-1)))),
                invalid(
                        "fishing start cooldown 1441",
                        b -> b.appSession(s -> s.fishing(f -> f.startCooldownMinutes(1441)))),
                invalid("fishing min duration 0", b -> b.appSession(s -> s.fishing(f -> f.minDurationMinutes(0)))),
                invalid(
                        "fishing max duration below min",
                        b -> b.appSession(
                                s -> s.fishing(f -> f.minDurationMinutes(60).maxDurationMinutes(59)))),
                invalid("float distance 89", b -> b.appSession(s -> s.fishing(f -> f.floatDistance(89)))),
                invalid("float distance 251", b -> b.appSession(s -> s.fishing(f -> f.floatDistance(251)))),
                invalid(
                        "fishing spot pool with a dash",
                        b -> b.appSession(s -> s.fishing(f -> f.spotPool("giran-harbor")))),
                invalid("fishing without a spot pool", b -> b.appSession(s -> s.fishing(f -> f.enabled(true)))),
                invalid(
                        "revive spot pool null name",
                        b -> b.character(c -> c.revive(r -> r.townSpotPools(Collections.<String>singletonList(null))))),
                invalid(
                        "revive spot pool with a dash",
                        b -> b.character(c -> c.revive(r -> r.townSpotPools(Arrays.asList("giran-town"))))),
                invalid(
                        "revive spot pool listed twice",
                        b -> b.character(c -> c.revive(r -> r.townSpotPools(Arrays.asList("giran", "giran"))))),
                invalid(
                        "revive SPOT_POOL without a pool",
                        b -> b.character(c -> c.revive(r -> r.townMode(ReviveTownMode.SPOT_POOL)))),
                invalid(
                        "chat online channels with null",
                        b -> b.chat(c ->
                                c.onlineSendChannels(new HashSet<ChatChannel>(Arrays.asList(ChatChannel.CLAN, null))))),
                invalid("chat offline PARTY", b -> b.chat(c -> c.offlineSendChannels(EnumSet.of(ChatChannel.PARTY)))),
                invalid("restore batch 0", b -> b.appSession(s -> s.restore(r -> r.batchSize(0)))),
                invalid("restore pause -1", b -> b.appSession(s -> s.restore(r -> r.batchPauseMillis(-1)))),
                invalid(
                        "shutdown result budget 0",
                        b -> b.appSession(s -> s.shutdown(sh -> sh.resultMillisPerSession(0)))),
                invalid("retention 6 days", b -> b.appSession(s -> s.history(h -> h.retentionDays(6)))),
                invalid(
                        "attempt fee enabled without values",
                        b -> b.character(c -> c.itemEnchant(ie -> ie.attemptFee(f -> f.enabled(true))))),
                invalid(
                        "attribute attempt fee enabled without values",
                        b -> b.character(c -> c.itemAttribute(ia -> ia.attemptFee(f -> f.enabled(true))))),
                invalid(
                        "augmentation candidate ttl 29 seconds",
                        b -> b.character(c -> c.itemAugmentation(ia -> ia.candidateTtlSeconds(29)))),
                invalid(
                        "augmentation candidate ttl 3601 seconds",
                        b -> b.character(c -> c.itemAugmentation(ia -> ia.candidateTtlSeconds(3601)))),
                invalid(
                        "augmentation roll fee enabled without values",
                        b -> b.character(c -> c.itemAugmentation(ia -> ia.rollFee(f -> f.enabled(true))))),
                invalid(
                        "send fee enabled without a count",
                        b -> b.mail(m -> m.sendFee(f -> f.enabled(true).itemTemplateId(57L)))),
                invalid(
                        "accept fee enabled without an item",
                        b -> b.mail(m -> m.acceptFee(f -> f.enabled(true).itemTemplateCount(10L)))),
                invalid("fee item 0", b -> b.mail(m -> m.sendFee(f -> f.itemTemplateId(0L)))),
                invalid("fee count -1", b -> b.mail(m -> m.acceptFee(f -> f.itemTemplateCount(-1L)))),
                invalid(
                        "shop buy fee enabled without a percent",
                        b -> b.character(c ->
                                c.shop(s -> s.buyFee(f -> f.enabled(true).itemTemplateIds(Arrays.asList(57L)))))),
                invalid(
                        "shop buy fee enabled without items",
                        b -> b.character(
                                c -> c.shop(s -> s.buyFee(f -> f.enabled(true).percent(2.5))))),
                invalid("shop buy fee of 0 percent", b -> b.character(c -> c.shop(s -> s.buyFee(f -> f.percent(0.0))))),
                invalid(
                        "shop buy fee of 100.1 percent",
                        b -> b.character(c -> c.shop(s -> s.buyFee(f -> f.percent(100.1))))),
                invalid(
                        "shop NPC listed twice",
                        b -> b.character(c -> c.shop(s -> s.npcTemplateIds(Arrays.asList(30_047L, 30_047L))))));
    }

    static Stream<Arguments> historyReadWindows() {
        return Stream.of(
                Arguments.of("trade start cooldown", TradeSessionRules.START_COOLDOWN_MINUTES),
                Arguments.of("fishing start cooldown", FishingSessionRules.START_COOLDOWN_MINUTES));
    }

    private static Arguments invalid(String name, UnaryOperator<AppRules.Builder> change) {
        return Arguments.of(name, change);
    }

    private static boolean accepts(AppRules.Builder builder) {
        try {
            builder.build();
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    @Nested
    class Defaults {

        @Test
        void defaults_shouldMatchTheKeyCatalog() {
            AppRules actual = AppRules.defaults();

            AppSessionRules appSession = actual.appSession();
            assertEquals(2, appSession.recentlyLeftGameMinutes());
            assertEquals(15, appSession.restartWindowMinutes());
            assertEquals(30, appSession.returnThresholdMinutes());
            assertEquals("l2nx.app", appSession.phantom().titleText());
            assertEquals(0xFFFF00, appSession.phantom().titleColorRgb());
            assertFalse(appSession.trade().enabled());
            assertEquals(5, appSession.trade().startCooldownMinutes());
            assertFalse(appSession.fishing().enabled());
            assertEquals(15, appSession.fishing().startCooldownMinutes());
            assertEquals(30, appSession.fishing().minDurationMinutes());
            assertEquals(1440, appSession.fishing().maxDurationMinutes());
            assertEquals(170, appSession.fishing().floatDistance());
            assertEquals(SpotOrder.RANDOM, appSession.fishing().spotOrder());
            assertNull(appSession.fishing().spotPool());
            assertEquals(10, appSession.restore().batchSize());
            assertEquals(1000, appSession.restore().batchPauseMillis());
            assertEquals(20, appSession.shutdown().resultMillisPerSession());
            assertEquals(90, appSession.history().retentionDays());
            assertFalse(actual.character().revive().enabled());
            assertEquals(ReviveTownMode.NATIVE, actual.character().revive().townMode());
            assertEquals(
                    Collections.<String>emptyList(), actual.character().revive().townSpotPools());
            assertFalse(actual.character().classChange().enabled());
            assertFalse(actual.character().itemEnchant().enabled());
            assertDisabledFee(actual.character().itemEnchant().attemptFee());
            assertFalse(actual.character().itemAttribute().enabled());
            assertDisabledFee(actual.character().itemAttribute().attemptFee());
            assertFalse(actual.character().itemAugmentation().enabled());
            assertDisabledFee(actual.character().itemAugmentation().rollFee());
            assertEquals(
                    Duration.ofSeconds(300),
                    actual.character().itemAugmentation().candidateTtl());
            ShopRules shop = actual.character().shop();
            assertFalse(shop.enabled());
            assertFalse(shop.communityBoard());
            assertEquals(Collections.<Long>emptyList(), shop.npcTemplateIds());
            assertFalse(shop.buyFee().enabled());
            assertNull(shop.buyFee().percent());
            assertEquals(Collections.<Long>emptyList(), shop.buyFee().itemTemplateIds());
            assertFalse(actual.chat().enabled());
            assertEquals(
                    EnumSet.of(ChatChannel.CLAN, ChatChannel.ALLIANCE, ChatChannel.PARTY, ChatChannel.WHISPER),
                    actual.chat().onlineSendChannels());
            assertEquals(
                    EnumSet.of(ChatChannel.CLAN, ChatChannel.ALLIANCE, ChatChannel.WHISPER),
                    actual.chat().offlineSendChannels());
            assertDisabledFee(actual.mail().sendFee());
            assertDisabledFee(actual.mail().acceptFee());
        }

        private void assertDisabledFee(FeeRules fee) {
            assertFalse(fee.enabled());
            assertNull(fee.itemTemplateId());
            assertNull(fee.itemTemplateCount());
        }
    }

    @Nested
    class Validate {

        @ParameterizedTest(name = "{0}")
        @MethodSource("app.l2nx.gs.adapter.api.spi.model.appsettings.AppRulesTest#invalidRules")
        void build_shouldThrow_whenAnInvariantBreaks(String name, UnaryOperator<AppRules.Builder> change) {
            AppRules.Builder builder = change.apply(AppRules.builder());

            assertThrows(IllegalArgumentException.class, builder::build);
        }

        @Test
        void build_shouldAcceptFishing_whenItHasASpotPool() {
            AppRules actual = AppRules.builder()
                    .appSession(s -> s.fishing(f -> f.enabled(true).spotPool("harbor")))
                    .build();

            assertTrue(actual.appSession().fishing().enabled());
            assertFalse(actual.appSession().trade().enabled());
        }

        @ParameterizedTest(name = "min {0}, max {1}")
        @CsvSource({"60, 59", "60, 60", "60, 61"})
        void durationsOrdered_shouldMatchWhatBuildEnforces(int min, int max) {
            AppRules.Builder builder = AppRules.builder()
                    .appSession(s -> s.fishing(f -> f.minDurationMinutes(min).maxDurationMinutes(max)));

            assertEquals(accepts(builder), FishingSessionRules.durationsOrdered(min, max));
        }

        @ParameterizedTest(name = "{0} with {1} pools")
        @CsvSource({"NATIVE, 0", "NATIVE, 1", "SPOT_POOL, 0", "SPOT_POOL, 1"})
        void townSpotPoolsSuffice_shouldMatchWhatBuildEnforces(ReviveTownMode mode, int poolCount) {
            List<String> pools = poolCount == 0 ? Collections.<String>emptyList() : Arrays.asList("giran");
            AppRules.Builder builder = AppRules.builder()
                    .character(c -> c.revive(r -> r.townMode(mode).townSpotPools(pools)));

            assertEquals(accepts(builder), ReviveRules.townSpotPoolsSuffice(mode, pools));
        }

        @ParameterizedTest(name = "enabled {0}, item {1}, count {2}")
        @CsvSource({"true, 57, 50000", "true, , 50000", "true, 57, ", "true, , ", "false, , ", "false, 57, 50000"})
        void valuesSuffice_shouldMatchWhatBuildEnforces(boolean enabled, Long itemTemplateId, Long itemTemplateCount) {
            AppRules.Builder builder = AppRules.builder()
                    .mail(m -> m.sendFee(f ->
                            f.enabled(enabled).itemTemplateId(itemTemplateId).itemTemplateCount(itemTemplateCount)));

            assertEquals(accepts(builder), FeeRules.valuesSuffice(enabled, itemTemplateId, itemTemplateCount));
        }

        @Test
        void build_shouldKeepTheValuesOfADisabledFee() {
            AppRules actual = AppRules.builder()
                    .character(c -> c.itemEnchant(
                            ie -> ie.attemptFee(f -> f.itemTemplateId(57L).itemTemplateCount(50_000L))))
                    .build();

            FeeRules fee = actual.character().itemEnchant().attemptFee();
            assertFalse(fee.enabled());
            assertEquals(Long.valueOf(57L), fee.itemTemplateId());
            assertEquals(Long.valueOf(50_000L), fee.itemTemplateCount());
        }

        @Test
        void townSpotPools_shouldBeACopyFrozenOnBuild() {
            List<String> pools = new ArrayList<String>(Arrays.asList("giran", "harbor"));
            AppRules actual = AppRules.builder()
                    .character(c ->
                            c.revive(r -> r.townMode(ReviveTownMode.SPOT_POOL).townSpotPools(pools)))
                    .build();
            pools.clear();

            assertEquals(
                    Arrays.asList("giran", "harbor"),
                    actual.character().revive().townSpotPools());
            assertThrows(
                    UnsupportedOperationException.class,
                    () -> actual.character().revive().townSpotPools().add("dion"));
        }

        @ParameterizedTest(name = "{0}")
        @EnumSource(ChatChannel.class)
        void build_shouldAcceptAnOnlineChannel_whenSendableFromApp(ChatChannel channel) {
            AppRules.Builder builder = AppRules.builder().chat(c -> c.onlineSendChannels(EnumSet.of(channel)));

            assertEquals(channel.sendableFromApp(), accepts(builder));
        }

        @ParameterizedTest(name = "{0}")
        @EnumSource(ChatChannel.class)
        void build_shouldAcceptAnOfflineChannel_whenSendableOffline(ChatChannel channel) {
            AppRules.Builder builder = AppRules.builder().chat(c -> c.offlineSendChannels(EnumSet.of(channel)));

            assertEquals(channel.sendableOffline(), accepts(builder));
        }

        @Test
        void build_shouldAcceptEmptyChatChannels() {
            AppRules actual = AppRules.builder()
                    .chat(c -> c.onlineSendChannels(EnumSet.noneOf(ChatChannel.class))
                            .offlineSendChannels(Collections.<ChatChannel>emptySet()))
                    .build();

            assertTrue(actual.chat().onlineSendChannels().isEmpty());
            assertTrue(actual.chat().offlineSendChannels().isEmpty());
        }

        @Test
        void chatSendChannels_shouldBeACopyFrozenOnBuild() {
            Set<ChatChannel> channels = EnumSet.of(ChatChannel.CLAN, ChatChannel.WHISPER);
            AppRules actual =
                    AppRules.builder().chat(c -> c.onlineSendChannels(channels)).build();
            channels.clear();

            assertEquals(
                    EnumSet.of(ChatChannel.CLAN, ChatChannel.WHISPER),
                    actual.chat().onlineSendChannels());
            assertThrows(
                    UnsupportedOperationException.class,
                    () -> actual.chat().onlineSendChannels().add(ChatChannel.PARTY));
        }

        @Test
        void build_shouldAcceptEveryRangeBound() {
            AppRules.builder()
                    .appSession(s -> s.recentlyLeftGameMinutes(AppSessionRules.RECENTLY_LEFT_GAME_MINUTES.max())
                            .restartWindowMinutes(AppSessionRules.RESTART_WINDOW_MINUTES.max())
                            .returnThresholdMinutes(AppSessionRules.RETURN_THRESHOLD_MINUTES.min())
                            .phantom(p ->
                                    p.titleText("1234567890123456").titleColorRgb(PhantomRules.TITLE_COLOR_RGB.max()))
                            .trade(p -> p.startCooldownMinutes(TradeSessionRules.START_COOLDOWN_MINUTES.max()))
                            .fishing(f -> f.startCooldownMinutes(FishingSessionRules.START_COOLDOWN_MINUTES.max())
                                    .minDurationMinutes(FishingSessionRules.DURATION_MINUTES.min())
                                    .maxDurationMinutes(FishingSessionRules.DURATION_MINUTES.min())
                                    .floatDistance(FishingSessionRules.FLOAT_DISTANCE.min()))
                            .restore(r -> r.batchSize(RestoreRules.BATCH_SIZE.min())
                                    .batchPauseMillis(RestoreRules.BATCH_PAUSE_MILLIS.min()))
                            .shutdown(sh -> sh.resultMillisPerSession(ShutdownRules.RESULT_MILLIS_PER_SESSION.min()))
                            .history(h -> h.retentionDays(HistoryRules.RETENTION_DAYS.min())))
                    .character(c -> c.itemAugmentation(
                            ia -> ia.candidateTtlSeconds(ItemAugmentationRules.CANDIDATE_TTL_SECONDS.min())))
                    .build();
            AppRules.builder()
                    .character(c -> c.itemAugmentation(
                            ia -> ia.candidateTtlSeconds(ItemAugmentationRules.CANDIDATE_TTL_SECONDS.max())))
                    .build();
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("app.l2nx.gs.adapter.api.spi.model.appsettings.AppRulesTest#historyReadWindows")
        void historyReadWindow_shouldStayBelowTheMinimumRetention(String name, AppRules.Range window) {
            long minimumRetentionMinutes = TimeUnit.DAYS.toMinutes(HistoryRules.RETENTION_DAYS.min());

            assertTrue(window.bounded() && window.max() < minimumRetentionMinutes, name + " " + window);
        }
    }

    @Nested
    class Copy {

        @Test
        void toBuilder_shouldRoundtripEveryValue() {
            AppRules expected = AppRules.builder()
                    .appSession(s -> s.recentlyLeftGameMinutes(5)
                            .restartWindowMinutes(20)
                            .returnThresholdMinutes(45)
                            .phantom(p -> p.titleText("away").titleColorRgb(0x00FF00))
                            .trade(p -> p.enabled(true).startCooldownMinutes(7))
                            .fishing(f -> f.enabled(true)
                                    .startCooldownMinutes(10)
                                    .minDurationMinutes(60)
                                    .maxDurationMinutes(600)
                                    .floatDistance(200)
                                    .spotOrder(SpotOrder.FIRST_FREE)
                                    .spotPool("harbor"))
                            .restore(r -> r.batchSize(3).batchPauseMillis(250))
                            .shutdown(sh -> sh.resultMillisPerSession(40))
                            .history(h -> h.retentionDays(30)))
                    .character(c -> c.revive(r -> r.enabled(true)
                                    .townMode(ReviveTownMode.SPOT_POOL)
                                    .townSpotPools(Arrays.asList("harbor", "giran")))
                            .classChange(cc -> cc.enabled(true))
                            .itemEnchant(ie -> ie.enabled(true)
                                    .attemptFee(f ->
                                            f.enabled(true).itemTemplateId(57L).itemTemplateCount(50_000L)))
                            .itemAttribute(ia -> ia.enabled(true)
                                    .attemptFee(f ->
                                            f.enabled(true).itemTemplateId(57L).itemTemplateCount(10_000L)))
                            .itemAugmentation(ia -> ia.enabled(true)
                                    .rollFee(f ->
                                            f.enabled(true).itemTemplateId(57L).itemTemplateCount(20_000L))
                                    .candidateTtlSeconds(120))
                            .shop(s -> s.enabled(true)
                                    .communityBoard(true)
                                    .npcTemplateIds(Arrays.asList(30_047L, 30_081L))
                                    .buyFee(f -> f.enabled(true).percent(2.5).itemTemplateIds(Arrays.asList(57L)))))
                    .chat(c -> c.enabled(true)
                            .onlineSendChannels(EnumSet.of(ChatChannel.PARTY))
                            .offlineSendChannels(EnumSet.of(ChatChannel.WHISPER)))
                    .mail(m -> m.sendFee(
                                    f -> f.enabled(true).itemTemplateId(4037L).itemTemplateCount(1L))
                            .acceptFee(f -> f.itemTemplateId(57L)))
                    .build();

            AppRules actual = expected.toBuilder().build();

            assertEquals(expected, actual);
            assertEquals(expected.hashCode(), actual.hashCode());
            assertEquals(expected.toString(), actual.toString());
            assertNotEquals(AppRules.defaults(), actual);
            AppSessionRules appSession = actual.appSession();
            assertEquals(5, appSession.recentlyLeftGameMinutes());
            assertEquals(20, appSession.restartWindowMinutes());
            assertEquals(45, appSession.returnThresholdMinutes());
            assertEquals("away", appSession.phantom().titleText());
            assertEquals(0x00FF00, appSession.phantom().titleColorRgb());
            assertTrue(appSession.trade().enabled());
            assertEquals(7, appSession.trade().startCooldownMinutes());
            assertTrue(appSession.fishing().enabled());
            assertEquals(10, appSession.fishing().startCooldownMinutes());
            assertEquals(60, appSession.fishing().minDurationMinutes());
            assertEquals(600, appSession.fishing().maxDurationMinutes());
            assertEquals(200, appSession.fishing().floatDistance());
            assertEquals(SpotOrder.FIRST_FREE, appSession.fishing().spotOrder());
            assertEquals("harbor", appSession.fishing().spotPool());
            assertEquals(3, appSession.restore().batchSize());
            assertEquals(250, appSession.restore().batchPauseMillis());
            assertEquals(40, appSession.shutdown().resultMillisPerSession());
            assertEquals(30, appSession.history().retentionDays());
            assertTrue(actual.character().revive().enabled());
            assertEquals(ReviveTownMode.SPOT_POOL, actual.character().revive().townMode());
            assertEquals(
                    Arrays.asList("harbor", "giran"),
                    actual.character().revive().townSpotPools());
            assertTrue(actual.character().classChange().enabled());
            assertTrue(actual.character().itemEnchant().enabled());
            assertTrue(actual.chat().enabled());
            assertEquals(EnumSet.of(ChatChannel.PARTY), actual.chat().onlineSendChannels());
            assertEquals(EnumSet.of(ChatChannel.WHISPER), actual.chat().offlineSendChannels());
            FeeRules attemptFee = actual.character().itemEnchant().attemptFee();
            assertTrue(attemptFee.enabled());
            assertEquals(Long.valueOf(57L), attemptFee.itemTemplateId());
            assertEquals(Long.valueOf(50_000L), attemptFee.itemTemplateCount());
            assertTrue(actual.character().itemAttribute().enabled());
            FeeRules attributeFee = actual.character().itemAttribute().attemptFee();
            assertTrue(attributeFee.enabled());
            assertEquals(Long.valueOf(57L), attributeFee.itemTemplateId());
            assertEquals(Long.valueOf(10_000L), attributeFee.itemTemplateCount());
            assertTrue(actual.character().itemAugmentation().enabled());
            FeeRules rollFee = actual.character().itemAugmentation().rollFee();
            assertTrue(rollFee.enabled());
            assertEquals(Long.valueOf(57L), rollFee.itemTemplateId());
            assertEquals(Long.valueOf(20_000L), rollFee.itemTemplateCount());
            assertEquals(
                    Duration.ofSeconds(120),
                    actual.character().itemAugmentation().candidateTtl());
            FeeRules sendFee = actual.mail().sendFee();
            assertTrue(sendFee.enabled());
            assertEquals(Long.valueOf(4037L), sendFee.itemTemplateId());
            assertEquals(Long.valueOf(1L), sendFee.itemTemplateCount());
            FeeRules acceptFee = actual.mail().acceptFee();
            assertFalse(acceptFee.enabled());
            assertEquals(Long.valueOf(57L), acceptFee.itemTemplateId());
            assertNull(acceptFee.itemTemplateCount());
        }

        @Test
        void toBuilder_shouldTurnAFeatureOffAgain() {
            AppRules actual = AppRules.builder().appSession(s -> s.trade(p -> p.enabled(true))).build().toBuilder()
                    .appSession(s -> s.trade(p -> p.enabled(false)))
                    .build();

            assertEquals(AppRules.defaults(), actual);
        }
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(
            classes = {
                AppRules.class,
                AppSessionRules.class,
                FishingSessionRules.class,
                TradeSessionRules.class,
                PhantomRules.class,
                RestoreRules.class,
                ShutdownRules.class,
                HistoryRules.class,
                CharacterRules.class,
                ReviveRules.class,
                ClassChangeRules.class,
                ItemEnchantRules.class,
                ItemAttributeRules.class,
                ItemAugmentationRules.class,
                FeeRules.class,
                ShopRules.class,
                PercentFeeRules.class,
                ChatRules.class,
                MailRules.class
            })
    void equals_shouldFollowTheContract(Class<?> type) {
        EqualsVerifier.forClass(type).suppress(Warning.NULL_FIELDS).verify();
    }
}
