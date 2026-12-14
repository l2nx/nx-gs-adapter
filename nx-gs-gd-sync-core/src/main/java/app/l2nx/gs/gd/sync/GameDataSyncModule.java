package app.l2nx.gs.gd.sync;

import app.l2nx.gs.adapter.api.domain.character.CharacterRace;
import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassRef;
import app.l2nx.gs.adapter.api.kafka.commands.CommandResult;
import app.l2nx.gs.adapter.api.kafka.commands.gd.GdResyncCommand;
import app.l2nx.gs.adapter.api.kafka.commands.gd.GdResyncResult;
import app.l2nx.gs.adapter.api.kafka.ops.model.EntityState;
import app.l2nx.gs.adapter.api.kafka.ops.model.EntityStats;
import app.l2nx.gs.adapter.api.kafka.ops.model.ModuleStates;
import app.l2nx.gs.adapter.api.kafka.ops.model.ModuleStatus;
import app.l2nx.gs.adapter.api.kafka.sync.gd.armorsettemplate.ArmorSetTemplate;
import app.l2nx.gs.adapter.api.kafka.sync.gd.attribute.AttributeStone;
import app.l2nx.gs.adapter.api.kafka.sync.gd.augmentation.lifestone.LifeStone;
import app.l2nx.gs.adapter.api.kafka.sync.gd.augmentation.targetgroup.AugmentationTargetGroup;
import app.l2nx.gs.adapter.api.kafka.sync.gd.classtemplate.ClassTemplate;
import app.l2nx.gs.adapter.api.kafka.sync.gd.enchant.EnchantScroll;
import app.l2nx.gs.adapter.api.kafka.sync.gd.enchant.EnchantSupportItem;
import app.l2nx.gs.adapter.api.kafka.sync.gd.experiencelevel.ExperienceLevel;
import app.l2nx.gs.adapter.api.kafka.sync.gd.fishing.FishingBait;
import app.l2nx.gs.adapter.api.kafka.sync.gd.fishing.FishingRod;
import app.l2nx.gs.adapter.api.kafka.sync.gd.fishing.FishingShot;
import app.l2nx.gs.adapter.api.kafka.sync.gd.gearscore.GearScoreRuleset;
import app.l2nx.gs.adapter.api.kafka.sync.gd.instancetemplate.InstanceTemplate;
import app.l2nx.gs.adapter.api.kafka.sync.gd.itemoption.ItemOption;
import app.l2nx.gs.adapter.api.kafka.sync.gd.itemtemplate.ItemTemplate;
import app.l2nx.gs.adapter.api.kafka.sync.gd.location.Location;
import app.l2nx.gs.adapter.api.kafka.sync.gd.npctemplate.NpcTemplate;
import app.l2nx.gs.adapter.api.kafka.sync.gd.recipetemplate.RecipeTemplate;
import app.l2nx.gs.adapter.api.kafka.sync.gd.shop.Shop;
import app.l2nx.gs.adapter.api.kafka.sync.gd.skill.Skill;
import app.l2nx.gs.adapter.api.kafka.sync.gd.soulcrystal.SoulCrystal;
import app.l2nx.gs.adapter.api.spi.*;
import app.l2nx.gs.adapter.api.spi.capability.NxGameData;
import app.l2nx.gs.adapter.api.spi.provider.ArmorSetTemplateProvider;
import app.l2nx.gs.adapter.api.spi.provider.AttributeStoneProvider;
import app.l2nx.gs.adapter.api.spi.provider.AugmentationTargetGroupProvider;
import app.l2nx.gs.adapter.api.spi.provider.ClassTemplateProvider;
import app.l2nx.gs.adapter.api.spi.provider.EnchantScrollProvider;
import app.l2nx.gs.adapter.api.spi.provider.EnchantSupportItemProvider;
import app.l2nx.gs.adapter.api.spi.provider.ExperienceLevelProvider;
import app.l2nx.gs.adapter.api.spi.provider.FishingBaitProvider;
import app.l2nx.gs.adapter.api.spi.provider.FishingRodProvider;
import app.l2nx.gs.adapter.api.spi.provider.FishingShotProvider;
import app.l2nx.gs.adapter.api.spi.provider.GameDataReadinessProvider;
import app.l2nx.gs.adapter.api.spi.provider.GearScoreRulesetProvider;
import app.l2nx.gs.adapter.api.spi.provider.InstanceTemplateProvider;
import app.l2nx.gs.adapter.api.spi.provider.ItemOptionProvider;
import app.l2nx.gs.adapter.api.spi.provider.ItemTemplateProvider;
import app.l2nx.gs.adapter.api.spi.provider.LifeStoneProvider;
import app.l2nx.gs.adapter.api.spi.provider.LocationProvider;
import app.l2nx.gs.adapter.api.spi.provider.NpcTemplateProvider;
import app.l2nx.gs.adapter.api.spi.provider.RecipeTemplateProvider;
import app.l2nx.gs.adapter.api.spi.provider.ShopProvider;
import app.l2nx.gs.adapter.api.spi.provider.SkillProvider;
import app.l2nx.gs.adapter.api.spi.provider.SoulCrystalProvider;
import app.l2nx.gs.commons.concurrent.DaemonThreadFactory;
import app.l2nx.gs.commons.concurrent.SafeRunnable;
import app.l2nx.gs.commons.spi.ServiceProviders;
import app.l2nx.gs.commons.spi.SingleProvider;
import app.l2nx.gs.kafka.KafkaException;
import app.l2nx.gs.kafka.NxKafka;
import app.l2nx.gs.log.NxLog;
import app.l2nx.gs.log.NxLogFactory;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToLongFunction;
import org.apache.kafka.clients.producer.Callback;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.jspecify.annotations.Nullable;

