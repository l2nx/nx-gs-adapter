package app.l2nx.gs.adapter.core;

import app.l2nx.gs.adapter.api.kafka.NxHeaders;
import app.l2nx.gs.adapter.api.kafka.ops.model.ModuleStatus;
import app.l2nx.gs.adapter.api.rest.ConnectResponse;
import app.l2nx.gs.adapter.api.rest.KafkaCredentials;
import app.l2nx.gs.adapter.api.rest.MessagingTopics;
import app.l2nx.gs.adapter.api.rest.SyncTopics;
import app.l2nx.gs.adapter.api.spi.*;
import app.l2nx.gs.adapter.api.spi.capability.NxAppRules;
import app.l2nx.gs.adapter.api.spi.capability.NxAppSessions;
import app.l2nx.gs.adapter.api.spi.capability.NxAugmentationCandidates;
import app.l2nx.gs.adapter.api.spi.capability.NxCommandReceipts;
import app.l2nx.gs.adapter.api.spi.capability.NxCommands;
import app.l2nx.gs.adapter.api.spi.capability.NxEvents;
import app.l2nx.gs.adapter.api.spi.capability.NxGameData;
import app.l2nx.gs.adapter.api.spi.capability.NxRuntimeSync;
import app.l2nx.gs.adapter.api.spi.capability.NxSync;
import app.l2nx.gs.adapter.api.spi.provider.SchemaMigrationException;
import app.l2nx.gs.adapter.core.appsessions.AppSessionsRuntime;
import app.l2nx.gs.adapter.core.appsettings.AppSettingsRuntime;
import app.l2nx.gs.adapter.core.augmentation.JdbcAugmentationCandidates;
import app.l2nx.gs.adapter.core.commands.CommandsBootstrap;
import app.l2nx.gs.adapter.core.commands.CommandsConfig;
import app.l2nx.gs.adapter.core.commands.CommandsConsumer;
import app.l2nx.gs.adapter.core.commands.DeferredReplies;
import app.l2nx.gs.adapter.core.config.AdapterConfig;
import app.l2nx.gs.adapter.core.config.ConfigResolver;
import app.l2nx.gs.adapter.core.connect.backoff.DefaultBackoffSchedule;
import app.l2nx.gs.adapter.core.connect.flow.ConnectFlow;
import app.l2nx.gs.adapter.core.connect.flow.GameServerConnectFlow;
import app.l2nx.gs.adapter.core.connect.flow.HostConnectFlow;
import app.l2nx.gs.adapter.core.connect.flow.LoginServerConnectFlow;
import app.l2nx.gs.adapter.core.connect.model.TypedConnectOutcome;
import app.l2nx.gs.adapter.core.events.EventsBootstrap;
import app.l2nx.gs.adapter.core.events.EventsConfig;
import app.l2nx.gs.adapter.core.events.EventsPublisher;
import app.l2nx.gs.adapter.core.gamedata.NxGameDataImpl;
import app.l2nx.gs.adapter.core.heartbeat.HeartbeatService;
import app.l2nx.gs.adapter.core.kafka.DefaultKafkaFactory;
import app.l2nx.gs.adapter.core.kafka.KafkaFactory;
import app.l2nx.gs.adapter.core.kafka.KafkaInitializer;
import app.l2nx.gs.adapter.core.lifecycle.AdapterVersion;
import app.l2nx.gs.adapter.core.lifecycle.StartupBanner;
import app.l2nx.gs.adapter.core.modules.ModuleRegistry;
import app.l2nx.gs.adapter.core.receipts.JdbcCommandReceipts;
import app.l2nx.gs.adapter.core.schema.SchemaMigration;
import app.l2nx.gs.adapter.core.sync.NxRuntimeSyncImpl;
import app.l2nx.gs.adapter.core.sync.NxSyncImpl;
import app.l2nx.gs.commons.concurrent.DaemonThreadFactory;
import app.l2nx.gs.commons.concurrent.SafeRunnable;
import app.l2nx.gs.kafka.KafkaException;
import app.l2nx.gs.kafka.KafkaState;
import app.l2nx.gs.kafka.NxKafka;
import app.l2nx.gs.log.NxLog;
import app.l2nx.gs.log.NxLogFactory;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/** Singleton facade over the adapter lifecycle; {@link #start()} never throws into the host JVM, failures surface as {@link AdapterState#FAILED}. */
public final class NxAdapter {

