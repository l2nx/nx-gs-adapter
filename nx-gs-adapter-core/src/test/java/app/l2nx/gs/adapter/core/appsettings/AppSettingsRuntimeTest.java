package app.l2nx.gs.adapter.core.appsettings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.kafka.events.chat.model.ChatChannel;
import app.l2nx.gs.adapter.api.kafka.sync.settings.app.AppMailSettings;
import app.l2nx.gs.adapter.api.kafka.sync.settings.app.AppSessionSettings;
import app.l2nx.gs.adapter.api.kafka.sync.settings.app.AppSettings;
import app.l2nx.gs.adapter.api.kafka.sync.settings.app.CharacterSettings;
import app.l2nx.gs.adapter.api.kafka.sync.settings.app.ChatSettings;
import app.l2nx.gs.adapter.api.kafka.sync.settings.app.ClassChangeSettings;
import app.l2nx.gs.adapter.api.kafka.sync.settings.app.FeeSettings;
import app.l2nx.gs.adapter.api.kafka.sync.settings.app.FishingSessionSettings;
import app.l2nx.gs.adapter.api.kafka.sync.settings.app.ItemAttributeSettings;
import app.l2nx.gs.adapter.api.kafka.sync.settings.app.ItemAugmentationSettings;
import app.l2nx.gs.adapter.api.kafka.sync.settings.app.ItemEnchantSettings;
import app.l2nx.gs.adapter.api.kafka.sync.settings.app.PercentFeeSettings;
import app.l2nx.gs.adapter.api.kafka.sync.settings.app.ReviveSettings;
import app.l2nx.gs.adapter.api.kafka.sync.settings.app.ShopSettings;
import app.l2nx.gs.adapter.api.kafka.sync.settings.app.TradeSessionSettings;
import app.l2nx.gs.adapter.api.spi.model.appsettings.AppRules;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AppSettingsRuntimeTest {

    @TempDir
    Path dir;

    private Path config;

    @BeforeEach
    void setUp() throws IOException {
        AppSettingsRuntime.resetForTesting();
        config = dir.resolve("l2nx.properties");
        Files.write(
                dir.resolve(AppSettingsFile.FILE_NAME),
                "app.session.return-threshold-minutes=45\n".getBytes(StandardCharsets.UTF_8));
    }

    @AfterEach
    void tearDown() {
        AppSettingsRuntime.resetForTesting();
    }

    private AppRules appRulesOfAGameServer() {
        if (!AppSettingsRuntime.initialized()) {
            AppSettingsRuntime.loadForGameServer(config);
        }
        return AppSettingsRuntime.rules().current();
    }

    @Nested
    class LoadForGameServer {

        @Test
        void loadForGameServer_shouldReportInitializedOnlyAfterTheFirstLoad() throws Exception {
            CountDownLatch loading = new CountDownLatch(1);
            CountDownLatch release = new CountDownLatch(1);
            AppSettingsRuntime.contentSourceForTesting(f -> {
                loading.countDown();
                await(release);
                return Files.readAllBytes(f);
            });
            CompletableFuture<AppRules> first = CompletableFuture.supplyAsync(() -> appRulesOfAGameServer());
            assertTrue(loading.await(5, TimeUnit.SECONDS));

            boolean initializedDuringTheLoad = AppSettingsRuntime.initialized();
            CompletableFuture<AppRules> concurrent = CompletableFuture.supplyAsync(() -> appRulesOfAGameServer());
            release.countDown();

            assertFalse(initializedDuringTheLoad);
            assertEquals(45, first.get(5, TimeUnit.SECONDS).appSession().returnThresholdMinutes());
            assertEquals(45, concurrent.get(5, TimeUnit.SECONDS).appSession().returnThresholdMinutes());
        }

        @Test
        void loadForGameServer_shouldTakeTheRulesForTheFiles_whenTheFileIsApplied() {
            AppSettingsRuntime.loadForGameServer(config);

            assertTrue(AppSettingsRuntime.rulesFromFile());
            assertFalse(AppSettingsRuntime.loginServer());
        }

        @Test
        void loadForGameServer_shouldNotTakeTheDefaultsForTheFile_whenTheFileIsRejected() throws IOException {
            Files.write(
                    dir.resolve(AppSettingsFile.FILE_NAME),
                    "app.session.history.retention-days=1\n".getBytes(StandardCharsets.UTF_8));

            AppSettingsRuntime.loadForGameServer(config);

            assertSame(AppRules.defaults(), AppSettingsRuntime.rules().current());
            assertFalse(AppSettingsRuntime.rulesFromFile());
        }
    }

    @Nested
    class DefaultsForLoginServer {

        @Test
        void defaultsForLoginServer_shouldStopTheWatcherAndResetTheRules_whenAGameServerLoadRan() {
            AppSettingsRuntime.loadForGameServer(config);
            assertEquals(45, AppSettingsRuntime.rules().current().appSession().returnThresholdMinutes());

            AppSettingsRuntime.defaultsForLoginServer();

            assertSame(AppRules.defaults(), AppSettingsRuntime.rules().current());
            assertFalse(AppSettingsRuntime.watchingForTesting());
            assertTrue(AppSettingsRuntime.initialized());
            assertTrue(AppSettingsRuntime.loginServer());
        }
    }

    @Nested
    class Publication {

        @Test
        void changeListener_shouldRun_whenTheWatcherAppliesTheFile() {
            AtomicInteger runs = new AtomicInteger();
            AppSettingsRuntime.changeListener(runs::incrementAndGet);

            AppSettingsRuntime.loadForGameServer(config);

            assertEquals(1, runs.get());
        }

        @Test
        void snapshot_shouldCarryTheLiveRulesAndTheBuildMoment() {
            AppSettingsRuntime.loadForGameServer(config);
            Instant builtAt = Instant.parse("2026-10-25T12:00:00Z");

            AppSettings actual = AppSettingsRuntime.snapshot(builtAt);

            assertEquals(45, actual.getAppSession().getReturnThresholdMinutes());
            assertEquals(builtAt, actual.getUpdatedAt());
        }
    }

    @Nested
    class ToSettings {

        @Test
        void toSettings_shouldGroupTheSnapshotKeysByDomain() {
            AppRules rules = AppRules.builder()
                    .appSession(s -> s.recentlyLeftGameMinutes(3)
                            .returnThresholdMinutes(40)
                            .restartWindowMinutes(25)
                            .trade(p -> p.startCooldownMinutes(8))
                            .fishing(f -> f.enabled(true)
                                    .spotPool("harbor")
                                    .startCooldownMinutes(20)
                                    .minDurationMinutes(10)
                                    .maxDurationMinutes(240)))
                    .character(c -> c.revive(r -> r.enabled(true))
                            .classChange(cc -> cc.enabled(true))
                            .itemEnchant(ie -> ie.enabled(true)
                                    .attemptFee(f ->
                                            f.enabled(true).itemTemplateId(57L).itemTemplateCount(50_000L)))
                            .itemAttribute(ia -> ia.enabled(true)
                                    .attemptFee(f -> f.itemTemplateId(57L).itemTemplateCount(10_000L)))
                            .itemAugmentation(ia -> ia.enabled(true)
                                    .rollFee(f ->
                                            f.enabled(true).itemTemplateId(57L).itemTemplateCount(20_000L)))
                            .shop(s -> s.enabled(true)
                                    .npcTemplateIds(Arrays.asList(30_047L))
                                    .buyFee(f -> f.enabled(true).percent(2.5).itemTemplateIds(Arrays.asList(57L)))))
                    .chat(c -> c.enabled(true)
                            .onlineSendChannels(EnumSet.of(ChatChannel.WHISPER, ChatChannel.CLAN))
                            .offlineSendChannels(EnumSet.noneOf(ChatChannel.class)))
                    .mail(m -> m.sendFee(
                                    f -> f.enabled(true).itemTemplateId(4037L).itemTemplateCount(2L))
                            .acceptFee(f -> f.itemTemplateId(57L)))
                    .build();

            AppSettings actual = AppSettingsRuntime.toSettings(rules, Instant.parse("2026-10-23T10:00:00Z"));

            AppSettings expected = AppSettings.builder()
                    .appSession(AppSessionSettings.builder()
                            .recentlyLeftGameMinutes(3)
                            .returnThresholdMinutes(40)
                            .restartWindowMinutes(25)
                            .fishing(new FishingSessionSettings(true, 20, 600_000L, 14_400_000L))
                            .trade(new TradeSessionSettings(false, 8))
                            .build())
                    .character(new CharacterSettings(
                            new ReviveSettings(true),
                            new ClassChangeSettings(true),
                            new ItemEnchantSettings(true, new FeeSettings(true, 57L, 50_000L)),
                            new ItemAttributeSettings(true, new FeeSettings(false, 57L, 10_000L)),
                            new ItemAugmentationSettings(true, new FeeSettings(true, 57L, 20_000L)),
                            new ShopSettings(
                                    true,
                                    false,
                                    Arrays.asList(30_047L),
                                    new PercentFeeSettings(true, 2.5, Arrays.asList(57L)))))
                    .chat(new ChatSettings(true, Arrays.asList("WHISPER", "CLAN"), Collections.<String>emptyList()))
                    .mail(new AppMailSettings(new FeeSettings(true, 4037L, 2L), new FeeSettings(false, 57L, null)))
                    .updatedAt(Instant.parse("2026-10-23T10:00:00Z"))
                    .build();
            assertEquals(expected, actual);
        }

        @Test
        void toSettings_shouldCarryEveryGroupOff_whenDefaults() {
            AppSettings actual =
                    AppSettingsRuntime.toSettings(AppRules.defaults(), Instant.parse("2026-10-23T10:00:00Z"));

            assertFalse(actual.getAppSession().getFishing().isEnabled());
            assertFalse(actual.getAppSession().getTrade().isEnabled());
            assertEquals(new ReviveSettings(false), actual.getCharacter().getRevive());
            assertEquals(new ClassChangeSettings(false), actual.getCharacter().getClassChange());
            FeeSettings noFee = new FeeSettings(false, null, null);
            assertEquals(
                    new ItemEnchantSettings(false, noFee), actual.getCharacter().getItemEnchant());
            assertEquals(
                    new ItemAttributeSettings(false, noFee),
                    actual.getCharacter().getItemAttribute());
            assertEquals(
                    new ItemAugmentationSettings(false, noFee),
                    actual.getCharacter().getItemAugmentation());
            assertEquals(
                    new ShopSettings(
                            false,
                            false,
                            Collections.<Long>emptyList(),
                            new PercentFeeSettings(false, null, Collections.<Long>emptyList())),
                    actual.getCharacter().getShop());
            assertEquals(new AppMailSettings(noFee, noFee), actual.getMail());
            assertEquals(
                    new ChatSettings(
                            false,
                            Arrays.asList("WHISPER", "PARTY", "CLAN", "ALLIANCE"),
                            Arrays.asList("WHISPER", "CLAN", "ALLIANCE")),
                    actual.getChat());
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("not released");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
