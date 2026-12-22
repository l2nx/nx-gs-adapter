package app.l2nx.gs.adapter.core.appsettings;

import app.l2nx.gs.adapter.api.Vocabularies;
import app.l2nx.gs.adapter.api.kafka.events.chat.model.ChatChannel;
import app.l2nx.gs.adapter.api.spi.model.appsettings.AppRules;
import app.l2nx.gs.adapter.api.spi.model.appsettings.AppSessionRules;
import app.l2nx.gs.adapter.api.spi.model.appsettings.FeeRules;
import app.l2nx.gs.adapter.api.spi.model.appsettings.FishingSessionRules;
import app.l2nx.gs.adapter.api.spi.model.appsettings.HistoryRules;
import app.l2nx.gs.adapter.api.spi.model.appsettings.ItemAugmentationRules;
import app.l2nx.gs.adapter.api.spi.model.appsettings.PercentFeeRules;
import app.l2nx.gs.adapter.api.spi.model.appsettings.PhantomRules;
import app.l2nx.gs.adapter.api.spi.model.appsettings.RestoreRules;
import app.l2nx.gs.adapter.api.spi.model.appsettings.ReviveTownMode;
import app.l2nx.gs.adapter.api.spi.model.appsettings.ShutdownRules;
import app.l2nx.gs.adapter.api.spi.model.appsettings.SpotOrder;
import app.l2nx.gs.adapter.api.spi.model.appsettings.TradeSessionRules;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

final class AppSettingsCatalog {

    static final String RECENTLY_LEFT_GAME_MINUTES = "app.session.recently-left-game-minutes";
    static final String RESTART_WINDOW_MINUTES = "app.session.restart-window-minutes";
    static final String RETURN_THRESHOLD_MINUTES = "app.session.return-threshold-minutes";
    static final String PHANTOM_TITLE_TEXT = "app.session.phantom.title.text";
    static final String PHANTOM_TITLE_COLOR = "app.session.phantom.title.color";
    static final String TRADE_ENABLED = "app.session.trade.enabled";
    static final String TRADE_START_COOLDOWN_MINUTES = "app.session.trade.start-cooldown-minutes";
    static final String FISHING_ENABLED = "app.session.fishing.enabled";
    static final String FISHING_START_COOLDOWN_MINUTES = "app.session.fishing.start-cooldown-minutes";
    static final String FISHING_MIN_DURATION_MINUTES = "app.session.fishing.min-duration-minutes";
    static final String FISHING_MAX_DURATION_MINUTES = "app.session.fishing.max-duration-minutes";
    static final String FISHING_FLOAT_DISTANCE = "app.session.fishing.float-distance";
    static final String FISHING_SPOT_ORDER = "app.session.fishing.spot-order";
    static final String FISHING_SPOT_POOL = "app.session.fishing.spot-pool";
    static final String RESTORE_BATCH_SIZE = "app.session.restore.batch-size";
    static final String RESTORE_BATCH_PAUSE_MILLIS = "app.session.restore.batch-pause-millis";
    static final String SHUTDOWN_RESULT_MILLIS_PER_SESSION = "app.session.shutdown.result-millis-per-session";
    static final String HISTORY_RETENTION_DAYS = "app.session.history.retention-days";
    static final String REVIVE_ENABLED = "app.character.revive.enabled";
    static final String REVIVE_TOWN_MODE = "app.character.revive.town.mode";
    static final String REVIVE_TOWN_SPOT_POOL = "app.character.revive.town.spot-pool";
    static final String CLASS_CHANGE_ENABLED = "app.character.class-change.enabled";
    static final String ITEM_ENCHANT_ENABLED = "app.character.item-enchant.enabled";
    static final String ITEM_ATTRIBUTE_ENABLED = "app.character.item-attribute.enabled";
    static final String ITEM_AUGMENTATION_ENABLED = "app.character.item-augmentation.enabled";
    static final String ITEM_AUGMENTATION_CANDIDATE_TTL_SECONDS =
            "app.character.item-augmentation.candidate-ttl-seconds";
    static final String SHOP_ENABLED = "app.character.shop.enabled";
    static final String SHOP_NPC_ALLOWLIST = "app.character.shop.npc-allowlist";
    static final String SHOP_COMMUNITY_BOARD_ENABLED = "app.character.shop.community-board.enabled";
    static final String SHOP_BUY_FEE_ENABLED = "app.character.shop.buy-fee.enabled";
    static final String SHOP_BUY_FEE_PERCENT = "app.character.shop.buy-fee.percent";
    static final String SHOP_BUY_FEE_ITEM_TEMPLATE_IDS = "app.character.shop.buy-fee.item-template-ids";
    static final String CHAT_ENABLED = "app.chat.enabled";
    static final String CHAT_ONLINE_SEND_CHANNELS = "app.chat.online-send-channels";
    static final String CHAT_OFFLINE_SEND_CHANNELS = "app.chat.offline-send-channels";