    private static final NxLog log = NxLogFactory.getLogger(NxAdapter.class);
    private static final AtomicReference<AdapterState> STATE = new AtomicReference<>(AdapterState.INIT);
    private static final NxRuntimeSyncImpl RUNTIME_SYNC = new NxRuntimeSyncImpl();
    private static final AtomicBoolean started = new AtomicBoolean(false);
    private static final AtomicBoolean workStopped = new AtomicBoolean(false);
    private static final AtomicBoolean closed = new AtomicBoolean(false);
    /** Latches on first ACTIVE: before it a connect failure stays REGISTERING, after it drives DEGRADED. */
    private static final AtomicBoolean wasActive = new AtomicBoolean(false);
    /** {@link #appRules()} could not tell the host type; it stays undecided until {@link #start()}. */
    private static volatile boolean appRulesUnresolved;

    private static volatile Duration sessionResultCheckpointInterval;

    private static final Object transitionLock = new Object();
    private static final Object shutdownLock = new Object();
    private static volatile Consumer<AdapterState> stateCallback;
    private static final NxAdapter INSTANCE = new NxAdapter();
    private static volatile ScheduledExecutorService connectScheduler;
    private static volatile ScheduledExecutorService heartbeatScheduler;
    private static volatile HeartbeatService heartbeatService;
    private static volatile ModuleRegistry moduleRegistry;
    private static volatile String adapterVersion;
    private static volatile Thread shutdownHook;
    private static volatile boolean hostControlsShutdown;
    private static volatile KafkaFactory kafkaFactoryOverride;
    private static volatile boolean failEventsBootstrapForTesting;
    private static volatile EventsPublisher eventsPublisher;
    private static volatile EventsConfig eventsConfig;
    private static volatile CommandsConsumer commandsConsumer;
    /** Outlives consumer swaps so a deferred reply taken before a re-roll still completes. */
    private static volatile DeferredReplies deferredReplies;

    private static volatile CommandsConfig commandsConfig;
    private static volatile ExecutorService ioExecutor;
    private static volatile NxEvents eventsFacade;
    private static volatile NxCommands commandsFacade;
    private static volatile NxSyncImpl syncFacade;
    private static volatile NxGameDataImpl gameDataFacade;
    private static final AtomicReference<Executor> hostExecutorRef = new AtomicReference<Executor>();
    private static volatile SchemaMigration schemaMigration = new SchemaMigration();
    private static final NxCommandReceipts commandReceipts =
            new JdbcCommandReceipts(() -> schemaMigration.migratedSource(), Clock.systemUTC());
    private static final NxAugmentationCandidates augmentationCandidates =
            new JdbcAugmentationCandidates(() -> schemaMigration.migratedSource(), Clock.systemUTC());

    private NxAdapter() {}

    public static void onStateChange(Consumer<AdapterState> callback) {
        stateCallback = callback;
    }

    /**
     * Game-side executor for {@code ctx.host().sync/async}; required before start() when commandsTopic is configured,
     * else the first sync() throws IllegalStateException.
     */
    public static void hostExecutor(Executor executor) {
        hostExecutorRef.set(executor);
    }

    /**
     * For a host whose own JVM shutdown hook keeps saving and disconnecting players and then calls {@link #shutdown()}.
     * JVM hooks run in parallel, so the adapter's hook then only stops commands, sync and app sessions; events are
     * accepted and sent until that call. Call it once that host hook is registered: from here on nobody else closes
     * the adapter, and the events still queued at the exit would be lost.
     */
    public static void hostControlsShutdown() {
        hostControlsShutdown = true;
    }

    public static AdapterState state() {
        return STATE.get();
    }

    /**
     * Never null; before {@link #start()} and without an {@code OfflineSessionHost} it starts nothing and finds nothing,
     * and a login waits for the engine boot.
     */
    public static NxAppSessions appSessions() {
        return AppSessionsRuntime.facade();
    }

    /** Never null and usable from JVM start: the host declares its start here, see {@link NxRuntimeSync#hostStarted()}. */
    public static NxRuntimeSync runtimeSync() {
        return RUNTIME_SYNC;
    }

    /**
     * Never null. The first call (or {@link #start()}) loads {@code l2nx-app.properties} synchronously and watches it, so
     * no boot code sees defaults instead of the file; a login server and an undecided host type keep the defaults.
     */
    public static NxAppRules appRules() {
        if (!AppSettingsRuntime.initialized() && !appRulesUnresolved) {
            boolean loginServer;
            Path configFile;
            try {
                loginServer = "ls".equals(new ConfigResolver().resolveHostType());
                configFile = ConfigResolver.configFilePath();
            } catch (Throwable t) {
                // a broken config fails start() on its own; guessing a game server here would load the file and start
                // the watcher on a login server
                appRulesUnresolved = true;
                return AppSettingsRuntime.rules();
            }
            initAppRules(loginServer, configFile);
        }
        return AppSettingsRuntime.rules();
    }

