package app.l2nx.gs.adapter.core.events;

import app.l2nx.gs.adapter.api.kafka.NxHeaders;
import app.l2nx.gs.adapter.api.kafka.events.account.AccountAuthAttemptEvent;
import app.l2nx.gs.adapter.api.kafka.events.castle.CastleSnapshotEvent;
import app.l2nx.gs.adapter.api.kafka.events.castle.SiegeFinishedEvent;
import app.l2nx.gs.adapter.api.kafka.events.character.AppSessionsSnapshotEvent;
import app.l2nx.gs.adapter.api.kafka.events.character.CharacterDeathEvent;
import app.l2nx.gs.adapter.api.kafka.events.character.CharacterPresenceEvent;
import app.l2nx.gs.adapter.api.kafka.events.character.SessionResultCheckpointEvent;
import app.l2nx.gs.adapter.api.kafka.events.character.model.SessionSource;
import app.l2nx.gs.adapter.api.kafka.events.character.result.SessionResult;
import app.l2nx.gs.adapter.api.kafka.events.characterlog.CharacterLogEvent;
import app.l2nx.gs.adapter.api.kafka.events.chat.ChatMessageEvent;
import app.l2nx.gs.adapter.api.kafka.events.clan.ClanLogEvent;
import app.l2nx.gs.adapter.api.kafka.events.clan.division.ClanDivisionSnapshotEvent;
import app.l2nx.gs.adapter.api.kafka.events.clanhall.ClanHallSnapshotEvent;
import app.l2nx.gs.adapter.api.kafka.events.fortress.FortressSnapshotEvent;
import app.l2nx.gs.adapter.api.kafka.events.gameevents.GameEventSnapshotEvent;
import app.l2nx.gs.adapter.api.kafka.events.mail.*;
import app.l2nx.gs.adapter.api.kafka.events.npc.NpcDeathEvent;
import app.l2nx.gs.adapter.api.kafka.events.npc.NpcRespawnSnapshotEvent;
import app.l2nx.gs.adapter.api.kafka.events.olympiad.HeroGrantedEvent;
import app.l2nx.gs.adapter.api.kafka.events.olympiad.OlympiadMatchResultEvent;
import app.l2nx.gs.adapter.api.kafka.events.premiumpurchase.PremiumPurchaseEvent;
import app.l2nx.gs.adapter.api.kafka.events.privatestore.PrivateStorePurchaseEvent;
import app.l2nx.gs.adapter.api.kafka.events.privatestore.PrivateStoreStateEvent;
import app.l2nx.gs.adapter.api.kafka.events.privatetrade.PrivateTradeFinishedEvent;
import app.l2nx.gs.adapter.api.kafka.events.server.online.ServerOnlineSnapshotEvent;
import app.l2nx.gs.adapter.api.kafka.events.server.online.ServerStartedEvent;
import app.l2nx.gs.adapter.api.kafka.events.server.online.ServerStoppingEvent;
import app.l2nx.gs.adapter.api.kafka.events.sync.ResyncCompletedEvent;
import app.l2nx.gs.commons.bytes.LongBytes;
import app.l2nx.gs.commons.identifiers.ClientIdentifiers;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import org.jspecify.annotations.Nullable;

final class EventTypeRegistry {

    private final Map<Class<?>, EventTypeBinding> bindings;
    private final Set<String> familyKeys;

    /** Without the per-server types, which need a server to key them. */
    EventTypeRegistry() {
        this(null, false);
    }

    EventTypeRegistry(UUID serverId) {
        this(Objects.requireNonNull(serverId, "serverId"), true);
    }