    static final Fee ITEM_ENCHANT_ATTEMPT_FEE = new Fee(
            "app.character.item-enchant.attempt-fee",
            r -> r.character().itemEnchant().attemptFee(),
            (b, change) -> b.character(c -> c.itemEnchant(ie -> ie.attemptFee(change))));
    static final Fee ITEM_ATTRIBUTE_ATTEMPT_FEE = new Fee(
            "app.character.item-attribute.attempt-fee",
            r -> r.character().itemAttribute().attemptFee(),
            (b, change) -> b.character(c -> c.itemAttribute(ia -> ia.attemptFee(change))));
    static final Fee ITEM_AUGMENTATION_ROLL_FEE = new Fee(
            "app.character.item-augmentation.roll-fee",
            r -> r.character().itemAugmentation().rollFee(),
            (b, change) -> b.character(c -> c.itemAugmentation(ia -> ia.rollFee(change))));
    static final Fee MAIL_SEND_FEE =
            new Fee("app.mail.send-fee", r -> r.mail().sendFee(), (b, change) -> b.mail(m -> m.sendFee(change)));
    static final Fee MAIL_ACCEPT_FEE =
            new Fee("app.mail.accept-fee", r -> r.mail().acceptFee(), (b, change) -> b.mail(m -> m.acceptFee(change)));

    static final String UNSET = "<unset>";
    /** An empty list that is a value of its own, not a fallback to a default. */
    static final String NONE = "<none>";

    private static final Pattern RGB_HEX = Pattern.compile("[0-9A-Fa-f]{6}");

    private static final Pattern PERCENT = Pattern.compile("[0-9]{1,3}(?:\\.[0-9])?");

    private static final Set<ChatChannel> SENDABLE_FROM_APP = sendableFromApp();

    private static final Map<String, Key> KEYS = keys();

    private AppSettingsCatalog() {}

    static boolean contains(String name) {
        return KEYS.containsKey(name);
    }

    static Iterable<Key> all() {
        return KEYS.values();
    }

    static List<Fee> fees() {
        return Arrays.asList(
                ITEM_ENCHANT_ATTEMPT_FEE,
                ITEM_ATTRIBUTE_ATTEMPT_FEE,
                ITEM_AUGMENTATION_ROLL_FEE,
                MAIL_SEND_FEE,
                MAIL_ACCEPT_FEE);
    }

    static List<String> diff(AppRules before, AppRules after) {
        List<String> changes = new ArrayList<String>();
        for (Key key : KEYS.values()) {
            String was = key.render(before);
            String now = key.render(after);
            if (!was.equals(now)) {
                changes.add(key.name + ": " + was + " -> " + now);
            }
        }
        return changes;
    }

    interface Renderer {
        String render(AppRules rules);
    }

    interface Applier {
        /** @throws InvalidValueException with the reason the log shows after the key */
        void apply(String trimmed, AppRules.Builder builder);
    }

    static final class Key {
        final String name;
        private final Renderer renderer;
        private final Applier applier;

        private Key(String name, Renderer renderer, Applier applier) {
            this.name = name;
            this.renderer = renderer;
            this.applier = applier;
        }

        String render(AppRules rules) {
            return renderer.render(rules);
        }

        void apply(String trimmed, AppRules.Builder builder) {
            applier.apply(trimmed, builder);
        }
    }

    static final class Fee {
        final String enabledKey;
        final String itemTemplateIdKey;
        final String itemTemplateCountKey;
        private final Function<AppRules, FeeRules> rules;
        private final BiConsumer<AppRules.Builder, Consumer<FeeRules.Builder>> change;

        private Fee(
                String prefix,
                Function<AppRules, FeeRules> rules,
                BiConsumer<AppRules.Builder, Consumer<FeeRules.Builder>> change) {
            this.enabledKey = prefix + ".enabled";
            this.itemTemplateIdKey = prefix + ".item-template-id";
            this.itemTemplateCountKey = prefix + ".item-template-count";
            this.rules = rules;
            this.change = change;
        }