    /**
     * Usable once {@link #migrateSchema()} (or {@link #start()}) has migrated the schema, also with the platform down or
     * the adapter disabled; before that, and after a failed migration, every call throws {@link IllegalStateException}.
     */
    public static NxCommandReceipts commandReceipts() {
        return commandReceipts;
    }

    /** Usable once the schema is migrated, like {@link #commandReceipts()}. */
    public static NxAugmentationCandidates augmentationCandidates() {
        return augmentationCandidates;
    }

    /**
     * A host reading the {@code l2nx_*} tables before {@link #start()} calls this first. Runs once per JVM: later calls
     * return at once after a success and rethrow the first failure after one.
     *
     * @throws SchemaMigrationException no or several migrators or connection sources, or the migration failed
     */
    public static void migrateSchema() throws SchemaMigrationException {
        schemaMigration.run();
    }

    /**
     * Session-result cut interval ({@code l2nx.session.result.checkpoint-interval-seconds}, default 300 s, minimum 60 s);
     * a call before {@link #start()} resolves the key itself.
     *
     * @throws IllegalStateException the key holds an invalid value
     */
    public static Duration sessionResultCheckpointInterval() {
        Duration resolved = sessionResultCheckpointInterval;
        if (resolved == null) {
            resolved = new ConfigResolver().resolveSessionResultCheckpointInterval();
            sessionResultCheckpointInterval = resolved;
        }
        return resolved;
    }

    public static NxAdapter start() {
        if (!started.compareAndSet(false, true)) {
            log.warn(
                    "NxAdapter.start() called more than once — ignoring duplicate invocation (current state: {})",
                    STATE.get());
            return INSTANCE;
        }
        // Before config resolve so a misconfigured or disabled adapter still announces itself
        StartupBanner.emit(log, AdapterVersion.resolve());

        AdapterConfig config;
        Path configFile;
        try {
            config = new ConfigResolver().resolve();
            configFile = ConfigResolver.configFilePath();
            sessionResultCheckpointInterval = config.getSessionResultCheckpointInterval();
        } catch (Throwable t) {
            log.error("Adapter failed to start due to config error: {}", t.getMessage(), t);
            AppSessionsRuntime.disable("adapter config error");
            transition(AdapterState.FAILED);
            return INSTANCE;
        }

        if (!config.isEnabled()) {
            log.info("L2NX adapter is disabled (l2nx.enabled=false) — set l2nx.enabled=true to activate");
            AppSessionsRuntime.disable("l2nx.enabled=false");
            transition(AdapterState.DISABLED);
            return INSTANCE;
        }
        initAppRules("ls".equals(config.getHostType()), configFile);

        ScheduledExecutorService scheduler = createConnectScheduler();
        connectScheduler = scheduler;
        ScheduledExecutorService hbScheduler = createHeartbeatScheduler();
        heartbeatScheduler = hbScheduler;
        if (ioExecutor == null) {
            ioExecutor = createIoExecutor(config.getIoWorkers());
        }
        adapterVersion = config.getAdapterVersion();
        eventsConfig = config.getEvents();
        commandsConfig = config.getCommands();
        ModuleRegistry registry = new ModuleRegistry();
        moduleRegistry = registry;
        heartbeatService = new HeartbeatService(
                defaultPublisher(), hbScheduler, config.getAdapterVersion(), NxAdapter::collectModuleStatuses);

        // Single volatile read so a test-only swap can't split the null-check from the dereference
        KafkaFactory override = kafkaFactoryOverride;
        KafkaFactory factory = override != null ? override : new DefaultKafkaFactory();
        KafkaInitializer kafkaInit = new KafkaInitializer(factory, config.getKafkaProducerOverrides());
        HostConnectFlow<?> hostFlow = "ls".equals(config.getHostType())
                ? new LoginServerConnectFlow(config)
                : new GameServerConnectFlow(config);
        Consumer<HostConnectFlow<?>> onActive = active -> initKafka(kafkaInit, active);
        ConnectFlow flow = new ConnectFlow(
                hostFlow, new DefaultBackoffSchedule(), scheduler, NxAdapter::handleConnectOutcome, onActive);
        boolean gameServer = !"ls".equals(config.getHostType());
        if (gameServer) {
            AppSessionsRuntime.booting();
        } else {
            AppSessionsRuntime.disable("login server");
        }
        scheduler.submit(SafeRunnable.wrap(
                () -> {
                    if (!gameServer) {
                        flow.run();
                    } else if (migrateBeforeConnect()) {
                        // Before the platform connect: a login must find the open sessions even while it is down.
                        AppSessionsRuntime.boot(
                                ioExecutor, config.getIoWorkers(), config.getSessionResultCheckpointInterval());
                        flow.run();
                    }
                },
                log));

        // Hook is registered last so FAILED / DISABLED paths never leave one attached.
        registerShutdownHook();
        return INSTANCE;
    }