/**
 * Publishes game-data catalogs onto the {@code gd} sync stream, one {@link EntitySync} per present provider SPI.
 * Every pass is gated on {@link GameDataReadinessProvider}: the adapter connects before the datapack is parsed.
 */
public final class GameDataSyncModule implements AdapterModule {

    private static final NxLog log = NxLogFactory.getLogger(GameDataSyncModule.class);

    static final String NAME = "gd-sync";

    static final String STATE_INIT = ModuleStates.INIT;
    static final String STATE_DISABLED = ModuleStates.DISABLED;
    static final String STATE_FAILED = ModuleStates.FAILED;
    static final String STATE_ACTIVE = ModuleStates.ACTIVE;

    private final List<EntityDescriptor<?, ?>> descriptors;
    private final GameDataSender sender;
    private final GameDataSyncConfig config;
    private final List<GameDataReadinessProvider> readinessProviders;

    static final long READINESS_POLL_INTERVAL_SECONDS = 5L;

    /** Deliberately separate from the publisher's null-snapshot grace: they share a value by coincidence. */
    static final long READINESS_GRACE_MS = 15L * 60L * 1000L;

    private final AtomicBoolean snapshotRunning = new AtomicBoolean(false);
    private final AtomicBoolean rerunRequested = new AtomicBoolean(false);
    private final AtomicBoolean readinessProbeFailed = new AtomicBoolean(false);

    private final Object schedulerLock = new Object();

    private volatile String state = STATE_INIT;
    private volatile ConnectContext context;
    private volatile GameDataSnapshotPublisher publisher;
    private volatile List<EntitySync<?>> entitySyncs = Collections.emptyList();
    private volatile GameDataReadinessProvider readiness;
    private volatile EscalationTracker readinessTracker;

    private ScheduledExecutorService scheduler;
    private ScheduledFuture<?> readinessPoll;
    private boolean schedulerShutdown;

    public GameDataSyncModule() {
        this(defaultDescriptors(), GameDataSyncModule::sendViaNxKafka, GameDataSyncConfig.fromProductionChain());
    }

    GameDataSyncModule(List<EntityDescriptor<?, ?>> descriptors, GameDataSender sender) {
        this(descriptors, sender, GameDataSyncConfig.defaults());
    }