        private void putKeys(Map<String, Key> keys) {
            put(
                    keys,
                    enabledKey,
                    r -> String.valueOf(rules.apply(r).enabled()),
                    (raw, b) -> change.accept(b, f -> f.enabled(bool(raw))));
            put(
                    keys,
                    itemTemplateIdKey,
                    r -> orUnset(rules.apply(r).itemTemplateId()),
                    (raw, b) -> change.accept(b, f -> f.itemTemplateId(templateId(raw))));
            put(
                    keys,
                    itemTemplateCountKey,
                    r -> orUnset(rules.apply(r).itemTemplateCount()),
                    (raw, b) -> change.accept(b, f -> f.itemTemplateCount(positiveLong(raw))));
        }
    }

    static final class InvalidValueException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        InvalidValueException(String reason) {
            super(reason, null, false, false);
        }
    }

    /** In the reference file's order, which the change log keeps. */
    private static Map<String, Key> keys() {
        Map<String, Key> keys = new LinkedHashMap<String, Key>();
        put(
                keys,
                RECENTLY_LEFT_GAME_MINUTES,
                r -> String.valueOf(r.appSession().recentlyLeftGameMinutes()),
                (raw, b) -> b.appSession(
                        s -> s.recentlyLeftGameMinutes(intIn(raw, AppSessionRules.RECENTLY_LEFT_GAME_MINUTES))));
        put(
                keys,
                RESTART_WINDOW_MINUTES,
                r -> String.valueOf(r.appSession().restartWindowMinutes()),
                (raw, b) ->
                        b.appSession(s -> s.restartWindowMinutes(intIn(raw, AppSessionRules.RESTART_WINDOW_MINUTES))));
        put(
                keys,
                RETURN_THRESHOLD_MINUTES,
                r -> String.valueOf(r.appSession().returnThresholdMinutes()),
                (raw, b) -> b.appSession(
                        s -> s.returnThresholdMinutes(intIn(raw, AppSessionRules.RETURN_THRESHOLD_MINUTES))));
        put(
                keys,
                PHANTOM_TITLE_TEXT,
                r -> orUnset(r.appSession().phantom().titleText()),
                (raw, b) -> b.appSession(s -> s.phantom(p -> p.titleText(titleText(raw)))));
        put(
                keys,
                PHANTOM_TITLE_COLOR,
                r -> String.format("%06X", r.appSession().phantom().titleColorRgb()),
                (raw, b) -> b.appSession(s -> s.phantom(p -> p.titleColorRgb(rgb(raw)))));
        put(
                keys,
                TRADE_ENABLED,
                r -> String.valueOf(r.appSession().trade().enabled()),
                (raw, b) -> b.appSession(s -> s.trade(p -> p.enabled(bool(raw)))));
        put(
                keys,
                TRADE_START_COOLDOWN_MINUTES,
                r -> String.valueOf(r.appSession().trade().startCooldownMinutes()),
                (raw, b) -> b.appSession(s ->
                        s.trade(p -> p.startCooldownMinutes(intIn(raw, TradeSessionRules.START_COOLDOWN_MINUTES)))));
        put(
                keys,
                FISHING_ENABLED,
                r -> String.valueOf(r.appSession().fishing().enabled()),
                (raw, b) -> b.appSession(s -> s.fishing(f -> f.enabled(bool(raw)))));
        put(
                keys,
                FISHING_START_COOLDOWN_MINUTES,
                r -> String.valueOf(r.appSession().fishing().startCooldownMinutes()),
                (raw, b) -> b.appSession(s -> s.fishing(
                        f -> f.startCooldownMinutes(intIn(raw, FishingSessionRules.START_COOLDOWN_MINUTES)))));
        put(
                keys,
                FISHING_MIN_DURATION_MINUTES,
                r -> String.valueOf(r.appSession().fishing().minDurationMinutes()),
                (raw, b) -> b.appSession(
                        s -> s.fishing(f -> f.minDurationMinutes(intIn(raw, FishingSessionRules.DURATION_MINUTES)))));
        put(
                keys,
                FISHING_MAX_DURATION_MINUTES,
                r -> String.valueOf(r.appSession().fishing().maxDurationMinutes()),
                (raw, b) -> b.appSession(
                        s -> s.fishing(f -> f.maxDurationMinutes(intIn(raw, FishingSessionRules.DURATION_MINUTES)))));
        put(
                keys,
                FISHING_FLOAT_DISTANCE,
                r -> String.valueOf(r.appSession().fishing().floatDistance()),
                (raw, b) -> b.appSession(
                        s -> s.fishing(f -> f.floatDistance(intIn(raw, FishingSessionRules.FLOAT_DISTANCE)))));
        put(
                keys,
                FISHING_SPOT_ORDER,
                r -> r.appSession().fishing().spotOrder().name(),
                (raw, b) -> b.appSession(s -> s.fishing(f -> f.spotOrder(token(SpotOrder.class, raw)))));
        put(
                keys,
                FISHING_SPOT_POOL,
                r -> orUnset(r.appSession().fishing().spotPool()),
                (raw, b) -> b.appSession(s -> s.fishing(f -> f.spotPool(spotPool(raw)))));
        put(
                keys,
                RESTORE_BATCH_SIZE,
                r -> String.valueOf(r.appSession().restore().batchSize()),
                (raw, b) -> b.appSession(s -> s.restore(rs -> rs.batchSize(intIn(raw, RestoreRules.BATCH_SIZE)))));
        put(
                keys,
                RESTORE_BATCH_PAUSE_MILLIS,
                r -> String.valueOf(r.appSession().restore().batchPauseMillis()),
                (raw, b) -> b.appSession(
                        s -> s.restore(rs -> rs.batchPauseMillis(intIn(raw, RestoreRules.BATCH_PAUSE_MILLIS)))));
        put(
                keys,
                SHUTDOWN_RESULT_MILLIS_PER_SESSION,
                r -> String.valueOf(r.appSession().shutdown().resultMillisPerSession()),
                (raw, b) -> b.appSession(s -> s.shutdown(
                        sh -> sh.resultMillisPerSession(intIn(raw, ShutdownRules.RESULT_MILLIS_PER_SESSION)))));
        put(
                keys,
                HISTORY_RETENTION_DAYS,
                r -> String.valueOf(r.appSession().history().retentionDays()),
                (raw, b) ->
                        b.appSession(s -> s.history(h -> h.retentionDays(intIn(raw, HistoryRules.RETENTION_DAYS)))));
        put(
                keys,
                REVIVE_ENABLED,
                r -> String.valueOf(r.character().revive().enabled()),
                (raw, b) -> b.character(c -> c.revive(rv -> rv.enabled(bool(raw)))));
        put(
                keys,
                REVIVE_TOWN_MODE,
                r -> r.character().revive().townMode().name(),
                (raw, b) -> b.character(c -> c.revive(rv -> rv.townMode(token(ReviveTownMode.class, raw)))));
        put(
                keys,
                REVIVE_TOWN_SPOT_POOL,
                r -> r.character().revive().townSpotPools().isEmpty()
                        ? UNSET
                        : String.join(",", r.character().revive().townSpotPools()),
                (raw, b) -> b.character(c -> c.revive(rv -> rv.townSpotPools(spotPools(raw)))));
        put(
                keys,
                CLASS_CHANGE_ENABLED,
                r -> String.valueOf(r.character().classChange().enabled()),
                (raw, b) -> b.character(c -> c.classChange(cc -> cc.enabled(bool(raw)))));
        put(
                keys,
                ITEM_ENCHANT_ENABLED,
                r -> String.valueOf(r.character().itemEnchant().enabled()),
                (raw, b) -> b.character(c -> c.itemEnchant(ie -> ie.enabled(bool(raw)))));
        ITEM_ENCHANT_ATTEMPT_FEE.putKeys(keys);
        put(
                keys,
                ITEM_ATTRIBUTE_ENABLED,
                r -> String.valueOf(r.character().itemAttribute().enabled()),
                (raw, b) -> b.character(c -> c.itemAttribute(ia -> ia.enabled(bool(raw)))));
        ITEM_ATTRIBUTE_ATTEMPT_FEE.putKeys(keys);
        put(
                keys,
                ITEM_AUGMENTATION_ENABLED,
                r -> String.valueOf(r.character().itemAugmentation().enabled()),
                (raw, b) -> b.character(c -> c.itemAugmentation(ia -> ia.enabled(bool(raw)))));
        put(
                keys,
                ITEM_AUGMENTATION_CANDIDATE_TTL_SECONDS,
                r -> String.valueOf(
                        r.character().itemAugmentation().candidateTtl().getSeconds()),
                (raw, b) -> b.character(c -> c.itemAugmentation(
                        ia -> ia.candidateTtlSeconds(intIn(raw, ItemAugmentationRules.CANDIDATE_TTL_SECONDS)))));
        ITEM_AUGMENTATION_ROLL_FEE.putKeys(keys);
        put(
                keys,
                SHOP_ENABLED,
                r -> String.valueOf(r.character().shop().enabled()),
                (raw, b) -> b.character(c -> c.shop(s -> s.enabled(bool(raw)))));
        put(
                keys,
                SHOP_NPC_ALLOWLIST,
                r -> templateIds(r.character().shop().npcTemplateIds(), NONE),
                (raw, b) -> b.character(c -> c.shop(s -> s.npcTemplateIds(templateIds(raw)))));
        put(
                keys,
                SHOP_COMMUNITY_BOARD_ENABLED,
                r -> String.valueOf(r.character().shop().communityBoard()),
                (raw, b) -> b.character(c -> c.shop(s -> s.communityBoard(bool(raw)))));
        put(
                keys,
                SHOP_BUY_FEE_ENABLED,
                r -> String.valueOf(r.character().shop().buyFee().enabled()),
                (raw, b) -> b.character(c -> c.shop(s -> s.buyFee(f -> f.enabled(bool(raw))))));
        put(
                keys,
                SHOP_BUY_FEE_PERCENT,
                r -> orUnset(r.character().shop().buyFee().percent()),
                (raw, b) -> b.character(c -> c.shop(s -> s.buyFee(f -> f.percent(percent(raw))))));
        put(
                keys,
                SHOP_BUY_FEE_ITEM_TEMPLATE_IDS,
                r -> templateIds(r.character().shop().buyFee().itemTemplateIds(), UNSET),
                (raw, b) -> b.character(c -> c.shop(s -> s.buyFee(f -> f.itemTemplateIds(templateIds(raw))))));
        put(keys, CHAT_ENABLED, r -> String.valueOf(r.chat().enabled()), (raw, b) -> b.chat(c -> c.enabled(bool(raw))));
        put(
                keys,
                CHAT_ONLINE_SEND_CHANNELS,
                r -> channels(r.chat().onlineSendChannels()),
                (raw, b) -> b.chat(c -> c.onlineSendChannels(chatChannels(raw, false))));
        put(
                keys,
                CHAT_OFFLINE_SEND_CHANNELS,
                r -> channels(r.chat().offlineSendChannels()),
                (raw, b) -> b.chat(c -> c.offlineSendChannels(chatChannels(raw, true))));
        MAIL_SEND_FEE.putKeys(keys);
        MAIL_ACCEPT_FEE.putKeys(keys);
        return Collections.unmodifiableMap(keys);
    }

    private static void put(Map<String, Key> keys, String name, Renderer renderer, Applier applier) {
        keys.put(name, new Key(name, renderer, applier));
    }

    private static String orUnset(@Nullable Object value) {
        return value == null ? UNSET : value.toString();
    }

    /** Blank is unset: the character keeps its own title. */
    private static @Nullable String titleText(String raw) {
        if (raw.isEmpty()) {
            return null;
        }
        if (raw.codePointCount(0, raw.length()) > PhantomRules.TITLE_MAX_CODE_POINTS) {
            throw new InvalidValueException("longer than " + PhantomRules.TITLE_MAX_CODE_POINTS + " characters");
        }
        return raw;
    }

    private static @Nullable String spotPool(String raw) {
        if (raw.isEmpty()) {
            return null;
        }
        if (!AppRules.isSpotPoolName(raw)) {
            throw new InvalidValueException("expected 1-32 characters of a-z, 0-9 and _, got '" + raw + "'");
        }
        return raw;
    }

    static List<String> spotPools(String raw) {
        if (raw.isEmpty()) {
            return Collections.emptyList();
        }
        Set<String> pools = new LinkedHashSet<String>();
        for (String part : raw.split(",", -1)) {
            String pool = part.trim();
            if (!AppRules.isSpotPoolName(pool)) {
                throw new InvalidValueException(
                        "expected comma-separated names of 1-32 characters of a-z, 0-9 and _, got '" + pool + "'");
            }
            if (!pools.add(pool)) {
                throw new InvalidValueException("'" + pool + "' is listed twice");
            }
        }
        return new ArrayList<String>(pools);
    }

    static List<Long> templateIds(String raw) {
        if (raw.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> ids = new LinkedHashSet<Long>();
        for (String part : raw.split(",", -1)) {
            Long id = templateId(part.trim());
            if (id == null) {
                throw new InvalidValueException("expected comma-separated template ids, got ''");
            }
            if (!ids.add(id)) {
                throw new InvalidValueException("'" + id + "' is listed twice");
            }
        }
        return new ArrayList<Long>(ids);
    }

    private static String templateIds(List<Long> ids, String empty) {
        return ids.isEmpty() ? empty : ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    static @Nullable Double percent(String raw) {
        if (raw.isEmpty()) {
            return null;
        }
        // The pattern keeps out what parseDouble also takes, such as 1e1 and 5d.
        if (!PERCENT.matcher(raw).matches() || !PercentFeeRules.isPercent(Double.parseDouble(raw))) {
            throw new InvalidValueException("expected 0.1 to 100 in steps of 0.1, got '" + raw + "'");
        }
        return Double.valueOf(raw);
    }

    /** Empty: read-only in that character state, not the default list. */
    private static Set<ChatChannel> chatChannels(String raw, boolean offline) {
        Set<ChatChannel> channels = EnumSet.noneOf(ChatChannel.class);
        if (raw.isEmpty()) {
            return channels;
        }
        for (String part : raw.split(",", -1)) {
            ChatChannel channel = token(ChatChannel.class, part.trim(), SENDABLE_FROM_APP);
            if (!channels.add(channel)) {
                throw new InvalidValueException("'" + channel + "' is listed twice");
            }
            if (offline && !channel.sendableOffline()) {
                throw new InvalidValueException(channel + " is not available out of game");
            }
        }
        return channels;
    }

    private static Set<ChatChannel> sendableFromApp() {
        Set<ChatChannel> channels = EnumSet.allOf(ChatChannel.class);
        channels.removeIf(channel -> !channel.sendableFromApp());
        return Collections.unmodifiableSet(channels);
    }

    private static String channels(Set<ChatChannel> channels) {
        return channels.isEmpty() ? NONE : String.join(",", channelNames(channels));
    }

    static List<String> channelNames(Set<ChatChannel> channels) {
        List<String> names = new ArrayList<String>(channels.size());
        for (ChatChannel channel : channels) {
            names.add(channel.name());
        }
        return names;
    }

    private static int rgb(String raw) {
        if (!RGB_HEX.matcher(raw).matches()) {
            throw new InvalidValueException("expected 6 hex digits RGB, got '" + raw + "'");
        }
        return Integer.parseInt(raw, 16);
    }

    private static int intIn(String raw, AppRules.Range range) {
        int value = integer(raw);
        if (!range.contains(value)) {
            throw new InvalidValueException(
                    range.bounded()
                            ? "out of range " + range.min() + ".." + range.max() + ": " + value
                            : "less than " + range.min() + ": " + value);
        }
        return value;
    }

    /** An item or NPC template id is an int in the game and on the platform. */
    private static @Nullable Long templateId(String raw) {
        Long value = positiveLong(raw);
        if (value != null && value > Integer.MAX_VALUE) {
            throw new InvalidValueException("more than " + Integer.MAX_VALUE + ": " + value);
        }
        return value;
    }

    private static @Nullable Long positiveLong(String raw) {
        if (raw.isEmpty()) {
            return null;
        }
        long value;
        try {
            value = Long.parseLong(raw);
        } catch (NumberFormatException e) {
            throw new InvalidValueException("not an integer: '" + raw + "'");
        }
        if (value < 1) {
            throw new InvalidValueException("less than 1: " + value);
        }
        return value;
    }

    private static int integer(String raw) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new InvalidValueException("not an integer: '" + raw + "'");
        }
    }

    private static boolean bool(String raw) {
        if ("true".equals(raw)) {
            return true;
        }
        if ("false".equals(raw)) {
            return false;
        }
        throw new InvalidValueException("expected true or false, got '" + raw + "'");
    }

    static <E extends Enum<E>> E token(Class<E> type, String raw) {
        return token(type, raw, EnumSet.allOf(type));
    }

    /** {@code allowed} renders the error in declaration order, so the message follows the enum. */
    private static <E extends Enum<E>> E token(Class<E> type, String raw, Set<E> allowed) {
        E value = Vocabularies.fromToken(type, raw);
        if (value == null || !allowed.contains(value)) {
            throw new InvalidValueException("expected " + alternatives(allowed) + ", got '" + raw + "'");
        }
        return value;
    }

    private static String alternatives(Set<? extends Enum<?>> allowed) {
        StringBuilder text = new StringBuilder();
        int index = 0;
        for (Enum<?> value : allowed) {
            if (index > 0) {
                text.append(index == allowed.size() - 1 ? " or " : ", ");
            }
            text.append(value.name());
            index++;
        }
        return text.toString();
    }
}