    /** Idempotent; a concurrent second caller blocks until the in-flight shutdown completes. */
    public void shutdown() {
        synchronized (shutdownLock) {
            stopWork();
            close();
        }
    }

    private void onJvmShutdown() {
        if (!hostControlsShutdown) {
            shutdown();
            return;
        }
        synchronized (shutdownLock) {
            stopWork();
        }
    }

    private static void stopWork() {
        if (!workStopped.compareAndSet(false, true)) {
            return;
        }

        HeartbeatService hb = heartbeatService;
        if (hb != null) {
            try {
                hb.stop();
            } catch (Throwable t) {
                log.error("HeartbeatService.stop threw: {}", t.getMessage(), t);
            }
            heartbeatService = null;
        }
        ScheduledExecutorService hbExec = heartbeatScheduler;
        if (hbExec != null) {
            // shutdownNow mid-send would surface as a noisy WakeupException
            hbExec.shutdown();
            try {
                if (!hbExec.awaitTermination(2L, TimeUnit.SECONDS)) {
                    hbExec.shutdownNow();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                hbExec.shutdownNow();
            }
            heartbeatScheduler = null;
        }
        ScheduledExecutorService connect = connectScheduler;
        if (connect != null) {
            connect.shutdownNow();
            connectScheduler = null;
        }

        ModuleRegistry registry = moduleRegistry;
        if (registry != null) {
            try {
                registry.stop();
            } catch (Throwable t) {
                log.error("ModuleRegistry.stop threw {}", t.getClass().getName(), t);
            }
        }
        AppSessionsRuntime.shutdown();
        AppSettingsRuntime.shutdown();

        // Consumer first so in-flight handlers can emit replies before the producer is torn down
        CommandsConsumer cmds = commandsConsumer;
        if (cmds != null) {
            try {
                cmds.stop();
            } catch (Throwable t) {
                log.error("CommandsConsumer.stop threw {}", t.getClass().getName(), t);
            }
            commandsConsumer = null;
        }
        shutdownDeferredReplies();
    }

    private static void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }

        ModuleRegistry registry = moduleRegistry;
        if (registry != null) {
            try {
                registry.disconnect();
            } catch (Throwable t) {
                log.error("ModuleRegistry.disconnect threw {}", t.getClass().getName(), t);
            }
            moduleRegistry = null;
        }

        ExecutorService io = ioExecutor;
        if (io != null) {
            io.shutdown();
            try {
                if (!io.awaitTermination(5L, TimeUnit.SECONDS)) {
                    io.shutdownNow();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                io.shutdownNow();
            }
            ioExecutor = null;
        }

        EventsPublisher pub = eventsPublisher;
        if (pub != null) {
            try {
                pub.stop();
            } catch (Throwable t) {
                log.error("EventsPublisher.stop threw {}", t.getClass().getName(), t);
            }
            eventsPublisher = null;
        }

        try {
            NxKafka kafka = NxKafka.instance();
            if (kafka.state() != KafkaState.CLOSED) {
                kafka.shutdown();
            }
        } catch (KafkaException notConfigured) {
        } catch (Throwable t) {
            log.error("NxKafka.shutdown threw {}", t.getClass().getName(), t);
        }

        transition(AdapterState.CLOSED);
    }

    private static void initAppRules(boolean loginServer, Path configFile) {
        if (loginServer) {
            AppSettingsRuntime.defaultsForLoginServer();
        } else {
            AppSettingsRuntime.loadForGameServer(configFile);
        }
    }

    private static boolean migrateBeforeConnect() {
        try {
            schemaMigration.run();
            return true;
        } catch (Throwable t) {
            // Throwable: an Error escaping here would leave app sessions BOOTING and logins waiting forever.
            log.error("Adapter schema migration failed, adapter FAILED and no module starts: {}", t.getMessage(), t);
            AppSessionsRuntime.disable("adapter schema migration failed");
            transition(AdapterState.FAILED);
            return false;
        }
    }

    private static ScheduledExecutorService createConnectScheduler() {
        return Executors.newSingleThreadScheduledExecutor(DaemonThreadFactory.named("nx-adapter-connect", log));
    }

