package app.l2nx.gs.adapter.core.appsettings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.kafka.events.chat.model.ChatChannel;
import app.l2nx.gs.adapter.api.spi.model.appsettings.AppRules;
import app.l2nx.gs.adapter.api.spi.model.appsettings.ReviveTownMode;
import app.l2nx.gs.adapter.api.spi.model.appsettings.SpotOrder;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Properties;
import java.util.TreeSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class AppSettingsFileTest {

    private static final char BACKSLASH = (char) 0x5C;

    private static AppSettingsFile.Result parse(String content) throws IOException {
        return AppSettingsFile.parse(new StringReader(content));
    }

    private static AppRules valid(String content) throws IOException {
        AppSettingsFile.Result result = parse(content);
        assertEquals(Collections.emptyList(), result.errors());
        return result.rules();
    }

    @Nested
    class Parse {

        @Test
        void parse_shouldReturnTheDefaults_whenTheFileIsEmpty() throws IOException {
            assertEquals(AppRules.defaults(), valid(""));
        }

        @Test
        void parse_shouldTypeEveryKey_whenAllAreSet() throws IOException {
            AppRules actual = valid("app.session.phantom.title.text = Gone fishing \n"
                    + "app.session.phantom.title.color=00ff00\n"
                    + "app.session.recently-left-game-minutes=5\n"
                    + "app.session.restart-window-minutes=20\n"
                    + "app.session.return-threshold-minutes=45\n"
                    + "app.session.trade.enabled=true\n"
                    + "app.session.trade.start-cooldown-minutes=0\n"
                    + "app.session.fishing.enabled=true\n"
                    + "app.session.fishing.start-cooldown-minutes=10\n"
                    + "app.session.fishing.min-duration-minutes=60\n"
                    + "app.session.fishing.max-duration-minutes=600\n"
                    + "app.session.fishing.float-distance=200\n"
                    + "app.session.fishing.spot-order=FIRST_FREE\n"
                    + "app.session.fishing.spot-pool=harbor_1\n"
                    + "app.character.revive.enabled=true\n"
                    + "app.character.revive.town.mode=SPOT_POOL\n"
                    + "app.character.revive.town.spot-pool=harbor_1, giran\n"
                    + "app.character.class-change.enabled=true\n"
                    + "app.character.item-enchant.enabled=true\n"
                    + "app.character.item-enchant.attempt-fee.enabled=true\n"
                    + "app.character.item-enchant.attempt-fee.item-template-id= 57 \n"
                    + "app.character.item-enchant.attempt-fee.item-template-count=50000\n"
                    + "app.character.item-attribute.enabled=true\n"
                    + "app.character.item-attribute.attempt-fee.enabled=true\n"
                    + "app.character.item-attribute.attempt-fee.item-template-id=57\n"
                    + "app.character.item-attribute.attempt-fee.item-template-count=10000\n"
                    + "app.character.item-augmentation.enabled=true\n"
                    + "app.character.item-augmentation.candidate-ttl-seconds=120\n"
                    + "app.character.item-augmentation.roll-fee.enabled=true\n"
                    + "app.character.item-augmentation.roll-fee.item-template-id=57\n"
                    + "app.character.item-augmentation.roll-fee.item-template-count=20000\n"
                    + "app.character.shop.enabled=true\n"
                    + "app.character.shop.npc-allowlist=30047, 30081\n"
                    + "app.character.shop.community-board.enabled=true\n"
                    + "app.character.shop.buy-fee.enabled=true\n"
                    + "app.character.shop.buy-fee.percent=2.5\n"
                    + "app.character.shop.buy-fee.item-template-ids=57,4037\n"
                    + "app.mail.send-fee.enabled=true\n"
                    + "app.mail.send-fee.item-template-id=4037\n"
                    + "app.mail.send-fee.item-template-count=1\n"
                    + "app.mail.accept-fee.enabled=false\n"
                    + "app.mail.accept-fee.item-template-id=57\n"
                    + "app.mail.accept-fee.item-template-count=3000000000\n"
                    + "app.chat.enabled=true\n"
                    + "app.chat.online-send-channels=WHISPER, PARTY\n"
                    + "app.chat.offline-send-channels=CLAN\n"
                    + "app.session.restore.batch-size=3\n"
                    + "app.session.restore.batch-pause-millis=250\n"
                    + "app.session.shutdown.result-millis-per-session=40\n"
                    + "app.session.history.retention-days=30\n");

            AppRules expected = AppRules.builder()
                    .appSession(s -> s.recentlyLeftGameMinutes(5)
                            .restartWindowMinutes(20)
                            .returnThresholdMinutes(45)
                            .phantom(p -> p.titleText("Gone fishing").titleColorRgb(0x00FF00))
                            .trade(p -> p.enabled(true).startCooldownMinutes(0))
                            .fishing(f -> f.enabled(true)
                                    .startCooldownMinutes(10)
                                    .minDurationMinutes(60)
                                    .maxDurationMinutes(600)
                                    .floatDistance(200)
                                    .spotOrder(SpotOrder.FIRST_FREE)
                                    .spotPool("harbor_1"))
                            .restore(r -> r.batchSize(3).batchPauseMillis(250))
                            .shutdown(sh -> sh.resultMillisPerSession(40))
                            .history(h -> h.retentionDays(30)))
                    .character(c -> c.revive(r -> r.enabled(true)
                                    .townMode(ReviveTownMode.SPOT_POOL)
                                    .townSpotPools(Arrays.asList("harbor_1", "giran")))
                            .classChange(cc -> cc.enabled(true))
                            .itemEnchant(ie -> ie.enabled(true)
                                    .attemptFee(f ->
                                            f.enabled(true).itemTemplateId(57L).itemTemplateCount(50_000L)))
                            .itemAttribute(ia -> ia.enabled(true)
                                    .attemptFee(f ->
                                            f.enabled(true).itemTemplateId(57L).itemTemplateCount(10_000L)))
                            .itemAugmentation(ia -> ia.enabled(true)
                                    .candidateTtlSeconds(120)
                                    .rollFee(f ->
                                            f.enabled(true).itemTemplateId(57L).itemTemplateCount(20_000L)))
                            .shop(s -> s.enabled(true)
                                    .npcTemplateIds(Arrays.asList(30_047L, 30_081L))
                                    .communityBoard(true)
                                    .buyFee(f ->
                                            f.enabled(true).percent(2.5).itemTemplateIds(Arrays.asList(57L, 4037L)))))
                    .chat(c -> c.enabled(true)
                            .onlineSendChannels(EnumSet.of(ChatChannel.PARTY, ChatChannel.WHISPER))
                            .offlineSendChannels(EnumSet.of(ChatChannel.CLAN)))
                    .mail(m -> m.sendFee(
                                    f -> f.enabled(true).itemTemplateId(4037L).itemTemplateCount(1L))
                            .acceptFee(f -> f.itemTemplateId(57L).itemTemplateCount(3_000_000_000L)))
                    .build();
            assertEquals(expected, actual);
        }

        @Test
        void parse_shouldKeepCommentsInAnyLanguage_whenReadAsUtf8() throws IOException {
            AppRules actual = valid("# Рыбалка из приложения\napp.session.phantom.title.text=Рыбак\n");

            assertEquals("Рыбак", actual.appSession().phantom().titleText());
        }

        @ParameterizedTest(name = "{0}=''{1}'' is unset")
        @CsvSource({
            "app.session.phantom.title.text, ''",
            "app.session.phantom.title.text, '   '",
            "app.session.fishing.spot-pool, ''",
            "app.character.item-enchant.attempt-fee.item-template-id, ''",
            "app.character.item-attribute.attempt-fee.item-template-count, ''",
            "app.character.item-augmentation.roll-fee.item-template-id, ''",
            "app.mail.send-fee.item-template-count, '  '",
            "app.mail.accept-fee.item-template-id, ''"
        })
        void parse_shouldTreatBlankAsUnset_whenTheKeyIsOptional(String key, String value) throws IOException {
            AppRules actual = valid(key + "=" + value + "\n");

            assertNull(optional(actual, key));
        }

        private Object optional(AppRules rules, String key) {
            switch (key) {
                case "app.session.phantom.title.text":
                    return rules.appSession().phantom().titleText();
                case "app.session.fishing.spot-pool":
                    return rules.appSession().fishing().spotPool();
                case "app.character.item-enchant.attempt-fee.item-template-id":
                    return rules.character().itemEnchant().attemptFee().itemTemplateId();
                case "app.character.item-attribute.attempt-fee.item-template-count":
                    return rules.character().itemAttribute().attemptFee().itemTemplateCount();
                case "app.character.item-augmentation.roll-fee.item-template-id":
                    return rules.character().itemAugmentation().rollFee().itemTemplateId();
                case "app.mail.send-fee.item-template-count":
                    return rules.mail().sendFee().itemTemplateCount();
                case "app.mail.accept-fee.item-template-id":
                    return rules.mail().acceptFee().itemTemplateId();
                default:
                    throw new IllegalArgumentException(key);
            }
        }

        @ParameterizedTest(name = "''{0}'' -> {1}")
        @CsvSource(
                delimiter = '|',
                value = {"''|", "'   '|", "town|town", "' a , b_2 '|a,b_2", "a,b,c|a,b,c"})
        void parse_shouldReadTheReviveSpotPoolsAsAList(String value, String expected) throws IOException {
            List<String> expectedPools =
                    expected == null ? Collections.<String>emptyList() : Arrays.asList(expected.split(","));

            AppRules actual = valid("app.character.revive.town.spot-pool=" + value + "\n");

            assertEquals(expectedPools, actual.character().revive().townSpotPools());
        }

        @ParameterizedTest(name = "{0}=''{1}'' is read-only")
        @CsvSource({
            "app.chat.online-send-channels, ''",
            "app.chat.online-send-channels, '   '",
            "app.chat.offline-send-channels, ''"
        })
        void parse_shouldReadBlankChatChannelsAsNone(String key, String value) throws IOException {
            AppRules actual = valid(key + "=" + value + "\n");

            assertTrue(
                    key.equals("app.chat.online-send-channels")
                            ? actual.chat().onlineSendChannels().isEmpty()
                            : actual.chat().offlineSendChannels().isEmpty());
        }

        @Test
        void parse_shouldSkipALeadingByteOrderMark() throws IOException {
            AppRules actual = valid((char) 0xFEFF + "app.session.return-threshold-minutes=45\n");

            assertEquals(45, actual.appSession().returnThresholdMinutes());
        }

        @Test
        void parse_shouldCountTitleLengthInCodePoints() throws IOException {
            String sixteenEmoji = new String(new char[16]).replace("\0", "🎣");

            assertEquals(
                    sixteenEmoji,
                    valid("app.session.phantom.title.text=" + sixteenEmoji)
                            .appSession()
                            .phantom()
                            .titleText());
        }
    }

    @Nested
    class Validate {

        @ParameterizedTest(name = "{0}={1} -> {2}")
        @CsvSource(
                delimiter = '|',
                quoteCharacter = '"',
                value = {
                    "app.session.phantom.title.text|12345678901234567|app.session.phantom.title.text: longer than 16"
                            + " characters",
                    "app.session.phantom.title.color|FFFF0|app.session.phantom.title.color: expected 6 hex digits RGB,"
                            + " got 'FFFF0'",
                    "app.session.recently-left-game-minutes|61|app.session.recently-left-game-minutes: out of range"
                            + " 0..60: 61",
                    "app.session.restart-window-minutes|-1|app.session.restart-window-minutes: out of range 0..120: -1",
                    "app.session.return-threshold-minutes|x|app.session.return-threshold-minutes: not an integer: 'x'",
                    "app.session.trade.enabled|TRUE|app.session.trade.enabled: expected true or false," + " got 'TRUE'",
                    "app.session.trade.start-cooldown-minutes|1441|app.session.trade.start-cooldown-minutes:"
                            + " out of range 0..1440: 1441",
                    "app.session.trade.start-cooldown-minutes|-1|app.session.trade.start-cooldown-minutes:"
                            + " out of range 0..1440: -1",
                    "app.session.fishing.enabled|yes|app.session.fishing.enabled: expected true or false, got 'yes'",
                    "app.session.fishing.start-cooldown-minutes|1441|app.session.fishing.start-cooldown-minutes: out"
                            + " of range 0..1440: 1441",
                    "app.session.fishing.min-duration-minutes|0|app.session.fishing.min-duration-minutes: less than 1:"
                            + " 0",
                    "app.session.fishing.float-distance|89|app.session.fishing.float-distance: out of range 90..250:"
                            + " 89",
                    "app.session.fishing.spot-order|random|app.session.fishing.spot-order: expected RANDOM or"
                            + " FIRST_FREE, got 'random'",
                    "app.session.fishing.spot-pool|Giran-Harbor|app.session.fishing.spot-pool: expected 1-32"
                            + " characters of a-z, 0-9 and _, got 'Giran-Harbor'",
                    "app.character.revive.enabled|on|app.character.revive.enabled: expected true or false, got 'on'",
                    "app.character.revive.town.mode|native|app.character.revive.town.mode: expected NATIVE or"
                            + " SPOT_POOL, got 'native'",
                    "app.character.revive.town.spot-pool|giran-town|app.character.revive.town.spot-pool: expected"
                            + " comma-separated names of 1-32 characters of a-z, 0-9 and _, got 'giran-town'",
                    "app.character.revive.town.spot-pool|a,,b|app.character.revive.town.spot-pool: expected"
                            + " comma-separated names of 1-32 characters of a-z, 0-9 and _, got ''",
                    "app.character.revive.town.spot-pool|a,|app.character.revive.town.spot-pool: expected"
                            + " comma-separated names of 1-32 characters of a-z, 0-9 and _, got ''",
                    "app.character.revive.town.spot-pool|a, a|app.character.revive.town.spot-pool: 'a' is listed twice",
                    "app.character.class-change.enabled|yes|app.character.class-change.enabled: expected true or"
                            + " false, got 'yes'",
                    "app.chat.enabled|1|app.chat.enabled: expected true or false, got '1'",
                    "app.chat.online-send-channels|clan|app.chat.online-send-channels: expected WHISPER, PARTY, CLAN or"
                            + " ALLIANCE, got 'clan'",
                    "app.chat.online-send-channels|TRADE|app.chat.online-send-channels: expected WHISPER, PARTY, CLAN"
                            + " or ALLIANCE, got 'TRADE'",
                    "app.chat.online-send-channels|UNKNOWN_7|app.chat.online-send-channels: expected WHISPER, PARTY,"
                            + " CLAN or ALLIANCE, got 'UNKNOWN_7'",
                    "app.chat.online-send-channels|CLAN,,PARTY|app.chat.online-send-channels: expected WHISPER, PARTY,"
                            + " CLAN or ALLIANCE, got ''",
                    "app.chat.online-send-channels|CLAN, CLAN|app.chat.online-send-channels: 'CLAN' is listed twice",
                    "app.chat.offline-send-channels|CLAN,PARTY|app.chat.offline-send-channels: PARTY is not available"
                            + " out of game",
                    "app.chat.offline-send-channels|WHISPER,WHISPER|app.chat.offline-send-channels: 'WHISPER' is listed"
                            + " twice",
                    "app.session.restore.batch-size|0|app.session.restore.batch-size: less than 1: 0",
                    "app.session.restore.batch-pause-millis|-5|app.session.restore.batch-pause-millis: less than 0: -5",
                    "app.session.history.retention-days|6|app.session.history.retention-days: less than 7: 6",
                    "app.character.item-augmentation.candidate-ttl-seconds|10|app.character.item-augmentation"
                            + ".candidate-ttl-seconds: out of range 30..3600: 10",
                    "app.character.item-augmentation.candidate-ttl-seconds|3601|app.character.item-augmentation"
                            + ".candidate-ttl-seconds: out of range 30..3600: 3601",
                    "app.character.item-enchant.attempt-fee.enabled|yes|app.character.item-enchant.attempt-fee.enabled:"
                            + " expected true or false, got 'yes'",
                    "app.character.item-enchant.attempt-fee.item-template-id|0|app.character.item-enchant.attempt-fee"
                            + ".item-template-id: less than 1: 0",
                    "app.character.shop.npc-allowlist|30047,30047|app.character.shop.npc-allowlist: '30047' is listed"
                            + " twice",
                    "app.character.shop.npc-allowlist|30047,|app.character.shop.npc-allowlist: expected comma-separated"
                            + " template ids, got ''",
                    "app.character.shop.buy-fee.item-template-ids|adena|app.character.shop.buy-fee.item-template-ids:"
                            + " not an integer: 'adena'",
                    "app.character.shop.buy-fee.percent|0|app.character.shop.buy-fee.percent: expected 0.1 to 100 in steps"
                            + " of 0.1, got '0'",
                    "app.character.shop.buy-fee.percent|2.55|app.character.shop.buy-fee.percent: expected 0.1 to 100 in"
                            + " steps of 0.1, got '2.55'",
                    "app.character.shop.buy-fee.percent|100.1|app.character.shop.buy-fee.percent: expected 0.1 to 100 in"
                            + " steps of 0.1, got '100.1'",
                    "app.mail.send-fee.item-template-count|-5|app.mail.send-fee.item-template-count: less than 1: -5",
                    "app.mail.send-fee.item-template-id|2147483648|app.mail.send-fee.item-template-id: more than"
                            + " 2147483647: 2147483648",
                    "app.mail.accept-fee.item-template-id|57a|app.mail.accept-fee.item-template-id: not an integer:"
                            + " '57a'",
                    "app.mail.accept-fee.item-template-count|99999999999999999999|app.mail.accept-fee"
                            + ".item-template-count: not an integer: '99999999999999999999'"
                })
        void parse_shouldRejectTheFile_whenAValueIsInvalid(String key, String value, String expected)
                throws IOException {
            AppSettingsFile.Result actual = parse(key + "=" + value + "\n");

            assertNull(actual.rules());
            assertEquals(Collections.singletonList(expected), actual.errors());
        }

        @Test
        void parse_shouldRejectTheFile_whenAnEscapeIsMalformed() throws IOException {
            AppSettingsFile.Result actual = parse("app.session.phantom.title.text=" + BACKSLASH + "u12\n");

            assertNull(actual.rules());
            assertEquals(1, actual.errors().size());
            assertTrue(
                    actual.errors().get(0).startsWith("the file cannot be parsed: "),
                    actual.errors().get(0));
        }

        @Test
        void parse_shouldRejectTheFile_whenAKeyIsUnknown() throws IOException {
            AppSettingsFile.Result actual = parse("app.session.fishing.enabeld=true\n");

            assertNull(actual.rules());
            assertEquals(Collections.singletonList("app.session.fishing.enabeld: unknown key"), actual.errors());
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(
                strings = {
                    "app.session.recent-logout-minutes=2",
                    "app.fishing.enabled=false",
                    "app.private-store.enabled=false",
                    "app.session.private-store.enabled=false",
                    "app.phantom.title.text=l2nx.app",
                    "app.restore.batch-size=10",
                    "app.history.retention-days=90",
                    "app.shutdown.result-millis-per-session=20",
                    "app.revive.enabled=true"
                })
        void parse_shouldRejectTheFile_whenAKeyOfTheOldCatalogIsLeft(String line) throws IOException {
            AppSettingsFile.Result actual = parse(line + "\n");

            assertNull(actual.rules());
            assertEquals(
                    Collections.singletonList(line.substring(0, line.indexOf('=')) + ": unknown key"), actual.errors());
        }

        @Test
        void parse_shouldRejectTheFile_whenMaxDurationIsBelowMin() throws IOException {
            AppSettingsFile.Result actual =
                    parse("app.session.fishing.min-duration-minutes=60\napp.session.fishing.max-duration-minutes=59\n");

            assertEquals(
                    Collections.singletonList("app.session.fishing.max-duration-minutes: less than"
                            + " app.session.fishing.min-duration-minutes (60)"),
                    actual.errors());
        }

        @Test
        void parse_shouldRejectTheFile_whenFishingIsEnabledWithoutASpotPool() throws IOException {
            AppSettingsFile.Result actual = parse("app.session.fishing.enabled=true\n");

            assertEquals(
                    Collections.singletonList(
                            "app.session.fishing.enabled: true requires app.session.fishing.spot-pool"),
                    actual.errors());
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(
                delimiter = '|',
                value = {
                    "app.character.item-enchant.attempt-fee|",
                    "app.character.item-attribute.attempt-fee|app.character.item-attribute.attempt-fee.item-template-id=57",
                    "app.character.item-augmentation.roll-fee|app.character.item-augmentation.roll-fee.item-template-count=1",
                    "app.mail.send-fee|app.mail.send-fee.item-template-id=57",
                    "app.mail.accept-fee|app.mail.accept-fee.item-template-count=1"
                })
        void parse_shouldRejectTheFile_whenAFeeIsEnabledWithoutItsValues(String prefix, String value)
                throws IOException {
            AppSettingsFile.Result actual = parse(prefix + ".enabled=true\n" + (value == null ? "" : value + "\n"));

            assertNull(actual.rules());
            assertEquals(
                    Collections.singletonList(prefix + ".enabled: true requires " + prefix + ".item-template-id and "
                            + prefix + ".item-template-count"),
                    actual.errors());
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(
                strings = {
                    "app.character.shop.buy-fee.percent=\napp.character.shop.buy-fee.item-template-ids=57",
                    "app.character.shop.buy-fee.percent=5"
                })
        void parse_shouldRejectTheFile_whenTheShopFeeIsEnabledWithoutItsValues(String values) throws IOException {
            AppSettingsFile.Result actual = parse("app.character.shop.buy-fee.enabled=true\n" + values + "\n");

            assertNull(actual.rules());
            assertEquals(
                    Collections.singletonList("app.character.shop.buy-fee.enabled: true requires"
                            + " app.character.shop.buy-fee.percent and app.character.shop.buy-fee.item-template-ids"),
                    actual.errors());
        }

        @Test
        void parse_shouldReportOnlyTheValueError_whenAnEnabledFeeHasAnInvalidValue() throws IOException {
            AppSettingsFile.Result actual = parse("app.mail.send-fee.enabled=true\n"
                    + "app.mail.send-fee.item-template-id=0\n"
                    + "app.mail.send-fee.item-template-count=1\n");

            assertEquals(
                    Collections.singletonList("app.mail.send-fee.item-template-id: less than 1: 0"), actual.errors());
        }

        @Test
        void parse_shouldRejectTheFile_whenReviveSpotPoolModeHasNoPool() throws IOException {
            AppSettingsFile.Result actual =
                    parse("app.character.revive.town.mode=SPOT_POOL\napp.character.revive.town.spot-pool= \n");

            assertNull(actual.rules());
            assertEquals(
                    Collections.singletonList(
                            "app.character.revive.town.mode: SPOT_POOL requires app.character.revive.town.spot-pool"),
                    actual.errors());
        }

        @Test
        void parse_shouldReportOnlyThePoolError_whenReviveSpotPoolModeHasAnInvalidPool() throws IOException {
            AppSettingsFile.Result actual =
                    parse("app.character.revive.town.mode=SPOT_POOL\napp.character.revive.town.spot-pool=A\n");

            assertEquals(
                    Collections.singletonList(
                            "app.character.revive.town.spot-pool: expected comma-separated names of 1-32"
                                    + " characters of a-z, 0-9 and _, got 'A'"),
                    actual.errors());
        }

        @Test
        void parse_shouldReportEveryProblemOnce_whenSeveralKeysAreBad() throws IOException {
            AppSettingsFile.Result actual = parse("app.session.restore.batch-size=0\n"
                    + "app.session.fishing.min-duration-minutes=x\n"
                    + "app.session.fishing.max-duration-minutes=10\n"
                    + "zz.unknown=1\n"
                    + "aa.unknown=1\n");

            List<String> expected = Arrays.asList(
                    "app.session.fishing.min-duration-minutes: not an integer: 'x'",
                    "app.session.restore.batch-size: less than 1: 0",
                    "aa.unknown: unknown key",
                    "zz.unknown: unknown key");
            assertEquals(expected, actual.errors());
        }
    }

    @Nested
    class ReferenceFile {

        // Gradle runs tests with the module directory as the working directory.
        private final Path reference =
                Paths.get("").toAbsolutePath().getParent().resolve(AppSettingsFile.FILE_NAME);

        @Test
        void referenceFile_shouldSetEveryCatalogKeyToItsDefault() throws IOException {
            Properties lines = new Properties();
            try (Reader reader = Files.newBufferedReader(reference, StandardCharsets.UTF_8)) {
                lines.load(reader);
            }
            List<String> catalog = new ArrayList<String>();
            for (AppSettingsCatalog.Key key : AppSettingsCatalog.all()) {
                catalog.add(key.name);
            }

            try (Reader reader = Files.newBufferedReader(reference, StandardCharsets.UTF_8)) {
                assertEquals(AppRules.defaults(), valid(reader));
            }
            assertEquals(new TreeSet<String>(catalog), new TreeSet<String>(lines.stringPropertyNames()));
        }

        private AppRules valid(Reader reader) throws IOException {
            AppSettingsFile.Result result = AppSettingsFile.parse(reader);
            assertEquals(Collections.emptyList(), result.errors());
            return result.rules();
        }
    }

    @Nested
    class Location {

        @ParameterizedTest(name = "{0} -> {1}")
        @CsvSource({
            "conf/server/custom.properties, conf/server/l2nx-app.properties",
            "l2nx.properties, l2nx-app.properties"
        })
        void location_shouldSitNextToTheConfigFile(String configFile, String expected) {
            assertEquals(Paths.get(expected), AppSettingsFile.location(Paths.get(configFile)));
        }
    }

    @Nested
    class Diff {

        @Test
        void diff_shouldListOnlyTheChangedKeysInTheFilesNotation() {
            AppRules before = AppRules.defaults();
            AppRules after = before.toBuilder()
                    .appSession(s -> s.returnThresholdMinutes(45)
                            .phantom(p -> p.titleColorRgb(0x00FF00))
                            .fishing(f -> f.enabled(true).spotPool("harbor")))
                    .character(c -> c.revive(r -> r.townMode(ReviveTownMode.SPOT_POOL)
                                    .townSpotPools(Arrays.asList("harbor", "giran")))
                            .classChange(cc -> cc.enabled(true))
                            .itemEnchant(ie -> ie.enabled(true)
                                    .attemptFee(f ->
                                            f.enabled(true).itemTemplateId(57L).itemTemplateCount(50_000L)))
                            .itemAttribute(ia -> ia.enabled(true))
                            .itemAugmentation(ia -> ia.enabled(true).candidateTtlSeconds(120)))
                    .chat(c -> c.enabled(true).offlineSendChannels(EnumSet.noneOf(ChatChannel.class)))
                    .mail(m -> m.acceptFee(f -> f.itemTemplateCount(2L)))
                    .build();

            List<String> actual = AppSettingsCatalog.diff(before, after);

            assertEquals(
                    Arrays.asList(
                            "app.session.return-threshold-minutes: 30 -> 45",
                            "app.session.phantom.title.color: FFFF00 -> 00FF00",
                            "app.session.fishing.enabled: false -> true",
                            "app.session.fishing.spot-pool: <unset> -> harbor",
                            "app.character.revive.town.mode: NATIVE -> SPOT_POOL",
                            "app.character.revive.town.spot-pool: <unset> -> harbor,giran",
                            "app.character.class-change.enabled: false -> true",
                            "app.character.item-enchant.enabled: false -> true",
                            "app.character.item-enchant.attempt-fee.enabled: false -> true",
                            "app.character.item-enchant.attempt-fee.item-template-id: <unset> -> 57",
                            "app.character.item-enchant.attempt-fee.item-template-count: <unset> -> 50000",
                            "app.character.item-attribute.enabled: false -> true",
                            "app.character.item-augmentation.enabled: false -> true",
                            "app.character.item-augmentation.candidate-ttl-seconds: 300 -> 120",
                            "app.chat.enabled: false -> true",
                            "app.chat.offline-send-channels: WHISPER,CLAN,ALLIANCE -> <none>",
                            "app.mail.accept-fee.item-template-count: <unset> -> 2"),
                    actual);
        }

        @Test
        void diff_shouldBeEmpty_whenNothingChanged() {
            assertTrue(AppSettingsCatalog.diff(
                            AppRules.defaults(), AppRules.builder().build())
                    .isEmpty());
        }
    }
}