    GameDataSyncModule(List<EntityDescriptor<?, ?>> descriptors, GameDataSender sender, GameDataSyncConfig config) {
        this(descriptors, sender, config, null);
    }

    /** {@code readinessProviders == null} means discover via ServiceLoader; explicit lists let tests express "none"/"two". */
    GameDataSyncModule(
            List<EntityDescriptor<?, ?>> descriptors,
            GameDataSender sender,
            GameDataSyncConfig config,
            List<GameDataReadinessProvider> readinessProviders) {
        this.descriptors = descriptors;
        this.sender = sender;
        this.config = config;
        this.readinessProviders = readinessProviders;
    }

    /** Order is the snapshot/heartbeat order. */
    static List<EntityDescriptor<?, ?>> defaultDescriptors() {
        List<EntityDescriptor<?, ?>> list = new ArrayList<EntityDescriptor<?, ?>>();
        list.add(new EntityDescriptor<ItemTemplateProvider, ItemTemplate>(
                ItemTemplateProvider.class, ItemTemplateProvider::entityName, ItemTemplateProvider::snapshot, t ->
                        (long) t.getId()));
        list.add(new EntityDescriptor<NpcTemplateProvider, NpcTemplate>(
                NpcTemplateProvider.class, NpcTemplateProvider::entityName, NpcTemplateProvider::snapshot, t ->
                        (long) t.getId()));
        list.add(new EntityDescriptor<SkillProvider, Skill>(
                SkillProvider.class, SkillProvider::entityName, SkillProvider::snapshot, t -> (long) t.getId()));
        list.add(new EntityDescriptor<RecipeTemplateProvider, RecipeTemplate>(
                RecipeTemplateProvider.class, RecipeTemplateProvider::entityName, RecipeTemplateProvider::snapshot, t ->
                        (long) t.getId()));
        list.add(new EntityDescriptor<ArmorSetTemplateProvider, ArmorSetTemplate>(
                ArmorSetTemplateProvider.class,
                ArmorSetTemplateProvider::entityName,
                ArmorSetTemplateProvider::snapshot,
                t -> (long) t.getId()));
        list.add(new EntityDescriptor<SoulCrystalProvider, SoulCrystal>(
                SoulCrystalProvider.class, SoulCrystalProvider::entityName, SoulCrystalProvider::snapshot, t ->
                        (long) t.getItemTemplateId()));
        list.add(new EntityDescriptor<ExperienceLevelProvider, ExperienceLevel>(
                ExperienceLevelProvider.class,
                ExperienceLevelProvider::entityName,
                ExperienceLevelProvider::snapshot,
                t -> (long) t.getLevel()));
        list.add(new EntityDescriptor<ClassTemplateProvider, ClassTemplate>(
                ClassTemplateProvider.class,
                ClassTemplateProvider::entityName,
                ClassTemplateProvider::snapshot,
                GameDataSyncModule::classTemplatePk));
        list.add(new EntityDescriptor<InstanceTemplateProvider, InstanceTemplate>(
                InstanceTemplateProvider.class,
                InstanceTemplateProvider::entityName,
                InstanceTemplateProvider::snapshot,
                t -> (long) t.getId()));
        list.add(new EntityDescriptor<ItemOptionProvider, ItemOption>(
                ItemOptionProvider.class, ItemOptionProvider::entityName, ItemOptionProvider::snapshot, t ->
                        (long) t.getId()));
        list.add(new EntityDescriptor<AugmentationTargetGroupProvider, AugmentationTargetGroup>(
                AugmentationTargetGroupProvider.class,
                AugmentationTargetGroupProvider::entityName,
                AugmentationTargetGroupProvider::snapshot,
                t -> (long) t.getId()));
        list.add(new EntityDescriptor<LifeStoneProvider, LifeStone>(
                LifeStoneProvider.class, LifeStoneProvider::entityName, LifeStoneProvider::snapshot, t ->
                        (long) t.getItemTemplateId()));
        list.add(new EntityDescriptor<FishingBaitProvider, FishingBait>(
                FishingBaitProvider.class, FishingBaitProvider::entityName, FishingBaitProvider::snapshot, t ->
                        (long) t.getItemTemplateId()));
        list.add(new EntityDescriptor<FishingRodProvider, FishingRod>(
                FishingRodProvider.class, FishingRodProvider::entityName, FishingRodProvider::snapshot, t ->
                        (long) t.getItemTemplateId()));
        list.add(new EntityDescriptor<FishingShotProvider, FishingShot>(
                FishingShotProvider.class, FishingShotProvider::entityName, FishingShotProvider::snapshot, t ->
                        (long) t.getItemTemplateId()));
        list.add(new EntityDescriptor<EnchantScrollProvider, EnchantScroll>(
                EnchantScrollProvider.class, EnchantScrollProvider::entityName, EnchantScrollProvider::snapshot, t ->
                        (long) t.getItemTemplateId()));
        list.add(new EntityDescriptor<EnchantSupportItemProvider, EnchantSupportItem>(
                EnchantSupportItemProvider.class,
                EnchantSupportItemProvider::entityName,
                EnchantSupportItemProvider::snapshot,
                t -> (long) t.getItemTemplateId()));
        list.add(new EntityDescriptor<AttributeStoneProvider, AttributeStone>(
                AttributeStoneProvider.class, AttributeStoneProvider::entityName, AttributeStoneProvider::snapshot, t ->
                        (long) t.getItemTemplateId()));
        list.add(new EntityDescriptor<ShopProvider, Shop>(
                ShopProvider.class, ShopProvider::entityName, ShopProvider::snapshot, GameDataSyncModule::shopPk));
        // empty publishes count=0, on which the platform deletes the server's ruleset
        list.add(new EntityDescriptor<GearScoreRulesetProvider, GearScoreRuleset>(
                GearScoreRulesetProvider.class,
                GearScoreRulesetProvider::entityName,
                p -> p.snapshot().map(Collections::singletonList).orElse(Collections.<GearScoreRuleset>emptyList()),
                t -> 0L));
        list.add(new EntityDescriptor<LocationProvider, Location>(
                LocationProvider.class, LocationProvider::entityName, LocationProvider::snapshot, null));
        return Collections.unmodifiableList(list);
    }