    private static ScheduledExecutorService createHeartbeatScheduler() {
        return Executors.newSingleThreadScheduledExecutor(DaemonThreadFactory.named("nx-adapter-heartbeat", log));
    }

    private static ExecutorService createIoExecutor(int workers) {
        return Executors.newFixedThreadPool(workers, DaemonThreadFactory.counted("nx-io-", log));
    }

    private static HeartbeatService.KafkaPublisher defaultPublisher() {
        return (topic, key, payload) -> {
            try {
                NxKafka.instance().send(topic, key, payload);
            } catch (KafkaException notConfigured) {
                // Unreachable: initKafka arms heartbeat only after build() returns
                log.warn("Heartbeat publisher invoked before NxKafka was configured");
            }
        };
    }

    private static void registerShutdownHook() {
        Thread hook = new Thread(SafeRunnable.wrap(INSTANCE::onJvmShutdown, log), "nx-adapter-shutdown");
        try {
            Runtime.getRuntime().addShutdownHook(hook);
            shutdownHook = hook;
        } catch (Throwable t) {
            // Hooks disallowed (JVM shutting down or SecurityManager): adapter runs without auto-shutdown
            log.warn("Failed to register JVM shutdown hook: {}", t.getClass().getName(), t);
        }
    }

    private static void handleConnectOutcome(ConnectFlow.Outcome outcome) {
        switch (outcome) {
            case STARTING:
                transition(AdapterState.REGISTERING);
                break;
            case ACTIVE:
                // Only when Kafka wiring is skipped (test-only); production goes through initKafka
                wasActive.set(true);
                transition(AdapterState.ACTIVE);
                break;
            case TRANSIENT:
                if (wasActive.get()) {
                    transition(AdapterState.DEGRADED);
                }
                break;
            case FAILED:
                transition(AdapterState.FAILED);
                break;
            case REJECTED:
                transition(AdapterState.REJECTED);
                break;
            default:
                break;
        }
    }

    /** Under the shutdown lock: a handshake that ends during the stop would start commands and sync nobody stops. */
    private static void initKafka(KafkaInitializer init, HostConnectFlow<?> active) {
        synchronized (shutdownLock) {
            if (workStopped.get()) {
                log.info("Handshake completed during the shutdown, Kafka is not started");
                return;
            }
            startOnKafka(init, active);
        }
    }

    private static void startOnKafka(KafkaInitializer init, HostConnectFlow<?> active) {
        // Test paths call initKafka directly; prime an IO pool so ConnectContext.io() and CommandContext.io() work
        if (ioExecutor == null) {
            ioExecutor = createIoExecutor(AdapterConfig.defaultIoWorkers());
        }
        String clientId = "nx-gs-adapter-" + active.tenantSlug() + "-" + active.serverSlug();
        Map<String, byte[]> staticHeaders = buildStaticHeaders(active.serverId());
        KafkaState postBuild;
        try {
            postBuild = init.init(active.kafka(), clientId, staticHeaders, NxAdapter::handleKafkaStateChange);
        } catch (Throwable t) {
            log.error("Kafka init failed — adapter degraded: {}", t.getMessage(), t);
            transition(AdapterState.DEGRADED);
            return;
        }

        // Re-arming on a re-handshake recaptures connectInstant, so uptime is session-scoped.
        HeartbeatService hb = heartbeatService;
        String heartbeatTopic = active.heartbeatTopic();
        if (hb != null && heartbeatTopic != null && active.serverId() != null) {
            try {
                String tenantId = active.tenantId() != null ? active.tenantId().toString() : null;
                hb.start(
                        tenantId,
                        active.tenantSlug(),
                        active.serverId().toString(),
                        active.serverSlug(),
                        active.serverName(),
                        heartbeatTopic);
            } catch (Throwable t) {
                log.error("HeartbeatService.start threw {}", t.getClass().getName(), t);
            }
        }

        // Events/commands bootstrap failures (e.g. NoClassDefFoundError from api/core version skew) must not abort
        // sync-module discovery; ConnectContext no-ops a missing facade and heartbeat omits the slot
        NxEvents events = null;
        try {
            events = startEventsPublisher(active.serverId(), active.topics());
        } catch (Throwable t) {
            log.error(
                    "Events publisher bootstrap failed — events disabled, continuing with sync/commands: {}",
                    t.getClass().getName(),
                    t);
        }
        NxSync sync = startSyncFacade();
        NxGameData gameData = startGameDataFacade();
        NxCommands commands = null;
        try {
            commands = startCommandsConsumer(
                    active.topics(), active.kafka(), clientId, active.serverSlug(), active.serverId(), events, sync);
        } catch (Throwable t) {
            log.error(
                    "Commands consumer bootstrap failed — commands disabled, continuing with sync: {}",
                    t.getClass().getName(),
                    t);
        }

        ModuleRegistry registry = moduleRegistry;
        if (registry != null) {
            try {
                registry.discover();
                ConnectContext ctx = ConnectContext.builder()
                        .tenantId(active.tenantId())
                        .tenantSlug(active.tenantSlug())
                        .serverId(active.serverId())
                        .serverSlug(active.serverSlug())
                        .serverName(active.serverName())
                        .adapterVersion(adapterVersion)
                        .syncTopics(active.syncTopics())
                        .events(events)
                        .commands(commands)
                        .io(ioExecutor)
                        .sync(sync)
                        .gameData(gameData)
                        .appSessions(AppSessionsRuntime.facade())
                        .appRules(AppSettingsRuntime.rules())
                        .runtimeSync(RUNTIME_SYNC)
                        .build();
                registry.connect(ctx);
            } catch (Throwable t) {
                log.error("ModuleRegistry connect threw {}", t.getClass().getName(), t);
            }
        }

        if (postBuild == KafkaState.CONNECTED) {
            wasActive.set(true);
            transition(AdapterState.ACTIVE);
        } else {
            transition(AdapterState.DEGRADED);
        }
    }