    private EventTypeRegistry(@Nullable UUID serverId, boolean perServerTypes) {
        Map<Class<?>, EventTypeBinding> map = new HashMap<>();
        Set<String> families = new LinkedHashSet<>();

        register(
                map,
                families,
                PremiumPurchaseEvent.class,
                "premiumpurchase",
                evt -> LongBytes.bigEndian(((PremiumPurchaseEvent) evt).getCharacterId()));
        register(map, families, ServerOnlineSnapshotEvent.class, "serveronline", evt -> null);
        register(map, families, ServerStartedEvent.class, "serveronline", evt -> null);
        register(map, families, ServerStoppingEvent.class, "serveronline", evt -> null);
        register(map, families, GameEventSnapshotEvent.class, "gameevents", evt -> null);
        register(map, families, PrivateStorePurchaseEvent.class, "privatestore", evt -> null);
        register(
                map,
                families,
                PrivateStoreStateEvent.class,
                "privatestore",
                evt -> LongBytes.bigEndian(((PrivateStoreStateEvent) evt).getCharacterId()));
        register(
                map,
                families,
                CharacterPresenceEvent.class,
                "character",
                evt -> LongBytes.bigEndian(((CharacterPresenceEvent) evt).getCharacterId()),
                EventTypeRegistry::normalizePresence,
                EventTypeRegistry::dropOversizedResult);
        register(
                map,
                families,
                SessionResultCheckpointEvent.class,
                "character",
                evt -> LongBytes.bigEndian(((SessionResultCheckpointEvent) evt).getCharacterId()),
                UnaryOperator.identity(),
                EventTypeRegistry::dropOversizedCheckpoint);
        register(
                map,
                families,
                CharacterDeathEvent.class,
                "character",
                evt -> LongBytes.bigEndian(
                        ((CharacterDeathEvent) evt).getCharacter().getCharacterId()));
        if (perServerTypes) {
            // the platform reads the snapshots of one server in order, and an unkeyed one could overtake its successor
            byte[] serverKey = NxHeaders.encodeUuid(serverId);
            register(map, families, AppSessionsSnapshotEvent.class, "character", evt -> serverKey);
        }
        register(
                map,
                families,
                CharacterLogEvent.class,
                "characterlog",
                evt -> LongBytes.bigEndian(((CharacterLogEvent) evt).getCharacterId()));
        register(
                map,
                families,
                NpcDeathEvent.class,
                "npc",
                evt -> LongBytes.bigEndian(((NpcDeathEvent) evt).getNpcTemplateId()));
        register(map, families, NpcRespawnSnapshotEvent.class, "npc", evt -> null);
        register(map, families, CastleSnapshotEvent.class, "castle", evt -> null);
        register(
                map,
                families,
                SiegeFinishedEvent.class,
                "castle",
                evt -> LongBytes.bigEndian(((SiegeFinishedEvent) evt).getCastleId()));
        register(map, families, FortressSnapshotEvent.class, "fortress", evt -> null);
        register(map, families, ClanHallSnapshotEvent.class, "clanhall", evt -> null);
        register(
                map,
                families,
                ClanLogEvent.class,
                "clan",
                evt -> LongBytes.bigEndian(((ClanLogEvent) evt).getClanId()));
        register(map, families, ClanDivisionSnapshotEvent.class, "clan", evt -> null);
        register(
                map,
                families,
                MailSentEvent.class,
                "mail",
                evt -> LongBytes.bigEndian(((MailSentEvent) evt).getMail().getMailId()));
        register(
                map,
                families,
                MailAcceptedEvent.class,
                "mail",
                evt -> LongBytes.bigEndian(((MailAcceptedEvent) evt).getMail().getMailId()));
        register(
                map,
                families,
                MailCancelledEvent.class,
                "mail",
                evt -> LongBytes.bigEndian(((MailCancelledEvent) evt).getMail().getMailId()));
        register(
                map,
                families,
                MailReturnedEvent.class,
                "mail",
                evt -> LongBytes.bigEndian(((MailReturnedEvent) evt).getMail().getMailId()));
        register(
                map,
                families,
                MailReadEvent.class,
                "mail",
                evt -> LongBytes.bigEndian(((MailReadEvent) evt).getMail().getMailId()));
        register(
                map,
                families,
                MailDeletedEvent.class,
                "mail",
                evt -> LongBytes.bigEndian(((MailDeletedEvent) evt).getMail().getMailId()));
        register(map, families, PrivateTradeFinishedEvent.class, "privatetrade", evt -> null);
        register(
                map,
                families,
                OlympiadMatchResultEvent.class,
                "olympiad",
                evt -> LongBytes.bigEndian(((OlympiadMatchResultEvent) evt).getCharacterId()));
        register(
                map,
                families,
                HeroGrantedEvent.class,
                "olympiad",
                evt -> LongBytes.bigEndian(((HeroGrantedEvent) evt).getCharacterId()));
        register(map, families, ResyncCompletedEvent.class, "sync", evt -> null);
        register(
                map,
                families,
                ChatMessageEvent.class,
                "chat",
                evt -> LongBytes.bigEndian(((ChatMessageEvent) evt).getCharacterId()));
        register(
                map,
                families,
                AccountAuthAttemptEvent.class,
                "account",
                evt -> ((AccountAuthAttemptEvent) evt)
                        .getAccountName()
                        .toLowerCase(Locale.ROOT)
                        .getBytes(StandardCharsets.UTF_8),
                EventTypeRegistry::normalizeAuthAttempt);

        this.bindings = Collections.unmodifiableMap(map);
        this.familyKeys = Collections.unmodifiableSet(families);
    }