    /** One value per node (token, tier, race): the token alone repeats across tiers and races. */
    static long classTemplatePk(ClassTemplate t) {
        CharacterClassRef clazz = t.getClazz();
        if (clazz == null) {
            return -1L;
        }
        CharacterRace race = t.getRace();
        return clazz.getClazz().ordinal() * 10_000L
                + clazz.getTier().ordinal() * 100L
                + (race == null ? 0 : race.ordinal() + 1);
    }

    /**
     * {@code type} and {@code id} packed into the numeric envelope pk: the id alone repeats across types. Every int id
     * fits a span of 10^10, so two shops never share a pk.
     */
    static long shopPk(Shop t) {
        return t.getType().ordinal() * 10_000_000_000L + t.getId();
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void onConnect(ConnectContext ctx) {
        this.context = ctx;
        if (ctx == null
                || ctx.getSyncTopics() == null
                || ctx.getSyncTopics().getGd() == null
                || ctx.getSyncTopics().getGd().isEmpty()) {
            log.warn("ConnectContext carries no gd sync topics — gd-sync DISABLED. "
                    + "Platform must publish an entity -> topic map under syncTopics.gd in /connect "
                    + "for the module to run.");
            state = STATE_DISABLED;
            return;
        }

        List<EntitySync<?>> resolved = new ArrayList<EntitySync<?>>(descriptors.size());
        for (EntityDescriptor<?, ?> d : descriptors) {
            EntitySync<?> sync;
            try {
                sync = d.resolve();
            } catch (DuplicateProviderException dup) {
                log.error("{}. gd-sync FAILED.", dup.getMessage());
                state = STATE_FAILED;
                return;
            }
            if (sync != null) {
                log.info("{} resolved: entity={}", d.spiName(), sync.entityName());
                resolved.add(sync);
            }
        }
        if (resolved.isEmpty()) {
            log.warn("No gd template provider SPI registered — gd-sync DISABLED. Register an "
                    + "ItemTemplateProvider, NpcTemplateProvider, SkillProvider and/or one of the "
                    + "recipe/armor-set/soul-crystal/class/instance/item-option/augmentation-target-group/"
                    + "life-stone/fishing-bait/fishing-rod/fishing-shot/enchant-scroll/enchant-support-item/"
                    + "attribute-stone/location "
                    + "providers via META-INF/services to "
                    + "enable game-data sync.");
            state = STATE_DISABLED;
            return;
        }

        SingleProvider<GameDataReadinessProvider> discovered = ServiceProviders.single(
                GameDataReadinessProvider.class,
                readinessProviders != null ? readinessProviders : loadProviders(GameDataReadinessProvider.class));
        if (discovered.ambiguous()) {
            log.error("{}. gd-sync FAILED.", discovered.ambiguity());
            state = STATE_FAILED;
            return;
        }
        this.readiness = discovered.get();
        this.readinessTracker = new EscalationTracker(READINESS_GRACE_MS, System::currentTimeMillis);
        this.readinessProbeFailed.set(false);
        resetSchedulerShutdown();
        if (readiness != null) {
            log.info(
                    "GameDataReadinessProvider resolved: {}",
                    readiness.getClass().getName());
        }

        this.entitySyncs = Collections.unmodifiableList(resolved);
        this.publisher = new GameDataSnapshotPublisher(sender);
        registerResyncHandler(ctx);
        state = STATE_ACTIVE;
    }

    /** No provider = always ready; a throwing one = NOT ready, to avoid publishing from an unloaded host. */
    private boolean hostReady() {
        GameDataReadinessProvider provider = readiness;
        if (provider == null) {
            return true;
        }
        try {
            boolean ready = provider.ready();
            readinessProbeFailed.compareAndSet(true, false);
            return ready;
        } catch (Throwable t) {
            if (readinessProbeFailed.compareAndSet(false, true)) {
                log.warn(
                        "GameDataReadinessProvider {} threw {} — treating the host as not ready",
                        provider.getClass().getName(),
                        t.getClass().getName(),
                        t);
            }
            return false;
        }
    }

    private void registerResyncHandler(ConnectContext ctx) {
        try {
            ctx.commands().on(GdResyncCommand.class, this::handleGdResync);
        } catch (Throwable t) {
            log.warn(
                    "Failed to register gd-sync resync command handler: {}",
                    t.getClass().getName(),
                    t);
        }
    }

    CommandResult<GdResyncResult> handleGdResync(GdResyncCommand cmd, CommandContext cctx) {
        final ConnectContext ctx = context;
        final GameDataSnapshotPublisher pub = publisher;
        List<EntitySync<?>> syncs = entitySyncs;
        if (!STATE_ACTIVE.equals(state) || ctx == null || pub == null || syncs.isEmpty()) {
            return CommandResult.unavailable("gd-sync module is not active");
        }
        if (!hostReady()) {
            // acking and then publishing nothing would leave the platform waiting for a snapshot
            return CommandResult.unavailable("gd-sync host game data is not ready yet");
        }
        List<String> entityNames = registeredEntityNames(syncs);
        try {
            ctx.io().execute(() -> runAllSnapshots(ctx, pub));
        } catch (Throwable t) {
            log.error(
                    "gd-sync resync dispatch threw {} — no snapshot scheduled",
                    t.getClass().getName(),
                    t);
            return CommandResult.unavailable("gd-sync could not schedule the snapshot");
        }
        return CommandResult.ok(
                GdResyncResult.builder().acceptedEntities(entityNames).build());
    }

    private static List<String> registeredEntityNames(List<EntitySync<?>> syncs) {
        List<String> names = new ArrayList<String>(syncs.size());
        for (EntitySync<?> sync : syncs) {
            names.add(sync.entityName());
        }
        return names;
    }

    @Override
    public void start() {
        if (!STATE_ACTIVE.equals(state)) {
            return;
        }
        final ConnectContext ctx = context;
        final GameDataSnapshotPublisher pub = publisher;
        if (ctx == null || pub == null) {
            log.error("gd-sync.start: missing dependency (context/publisher) — staying {}", state);
            return;
        }

        try {
            NxGameData gameData = ctx.gameData();
            gameData.registerSnapshotTrigger(() -> runAllSnapshots(ctx, pub));
        } catch (Throwable t) {
            log.warn(
                    "Failed to register gd-sync snapshot trigger: {}",
                    t.getClass().getName(),
                    t);
        }

        if (hostReady()) {
            dispatchSnapshot(ctx, pub);
        } else {
            log.info("gd-sync: host game data not ready — deferring the initial snapshot");
            startReadinessPolling(ctx, pub);
        }

        startResyncScheduler(ctx, pub);
    }

    private void dispatchSnapshot(ConnectContext ctx, GameDataSnapshotPublisher pub) {
        try {
            Executor io = ctx.io();
            io.execute(() -> runAllSnapshots(ctx, pub));
        } catch (Throwable t) {
            log.error(
                    "gd-sync snapshot dispatch threw {} — no snapshot published",
                    t.getClass().getName(),
                    t);
        }
    }

    /** Fallback for hosts that never call {@code publishSnapshot()} themselves. */
    private void startReadinessPolling(ConnectContext ctx, GameDataSnapshotPublisher pub) {
        synchronized (schedulerLock) {
            if (readinessPoll != null) {
                return;
            }
            ScheduledExecutorService exec = ensureScheduler();
            if (exec == null) {
                return;
            }
            Runnable probe = SafeRunnable.wrap(() -> pollReadinessOnce(ctx, pub), log);
            readinessPoll = exec.scheduleWithFixedDelay(
                    probe, READINESS_POLL_INTERVAL_SECONDS, READINESS_POLL_INTERVAL_SECONDS, TimeUnit.SECONDS);
        }
    }

    void pollReadinessOnce(ConnectContext ctx, GameDataSnapshotPublisher pub) {
        if (hostReady()) {
            dispatchSnapshot(ctx, pub);
            return;
        }
        EscalationTracker tracker = readinessTracker;
        if (tracker != null && tracker.observe() == EscalationTracker.Stage.ESCALATED) {
            log.error(
                    "gd-sync: host game data still not ready after {} minutes — no catalog will sync "
                            + "until the host reports ready",
                    READINESS_GRACE_MS / 60000L);
        }
    }

    private void cancelReadinessPolling() {
        synchronized (schedulerLock) {
            ScheduledFuture<?> poll = readinessPoll;
            readinessPoll = null;
            if (poll != null) {
                poll.cancel(false);
            }
        }
    }

    boolean readinessPollArmed() {
        synchronized (schedulerLock) {
            return readinessPoll != null;
        }
    }

    private void startResyncScheduler(ConnectContext ctx, GameDataSnapshotPublisher pub) {
        if (!config.scheduledResyncEnabled()) {
            return;
        }
        final int hours = config.resyncIntervalHours();
        Runnable tick = SafeRunnable.wrap(() -> runAllSnapshots(ctx, pub), log);
        synchronized (schedulerLock) {
            ScheduledExecutorService exec = ensureScheduler();
            if (exec == null) {
                return;
            }
            exec.scheduleWithFixedDelay(tick, hours, hours, TimeUnit.HOURS);
        }
        log.info("gd-sync scheduled resync enabled — every {}h", hours);
    }

    /** Returns {@code null} after shutdown: start() and stop() race on different threads, and a late call must not resurrect the daemon. */
    private ScheduledExecutorService ensureScheduler() {
        assert Thread.holdsLock(schedulerLock);
        if (schedulerShutdown) {
            return null;
        }
        if (scheduler == null) {
            scheduler =
                    Executors.newSingleThreadScheduledExecutor(DaemonThreadFactory.named("nx-gd-sync-scheduler", log));
        }
        return scheduler;
    }

    private void shutdownScheduler() {
        ScheduledExecutorService exec;
        synchronized (schedulerLock) {
            schedulerShutdown = true;
            ScheduledFuture<?> poll = readinessPoll;
            readinessPoll = null;
            if (poll != null) {
                poll.cancel(false);
            }
            exec = scheduler;
            scheduler = null;
        }
        if (exec != null) {
            exec.shutdownNow();
        }
    }

    private void resetSchedulerShutdown() {
        synchronized (schedulerLock) {
            schedulerShutdown = false;
        }
    }

    @Override
    public void stop() {
        shutdownScheduler();
    }

    @Override
    public void onDisconnect() {
        shutdownScheduler();
        readiness = null;
        readinessTracker = null;
        entitySyncs = Collections.emptyList();
        context = null;
        publisher = null;
        state = STATE_INIT;
    }

    @Override
    public ModuleStatus currentStatus() {
        String currentState = state;
        ModuleStatus.Stats stats;
        if (STATE_ACTIVE.equals(currentState)) {
            List<EntitySync<?>> syncs = entitySyncs;
            List<EntityStats> entities = new ArrayList<EntityStats>(syncs.size());
            for (EntitySync<?> sync : syncs) {
                entities.add(sync.toStats());
            }
            stats = ModuleStatus.Stats.builder()
                    .entities(Collections.unmodifiableList(entities))
                    .build();
        } else {
            stats = ModuleStatus.Stats.empty();
        }
        return ModuleStatus.builder()
                .name(NAME)
                .state(currentState)
                .stats(stats)
                .build();
    }

    /**
     * Coalesces concurrent triggers into one runner; {@code rerunRequested} is set before contending for the
     * running flag, so a trigger landing in the tail of a pass is not lost.
     */
    private void runAllSnapshots(ConnectContext ctx, GameDataSnapshotPublisher pub) {
        // stale task from a previous connection must not publish against the new one's serverId/topics
        if (!STATE_ACTIVE.equals(state) || ctx != context) {
            return;
        }
        // gate the whole pass: gearscore's Optional.empty() cannot express "not ready"
        if (!hostReady()) {
            // re-arms after a host goes unready again (datapack reload)
            startReadinessPolling(ctx, pub);
            return;
        }
        // cancelled here, not in the poll, so a boot cannot publish the whole catalog twice
        cancelReadinessPolling();
        rerunRequested.set(true);
        while (snapshotRunning.compareAndSet(false, true)) {
            try {
                do {
                    rerunRequested.set(false);
                    for (EntitySync<?> sync : entitySyncs) {
                        sync.run(pub, ctx);
                    }
                } while (rerunRequested.get() && hostReady());
            } finally {
                snapshotRunning.set(false);
            }
            if (!rerunRequested.get()) {
                return;
            }
        }
    }

    private static <T> List<T> loadProviders(Class<T> spi) {
        return ServiceProviders.loadAll(spi, GameDataSyncModule.class);
    }

    private static void sendViaNxKafka(ProducerRecord<byte[], Object> record, Callback callback) {
        try {
            NxKafka.instance().sendBytesKeyRecord(record, callback);
        } catch (KafkaException notConfigured) {
            log.warn("NxKafka not configured — gd-sync send dropped (topic={})", record.topic());
            invokeCallback(callback, notConfigured);
        } catch (Throwable senderFailure) {
            log.warn(
                    "NxKafka.sendBytesKeyRecord threw {} — invoking callback exceptionally",
                    senderFailure.getClass().getName());
            invokeCallback(
                    callback,
                    senderFailure instanceof Exception
                            ? (Exception) senderFailure
                            : new RuntimeException(senderFailure));
        }
    }

    private static void invokeCallback(Callback callback, Exception cause) {
        try {
            callback.onCompletion(null, cause);
        } catch (Throwable t) {
            log.warn("gd-sync sender callback threw {}", t.getClass().getName());
        }
    }

    static final class EntityDescriptor<P, T> {

        private final Class<P> spi;
        private final Function<P, String> entityNameFn;
        private final Function<P, Collection<T>> snapshotFn;
        private final @Nullable ToLongFunction<T> pkFn;

        /** {@code pkFn == null}: the records have no numeric identity, the pk is the position in the burst. */
        EntityDescriptor(
                Class<P> spi,
                Function<P, String> entityNameFn,
                Function<P, Collection<T>> snapshotFn,
                @Nullable ToLongFunction<T> pkFn) {
            this.spi = spi;
            this.entityNameFn = entityNameFn;
            this.snapshotFn = snapshotFn;
            this.pkFn = pkFn;
        }

        /** Returns {@code null} when no provider is registered; more than one is ambiguous and throws. */
        EntitySync<T> resolve() {
            SingleProvider<P> providers = ServiceProviders.single(spi, loadProviders(spi));
            if (providers.ambiguous()) {
                throw new DuplicateProviderException(providers.ambiguity());
            }
            final P provider = providers.get();
            if (provider == null) {
                return null;
            }
            return new EntitySync<T>(entityNameFn.apply(provider), () -> snapshotFn.apply(provider), pkFn);
        }

        String spiName() {
            return spi.getSimpleName();
        }
    }

    private static final class DuplicateProviderException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        DuplicateProviderException(String ambiguity) {
            super(ambiguity);
        }
    }