    private static Map<String, byte[]> buildStaticHeaders(UUID serverId) {
        if (serverId == null) {
            return Collections.emptyMap();
        }
        return Collections.singletonMap(NxHeaders.SERVER_ID, NxHeaders.encodeUuid(serverId));
    }

    /** Facade stays stable across reconnects (publisher swapped behind it); absent messagingTopics yields an empty family map so publishX no-ops. */
    private static NxEvents startEventsPublisher(UUID serverId, MessagingTopics messagingTopics) {
        if (failEventsBootstrapForTesting) {
            throw new NoClassDefFoundError(
                    "app/l2nx/gs/adapter/api/kafka/events/npc/NpcDeathEvent (simulated classpath skew)");
        }
        EventsPublisher previous = eventsPublisher;
        if (previous != null) {
            try {
                previous.stop();
            } catch (Throwable t) {
                log.error(
                        "EventsPublisher.stop on reconnect threw {}",
                        t.getClass().getName(),
                        t);
            }
        }
        Map<String, String> familyTopics =
                messagingTopics != null ? messagingTopics.getEvents() : Collections.emptyMap();
        EventsConfig cfg = eventsConfig != null ? eventsConfig : EventsConfig.defaults();
        EventsPublisher.Sender sender = (record, callback) -> NxKafka.instance().sendBytesKeyRecord(record, callback);
        EventsPublisher.ProducerFlusher flusher =
                timeoutMs -> NxKafka.instance().flush(Duration.ofMillis(timeoutMs));
        NxEvents facade = eventsFacade;
        if (facade == null) {
            EventsBootstrap.Started started = EventsBootstrap.start(serverId, familyTopics, sender, flusher, cfg);
            eventsPublisher = started.publisher();
            eventsFacade = started.events();
            return eventsFacade;
        }
        eventsPublisher = EventsBootstrap.swap(facade, serverId, familyTopics, sender, flusher, cfg);
        return facade;
    }

    /** Facade is non-null even when commands are disabled (registrations no-op); no consumer thread without commandsTopic. */
    private static NxCommands startCommandsConsumer(
            MessagingTopics messagingTopics,
            KafkaCredentials kafka,
            String clientId,
            String serverSlug,
            UUID ownServerId,
            NxEvents events,
            NxSync sync) {
        CommandsConsumer previous = commandsConsumer;
        if (previous != null) {
            try {
                previous.stop();
            } catch (Throwable t) {
                log.error(
                        "CommandsConsumer.stop on reconnect threw {}",
                        t.getClass().getName(),
                        t);
            }
        }
        CommandsConsumer.ReplySender replySender =
                (record, callback) -> NxKafka.instance().sendBytesKeyRecord(record, callback);
        DeferredReplies deferred = deferredReplies;
        if (deferred == null) {
            deferred = new DeferredReplies(
                    commandsConfig != null
                            ? commandsConfig.getDeferredReplyMaxMs()
                            : CommandsConfig.DEFAULT_DEFERRED_REPLY_MAX_MS);
            deferredReplies = deferred;
        }
        NxCommands facade = commandsFacade;
        if (facade == null) {
            CommandsBootstrap.Started started = CommandsBootstrap.start(
                    messagingTopics,
                    kafka,
                    clientId,
                    serverSlug,
                    ownServerId,
                    hostExecutorRef.get(),
                    ioExecutor,
                    events,
                    sync,
                    AppSessionsRuntime.facade(),
                    deferred,
                    replySender,
                    commandsConfig);
            commandsConsumer = started.consumer();
            commandsFacade = started.commands();
            return commandsFacade;
        }
        commandsConsumer = CommandsBootstrap.swap(
                facade,
                messagingTopics,
                kafka,
                clientId,
                serverSlug,
                ownServerId,
                hostExecutorRef.get(),
                ioExecutor,
                events,
                sync,
                AppSessionsRuntime.facade(),
                deferred,
                replySender,
                commandsConfig);
        return facade;
    }