    @Nullable
    EventTypeBinding lookup(Class<?> type) {
        return bindings.get(type);
    }

    Set<String> knownFamilies() {
        return familyKeys;
    }

    private static void register(
            Map<Class<?>, EventTypeBinding> map,
            Set<String> families,
            Class<?> type,
            String familyKey,
            Function<Object, byte[]> partitionKeyExtractor) {
        register(map, families, type, familyKey, partitionKeyExtractor, UnaryOperator.identity());
    }

    private static void register(
            Map<Class<?>, EventTypeBinding> map,
            Set<String> families,
            Class<?> type,
            String familyKey,
            Function<Object, byte[]> partitionKeyExtractor,
            UnaryOperator<Object> wireNormalizer) {
        register(map, families, type, familyKey, partitionKeyExtractor, wireNormalizer, UnaryOperator.identity());
    }

    private static void register(
            Map<Class<?>, EventTypeBinding> map,
            Set<String> families,
            Class<?> type,
            String familyKey,
            Function<Object, byte[]> partitionKeyExtractor,
            UnaryOperator<Object> wireNormalizer,
            UnaryOperator<Object> sendGuard) {
        map.put(
                type,
                new EventTypeBinding(
                        familyKey, type.getSimpleName(), partitionKeyExtractor, wireNormalizer, sendGuard));
        families.add(familyKey);
    }

    private static Object normalizePresence(Object evt) {
        CharacterPresenceEvent event = (CharacterPresenceEvent) evt;
        String ip = ClientIdentifiers.ip(event.getIp());
        String hwid = ClientIdentifiers.hwid(event.getHwid());
        if (Objects.equals(ip, event.getIp()) && Objects.equals(hwid, event.getHwid())) {
            return event;
        }
        return event.toBuilder().ip(ip).hwid(hwid).build();
    }

    /** The end of a session never depends on its result: a record over the producer's limit could not be sent at all. */
    private static Object dropOversizedResult(Object evt) {
        CharacterPresenceEvent event = (CharacterPresenceEvent) evt;
        SessionResult result = event.getResult();
        if (result == null || SessionResultJson.toJson(result, event.getSessionId()) != null) {
            return event;
        }
        return event.toBuilder()
                .result(null)
                .resultSequence(null)
                .resultActivity(null)
                .build();
    }

    /**
     * A checkpoint is nothing without its block, so an oversized one goes whole; its missing number is the gap. The
     * app-session engine already measured its own blocks before taking their number, so only host-sent ones are checked.
     */
    private static @Nullable Object dropOversizedCheckpoint(Object evt) {
        SessionResultCheckpointEvent event = (SessionResultCheckpointEvent) evt;
        if (event.getSource() == SessionSource.APP) {
            return event;
        }
        return SessionResultJson.toJson(event.getResult(), event.getSessionId()) != null ? event : null;
    }

    private static Object normalizeAuthAttempt(Object evt) {
        AccountAuthAttemptEvent event = (AccountAuthAttemptEvent) evt;
        String hwid = ClientIdentifiers.hwid(event.getHwid());
        if (Objects.equals(hwid, event.getHwid())) {
            return event;
        }
        return event.toBuilder().hwid(hwid).build();
    }
}