    private static final class EntitySync<T> {

        private final String entityName;
        private final Supplier<Collection<T>> snapshotSupplier;
        private final @Nullable ToLongFunction<T> pkOf;

        private final AtomicLong published = new AtomicLong();
        private volatile long lastSyncAtEpochMs;
        private volatile int lastSnapshotItemCount;
        private volatile boolean lastSnapshotComplete;

        EntitySync(String entityName, Supplier<Collection<T>> snapshotSupplier, @Nullable ToLongFunction<T> pkOf) {
            this.entityName = entityName;
            this.snapshotSupplier = snapshotSupplier;
            this.pkOf = pkOf;
        }

        String entityName() {
            return entityName;
        }

        void run(GameDataSnapshotPublisher pub, ConnectContext ctx) {
            try {
                String topic = ctx.getSyncTopics().getGd().get(entityName);
                Collection<T> items;
                try {
                    items = snapshotSupplier.get();
                } catch (Throwable t) {
                    log.error(
                            "gd-sync provider for entity '{}' threw {} pulling snapshot — burst aborted",
                            entityName,
                            t.getClass().getName(),
                            t);
                    lastSnapshotComplete = false;
                    return;
                }
                GameDataSnapshotPublisher.Result result = pkOf == null
                        ? pub.publishSnapshotByPosition(entityName, items, ctx.getServerId(), topic)
                        : pub.publishSnapshot(entityName, items, pkOf, ctx.getServerId(), topic);
                if (result != null) {
                    published.addAndGet(result.count());
                    lastSnapshotItemCount = result.count();
                    lastSnapshotComplete = result.complete();
                    if (result.complete()) {
                        lastSyncAtEpochMs = System.currentTimeMillis();
                    }
                } else {
                    lastSnapshotComplete = false;
                }
            } catch (Throwable t) {
                log.error(
                        "gd-sync snapshot run for entity '{}' threw {}",
                        entityName,
                        t.getClass().getName(),
                        t);
            }
        }

        EntityStats toStats() {
            // lastSyncEpochMs stays 0 until a complete burst: "never synced" vs "degraded"
            return EntityStats.builder()
                    .name(entityName)
                    .state(lastSnapshotComplete ? EntityState.HEALTHY : EntityState.DEGRADED)
                    .rowCount((long) lastSnapshotItemCount)
                    .lastSyncEpochMs(lastSyncAtEpochMs)
                    .build();
        }
    }
}