    private static NxSync startSyncFacade() {
        NxSyncImpl existing = syncFacade;
        if (existing != null) {
            existing.clearTriggers();
            return existing;
        }
        NxSyncImpl fresh = new NxSyncImpl();
        syncFacade = fresh;
        return fresh;
    }

    private static NxGameData startGameDataFacade() {
        NxGameDataImpl existing = gameDataFacade;
        if (existing == null) {
            existing = new NxGameDataImpl();
            gameDataFacade = existing;
        } else {
            // Reconnect: drop stale triggers so gd-sync doesn't stack duplicates
            existing.clearTriggers();
        }
        existing.bindExecutor(ioExecutor);
        return existing;
    }

    private static List<ModuleStatus> collectModuleStatuses() {
        ModuleRegistry registry = moduleRegistry;
        List<ModuleStatus> registryStatuses = registry != null ? registry.currentStatuses() : Collections.emptyList();
        EventsPublisher pub = eventsPublisher;
        CommandsConsumer cmds = commandsConsumer;
        int extra = (pub != null ? 1 : 0) + (cmds != null ? 1 : 0);
        if (extra == 0) {
            return registryStatuses != null ? registryStatuses : Collections.emptyList();
        }
        List<ModuleStatus> all =
                new ArrayList<ModuleStatus>((registryStatuses != null ? registryStatuses.size() : 0) + extra);
        if (registryStatuses != null) {
            all.addAll(registryStatuses);
        }
        if (pub != null) {
            try {
                all.add(pub.currentStatus());
            } catch (Throwable t) {
                log.error("EventsPublisher.currentStatus threw {}", t.getClass().getName(), t);
            }
        }
        if (cmds != null) {
            try {
                all.add(cmds.currentStatus());
            } catch (Throwable t) {
                log.error(
                        "CommandsConsumer.currentStatus threw {}", t.getClass().getName(), t);
            }
        }
        return all;
    }

    private static void handleKafkaStateChange(KafkaState newState) {
        if (newState == null) {
            return;
        }
        switch (newState) {
            case CONNECTED:
                wasActive.set(true);
                transition(AdapterState.ACTIVE);
                break;
            case DISCONNECTED:
                AdapterState current = STATE.get();
                // A late event must not resurrect a CLOSED / FAILED / REJECTED adapter.
                if (current == AdapterState.ACTIVE || current == AdapterState.DEGRADED) {
                    transition(AdapterState.DEGRADED);
                }
                break;
            case CLOSED:
                // Shutdown drives CLOSED itself; honoring this would race with that path.
                break;
            case CREATED:
            default:
                break;
        }
    }

    private static void transition(AdapterState target) {
        // Serializes set + dispatch so a callback calling state() sees the value just emitted
        synchronized (transitionLock) {
            STATE.set(target);
            Consumer<AdapterState> cb = stateCallback;
            if (cb == null) {
                return;
            }
            try {
                cb.accept(target);
            } catch (Throwable t) {
                log.error(
                        "onStateChange callback threw {} on transition to {}",
                        t.getClass().getName(),
                        target);
            }
        }
    }

    static void setSchemaMigrationForTesting(SchemaMigration migration) {
        schemaMigration = migration;
    }

    static void setKafkaFactoryForTesting(KafkaFactory factory) {
        kafkaFactoryOverride = factory;
    }

    /** Test seam: externally managed IO executor, caller owns lifecycle. */
    static void setIoExecutorForTesting(ExecutorService executor) {
        ioExecutor = executor;
    }

    static void resetForTesting() {
        Thread hook = shutdownHook;
        if (hook != null) {
            try {
                Runtime.getRuntime().removeShutdownHook(hook);
            } catch (IllegalStateException ignored) {
            }
            shutdownHook = null;
        }
        HeartbeatService hb = heartbeatService;
        if (hb != null) {
            hb.stop();
            heartbeatService = null;
        }
        ScheduledExecutorService hbExec = heartbeatScheduler;
        if (hbExec != null) {
            hbExec.shutdownNow();
            try {
                hbExec.awaitTermination(1, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            heartbeatScheduler = null;
        }
        ScheduledExecutorService scheduler = connectScheduler;
        if (scheduler != null) {
            scheduler.shutdownNow();
            try {
                scheduler.awaitTermination(1, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            connectScheduler = null;
        }
        moduleRegistry = null;
        CommandsConsumer cmds = commandsConsumer;
        if (cmds != null) {
            try {
                cmds.stop();
            } catch (Throwable t) {
                log.error(
                        "CommandsConsumer.stop in resetForTesting threw {}",
                        t.getClass().getName(),
                        t);
            }
            commandsConsumer = null;
        }
        shutdownDeferredReplies();
        EventsPublisher pub = eventsPublisher;
        if (pub != null) {
            try {
                pub.stop();
            } catch (Throwable t) {
                log.error(
                        "EventsPublisher.stop in resetForTesting threw {}",
                        t.getClass().getName(),
                        t);
            }
            eventsPublisher = null;
        }
        ExecutorService io = ioExecutor;
        if (io != null) {
            io.shutdownNow();
            try {
                io.awaitTermination(1L, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            ioExecutor = null;
        }
        eventsFacade = null;
        commandsFacade = null;
        NxSyncImpl syncImpl = syncFacade;
        if (syncImpl != null) {
            syncImpl.clearTriggers();
        }
        syncFacade = null;
        NxGameDataImpl gameDataImpl = gameDataFacade;
        if (gameDataImpl != null) {
            gameDataImpl.clearTriggers();
        }
        gameDataFacade = null;
        eventsConfig = null;
        commandsConfig = null;
        hostExecutorRef.set(null);
        adapterVersion = null;
        STATE.set(AdapterState.INIT);
        stateCallback = null;
        started.set(false);
        workStopped.set(false);
        closed.set(false);
        hostControlsShutdown = false;
        wasActive.set(false);
        kafkaFactoryOverride = null;
        failEventsBootstrapForTesting = false;
        schemaMigration = new SchemaMigration();
        AppSessionsRuntime.resetForTesting();
        RUNTIME_SYNC.resetForTesting();
        AppSettingsRuntime.resetForTesting();
        appRulesUnresolved = false;
        sessionResultCheckpointInterval = null;
    }

    static void failEventsBootstrapForTesting(boolean fail) {
        failEventsBootstrapForTesting = fail;
    }

    static void simulateKafkaStateChangeForTesting(KafkaState newState) {
        handleKafkaStateChange(newState);
    }

    static void simulateConnectOutcomeForTesting(ConnectFlow.Outcome outcome) {
        handleConnectOutcome(outcome);
    }

    static void simulateInitKafkaForTesting(KafkaInitializer init, ConnectResponse response) {
        initKafka(init, new GameServerResponseFlowAdapter(response));
    }

    private static final class GameServerResponseFlowAdapter implements HostConnectFlow<ConnectResponse> {
        private final ConnectResponse r;

        GameServerResponseFlowAdapter(ConnectResponse r) {
            this.r = r;
        }

        @Override
        public TypedConnectOutcome<ConnectResponse> connect() {
            return TypedConnectOutcome.ok(r);
        }

        @Override
        public String connectPath() {
            return GameServerConnectFlow.CONNECT_PATH;
        }

        @Override
        public ConnectResponse response() {
            return r;
        }

        @Override
        public String heartbeatTopic() {
            return r.getHeartbeatTopic();
        }

        @Override
        public MessagingTopics topics() {
            return r.getMessagingTopics();
        }

        @Override
        public SyncTopics syncTopics() {
            return r.getSyncTopics();
        }

        @Override
        public UUID serverId() {
            return r.getServerId();
        }

        @Override
        public UUID tenantId() {
            return r.getTenantId();
        }

        @Override
        public String tenantSlug() {
            return r.getTenantSlug();
        }

        @Override
        public String serverSlug() {
            return r.getServerSlug();
        }

        @Override
        public String serverName() {
            return r.getServerName();
        }

        @Override
        public KafkaCredentials kafka() {
            return r.getKafka();
        }
    }

    /** Test seam: without it initKafka skips the {@code registry != null} branch. */
    static void primeModuleRegistryForTesting() {
        moduleRegistry = new ModuleRegistry();
    }

    private static void shutdownDeferredReplies() {
        DeferredReplies deferred = deferredReplies;
        if (deferred != null) {
            try {
                deferred.shutdown();
            } catch (Throwable t) {
                log.error("DeferredReplies.shutdown threw {}", t.getClass().getName(), t);
            }
            deferredReplies = null;
        }
    }
}
