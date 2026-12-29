package app.l2nx.gs.adapter.core.events;

import static org.junit.jupiter.api.Assertions.*;

import app.l2nx.gs.adapter.api.kafka.NxHeaders;
import app.l2nx.gs.adapter.api.kafka.events.character.CharacterPresenceEvent;
import app.l2nx.gs.adapter.api.kafka.events.character.SessionResultCheckpointEvent;
import app.l2nx.gs.adapter.api.kafka.events.character.model.LogoutReason;
import app.l2nx.gs.adapter.api.kafka.events.character.model.SessionSource;
import app.l2nx.gs.adapter.api.kafka.events.premiumpurchase.PremiumPurchaseEvent;
import app.l2nx.gs.adapter.api.kafka.ops.model.EventsStats;
import app.l2nx.gs.adapter.api.kafka.ops.model.ModuleStatus;
import app.l2nx.gs.commons.UUIDv7;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.Header;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EventsPublisherTest {

    private EventsPublisher publisher;

    @AfterEach
    void tearDown() {
        if (publisher != null) {
            publisher.stop();
        }
    }

    @Test
    void enqueue_shouldDispatchToSender_throughDaemonThread() throws InterruptedException {
        ConcurrentLinkedQueue<ProducerRecord<byte[], Object>> sent =
                new ConcurrentLinkedQueue<ProducerRecord<byte[], Object>>();
        CountDownLatch latch = new CountDownLatch(1);
        EventsPublisher.Sender sender = (record, callback) -> {
            sent.add(record);
            callback.onCompletion(null, null);
            latch.countDown();
        };

        Map<String, String> topics = Collections.singletonMap("premiumpurchase", "acme.gs.events.premiumpurchase");
        publisher = new EventsPublisher(
                topics, sender, cfg(100, EventsPublisher.DropPolicy.OLDEST, 500L), new EventTypeRegistry());
        publisher.start();

        PremiumPurchaseEvent event = PremiumPurchaseEvent.builder()
                .eventId(UUIDv7.generate())
                .characterId(42L)
                .build();
        EventTypeBinding binding = new EventTypeRegistry().lookup(PremiumPurchaseEvent.class);
        publisher.enqueue(new EventEnvelope(event, binding));

        assertTrue(latch.await(2, TimeUnit.SECONDS), "sender not invoked within 2s");
        ProducerRecord<byte[], Object> record = sent.peek();
        assertNotNull(record);
        assertEquals("acme.gs.events.premiumpurchase", record.topic());

        long extracted = ByteBuffer.wrap(record.key()).getLong();
        assertEquals(42L, extracted);

        Header header = record.headers().lastHeader(NxHeaders.MESSAGE_TYPE);
        assertNotNull(header);
        assertEquals("PremiumPurchaseEvent", new String(header.value(), StandardCharsets.UTF_8));
        assertEquals(1, record.headers().toArray().length);

        assertEquals(1L, publisher.publishedTotal());
        assertEquals(0L, publisher.droppedTotal());
        assertEquals(0L, publisher.failedTotal());
    }

    @Test
    void enqueue_shouldEvictOldestEnvelope_inDropOldestMode_verifyingOrder() throws InterruptedException {
        ConcurrentLinkedQueue<Long> drained = new ConcurrentLinkedQueue<Long>();
        CountDownLatch latch = new CountDownLatch(2);
        EventsPublisher.Sender sender = (record, callback) -> {
            drained.add(ByteBuffer.wrap(record.key()).getLong());
            callback.onCompletion(null, null);
            latch.countDown();
        };

        Map<String, String> topics = Collections.singletonMap("premiumpurchase", "acme.gs.events.premiumpurchase");
        EventTypeRegistry registry = new EventTypeRegistry();
        // shutdownDrainMs=0 keeps tearDown fast; daemon-poll grace suffices to drain
        publisher = new EventsPublisher(topics, sender, cfg(2, EventsPublisher.DropPolicy.OLDEST, 0L), registry);
        EventTypeBinding binding = registry.lookup(PremiumPurchaseEvent.class);

        // enqueue before start: otherwise the daemon may drain 1 before 3 arrives, hiding the eviction
        publisher.enqueue(envelope(1L, binding));
        publisher.enqueue(envelope(2L, binding));
        publisher.enqueue(envelope(3L, binding));
        publisher.start();

        assertTrue(latch.await(2, TimeUnit.SECONDS), "daemon did not drain in 2s");
        assertEquals(2, drained.size());
        assertEquals(Long.valueOf(2L), drained.poll());
        assertEquals(Long.valueOf(3L), drained.poll());
        assertEquals(1L, publisher.droppedTotal());
    }

    @Test
    void enqueue_shouldNoOp_forNullEnvelope() {
        publisher = new EventsPublisher(
                Collections.emptyMap(),
                noopSender(),
                cfg(5, EventsPublisher.DropPolicy.OLDEST, 0L),
                new EventTypeRegistry());

        publisher.enqueue(null);

        assertEquals(0, publisher.queueDepth());
        assertEquals(0L, publisher.droppedTotal());
    }

    @Test
    void currentStatus_shouldReportDisabledFamilies_whenTopicMissing() {
        publisher = new EventsPublisher(
                Collections.emptyMap(),
                noopSender(),
                cfg(5, EventsPublisher.DropPolicy.OLDEST, 0L),
                new EventTypeRegistry());

        ModuleStatus status = publisher.currentStatus();

        assertEquals("events", status.getName());
        EventsStats stats = status.getStats().getEvents().orElseThrow(() -> new AssertionError("missing events stats"));
        List<String> disabled = stats.getDisabledFamilies();
        assertTrue(
                disabled.contains("premiumpurchase"),
                "expected 'premiumpurchase' in disabled-families, got " + disabled);
    }

    @Test
    void currentStatus_shouldReportNoDisabledFamilies_whenAllConfigured() {
        Map<String, String> topics = new HashMap<String, String>();
        topics.put("premiumpurchase", "acme.gs.events.premiumpurchase");
        topics.put("serveronline", "acme.gs.events.serveronline");
        topics.put("privatestore", "acme.gs.events.privatestore");
        topics.put("character", "acme.gs.events.character");
        topics.put("characterlog", "acme.gs.events.character.log");
        topics.put("npc", "acme.gs.events.npc");
        topics.put("mail", "acme.gs.events.mail");
        topics.put("privatetrade", "acme.gs.events.privatetrade");
        topics.put("olympiad", "acme.gs.events.olympiad");
        topics.put("account", "acme.ls.events.account");
        topics.put("gameevents", "acme.gs.events.gameevents");
        topics.put("castle", "acme.gs.events.castle");
        topics.put("fortress", "acme.gs.events.fortress");
        topics.put("clanhall", "acme.gs.events.clanhall");
        topics.put("clan", "acme.gs.events.clan");
        topics.put("sync", "acme.gs.events.sync");
        topics.put("chat", "acme.gs.events.chat");
        publisher = new EventsPublisher(
                topics, noopSender(), cfg(5, EventsPublisher.DropPolicy.OLDEST, 0L), new EventTypeRegistry());

        ModuleStatus status = publisher.currentStatus();

        EventsStats stats = status.getStats().getEvents().orElseThrow(() -> new AssertionError("missing events stats"));
        assertTrue(stats.getDisabledFamilies().isEmpty());
    }

    @Test
    void currentStatus_shouldExposeQueueCapacityAndDepth() {
        publisher = new EventsPublisher(
                Collections.emptyMap(),
                noopSender(),
                cfg(7, EventsPublisher.DropPolicy.OLDEST, 0L),
                new EventTypeRegistry());

        EventsStats stats = publisher
                .currentStatus()
                .getStats()
                .getEvents()
                .orElseThrow(() -> new AssertionError("missing events stats"));
        assertEquals(7, stats.getQueueCapacity());
        assertEquals(0, stats.getQueueDepth());
    }

    @Test
    void flush_shouldDrainQueueAndInvokeProducerFlush() {
        ConcurrentLinkedQueue<Long> sent = new ConcurrentLinkedQueue<Long>();
        EventsPublisher.Sender sender = (record, callback) -> {
            sent.add(ByteBuffer.wrap(record.key()).getLong());
            callback.onCompletion(null, null);
        };
        java.util.concurrent.atomic.AtomicInteger flushes = new java.util.concurrent.atomic.AtomicInteger();
        EventsPublisher.ProducerFlusher flusher = timeoutMs -> flushes.incrementAndGet() > 0;

        Map<String, String> topics = Collections.singletonMap("premiumpurchase", "acme.gs.events.premiumpurchase");
        EventTypeRegistry registry = new EventTypeRegistry();
        publisher =
                new EventsPublisher(topics, sender, flusher, cfg(10, EventsPublisher.DropPolicy.NEWEST, 0L), registry);
        EventTypeBinding binding = registry.lookup(PremiumPurchaseEvent.class);
        publisher.enqueue(envelope(1L, binding));
        publisher.enqueue(envelope(2L, binding));

        boolean completed = publisher.flush(1000L);

        assertTrue(completed);
        assertEquals(2, sent.size());
        assertEquals(0, publisher.queueDepth());
        assertEquals(1, flushes.get());
    }

    @Test
    void flush_shouldReturnTrueAndFlush_whenQueueEmpty() {
        java.util.concurrent.atomic.AtomicInteger flushes = new java.util.concurrent.atomic.AtomicInteger();
        publisher = new EventsPublisher(
                Collections.emptyMap(),
                noopSender(),
                timeoutMs -> flushes.incrementAndGet() > 0,
                cfg(10, EventsPublisher.DropPolicy.NEWEST, 0L),
                new EventTypeRegistry());

        assertTrue(publisher.flush(1000L));
        assertEquals(1, flushes.get());
    }

    @Test
    void flush_shouldReturnFalse_whenTheProducerStillHoldsRecordsAtTheTimeout() {
        List<Long> timeouts = new ArrayList<Long>();
        publisher = new EventsPublisher(
                Collections.emptyMap(),
                noopSender(),
                timeoutMs -> {
                    timeouts.add(timeoutMs);
                    return false;
                },
                cfg(10, EventsPublisher.DropPolicy.NEWEST, 0L),
                new EventTypeRegistry());

        assertFalse(publisher.flush(1000L));
        assertTrue(timeouts.get(0) > 0L && timeouts.get(0) <= 1000L, "got " + timeouts);
    }

    private static EventsConfig cfg(int capacity, EventsPublisher.DropPolicy policy, long shutdownDrainMs) {
        return new EventsConfig(capacity, policy, shutdownDrainMs);
    }

    @Test
    void flush_shouldSendThePresenceEndWithoutItsResult_whenTheResultIsOverTheBudget() {
        List<ProducerRecord<byte[], Object>> sent = new ArrayList<ProducerRecord<byte[], Object>>();
        EventTypeRegistry registry = new EventTypeRegistry();
        EventsPublisher publisher = new EventsPublisher(
                Collections.singletonMap("character", "t.character"),
                (record, callback) -> sent.add(record),
                cfg(100, EventsPublisher.DropPolicy.NEWEST, 500L),
                registry);
        CharacterPresenceEvent end = CharacterPresenceEvent.builder()
                .eventId(UUIDv7.generate())
                .characterId(7L)
                .online(false)
                .source(SessionSource.CLIENT)
                .logoutReason(LogoutReason.LOGOUT)
                .result(SessionResultJsonTest.overBudget())
                .resultSequence(2)
                .build();

        publisher.enqueue(new EventEnvelope(end, registry.lookup(CharacterPresenceEvent.class)));
        publisher.flush(0L);

        assertEquals(1, sent.size());
        CharacterPresenceEvent actual = (CharacterPresenceEvent) sent.get(0).value();
        assertNull(actual.getResult());
        assertNull(actual.getResultSequence());
        assertEquals(LogoutReason.LOGOUT, actual.getLogoutReason());
    }

    @Test
    void flush_shouldDropTheCheckpointAndCountIt_whenItsBlockIsOverTheBudget() {
        List<ProducerRecord<byte[], Object>> sent = new ArrayList<ProducerRecord<byte[], Object>>();
        List<Exception> answers = new ArrayList<Exception>();
        EventTypeRegistry registry = new EventTypeRegistry();
        EventsPublisher publisher = new EventsPublisher(
                Collections.singletonMap("character", "t.character"),
                (record, callback) -> sent.add(record),
                cfg(100, EventsPublisher.DropPolicy.NEWEST, 500L),
                registry);
        SessionResultCheckpointEvent checkpoint = SessionResultCheckpointEvent.builder()
                .eventId(UUIDv7.generate())
                .sessionId(UUIDv7.generate())
                .characterId(7L)
                .sequence(3)
                .source(SessionSource.CLIENT)
                .result(SessionResultJsonTest.overBudget())
                .build();

        publisher.enqueue(
                new EventEnvelope(checkpoint, registry.lookup(SessionResultCheckpointEvent.class)), answers::add);
        publisher.flush(0L);

        assertTrue(sent.isEmpty());
        assertEquals(1L, publisher.droppedTotal());
        assertEquals(1, answers.size());
        assertNotNull(answers.get(0));
    }

    private static EventEnvelope envelope(long characterId, EventTypeBinding binding) {
        PremiumPurchaseEvent event = PremiumPurchaseEvent.builder()
                .eventId(UUIDv7.generate())
                .characterId(characterId)
                .build();
        return new EventEnvelope(event, binding);
    }

    private static EventsPublisher.Sender noopSender() {
        return (record, callback) -> {
            // never invoke callback — keeps publishedTotal at 0 in queue-only tests
        };
    }

    @Test
    void drainOnShutdown_shouldSendQueuedEnvelopesAndStop_whenQueueEmpties() {
        ConcurrentLinkedQueue<Long> sent = new ConcurrentLinkedQueue<Long>();
        EventsPublisher.Sender sender = (record, callback) -> {
            sent.add(ByteBuffer.wrap(record.key()).getLong());
            callback.onCompletion(null, null);
        };
        Map<String, String> topics = Collections.singletonMap("premiumpurchase", "acme.gs.events.premiumpurchase");
        EventTypeRegistry registry = new EventTypeRegistry();
        EventsPublisher drained =
                new EventsPublisher(topics, sender, cfg(10, EventsPublisher.DropPolicy.NEWEST, 5_000L), registry);
        EventTypeBinding binding = registry.lookup(PremiumPurchaseEvent.class);
        drained.enqueue(envelope(1L, binding));
        drained.enqueue(envelope(2L, binding));

        assertDoesNotThrow(drained::drainOnShutdown);
        assertEquals(2, sent.size());
        assertEquals(0L, drained.droppedTotal());
    }

    @Nested
    class SendCallbacks {

        private static final String TOPIC = "acme.gs.events.premiumpurchase";
        private final List<String> outcomes = new ArrayList<String>();
        private final EventTypeRegistry registry = new EventTypeRegistry();
        private final EventTypeBinding binding = registry.lookup(PremiumPurchaseEvent.class);

        private EventsPublisher.SendCallback recorded(String name) {
            return failure -> outcomes.add(name + ":" + (failure == null ? "acked" : failure.getMessage()));
        }

        private EventsPublisher newPublisher(
                Map<String, String> topics,
                EventsPublisher.Sender sender,
                int capacity,
                EventsPublisher.DropPolicy policy) {
            return new EventsPublisher(topics, sender, cfg(capacity, policy, 0L), registry);
        }

        @Test
        void enqueue_shouldReportTheAcknowledgement_whenKafkaAcknowledges() {
            publisher = newPublisher(
                    Collections.singletonMap("premiumpurchase", TOPIC),
                    (record, callback) -> callback.onCompletion(null, null),
                    5,
                    EventsPublisher.DropPolicy.NEWEST);

            publisher.enqueue(envelope(1L, binding), recorded("first"));
            publisher.flush(0L);

            assertEquals(Collections.singletonList("first:acked"), outcomes);
        }

        @Test
        void enqueue_shouldReportTheFailure_whenKafkaRejects() {
            publisher = newPublisher(
                    Collections.singletonMap("premiumpurchase", TOPIC),
                    (record, callback) -> callback.onCompletion(null, new IllegalStateException("broker down")),
                    5,
                    EventsPublisher.DropPolicy.NEWEST);

            publisher.enqueue(envelope(1L, binding), recorded("first"));
            publisher.flush(0L);

            assertEquals(Collections.singletonList("first:broker down"), outcomes);
        }

        @Test
        void enqueue_shouldReportTheFailure_whenTheSenderThrows() {
            publisher = newPublisher(
                    Collections.singletonMap("premiumpurchase", TOPIC),
                    (record, callback) -> {
                        throw new IllegalStateException("producer closed");
                    },
                    5,
                    EventsPublisher.DropPolicy.NEWEST);

            publisher.enqueue(envelope(1L, binding), recorded("first"));
            publisher.flush(0L);

            assertEquals(Collections.singletonList("first:producer closed"), outcomes);
        }

        @ParameterizedTest(name = "{0} drops {1}")
        @CsvSource({"NEWEST, second", "OLDEST, first"})
        void enqueue_shouldReportTheDrop_whenTheQueueIsFull(EventsPublisher.DropPolicy policy, String dropped) {
            publisher = newPublisher(Collections.emptyMap(), noopSender(), 1, policy);

            publisher.enqueue(envelope(1L, binding), recorded("first"));
            publisher.enqueue(envelope(2L, binding), recorded("second"));

            assertEquals(1, outcomes.size(), outcomes.toString());
            assertTrue(outcomes.get(0).startsWith(dropped + ":Event dropped: "), outcomes.toString());
            assertEquals(1, publisher.queueDepth());
            assertEquals(1L, publisher.droppedTotal());
        }

        @Test
        void enqueue_shouldReportTheDrop_whenTheFamilyHasNoTopic() {
            publisher = newPublisher(Collections.emptyMap(), noopSender(), 5, EventsPublisher.DropPolicy.NEWEST);

            publisher.enqueue(envelope(1L, binding), recorded("first"));
            publisher.flush(0L);

            assertEquals(
                    Collections.singletonList("first:Event dropped: events.premiumpurchase has no topic"), outcomes);
            assertEquals(1L, publisher.droppedTotal());
            assertEquals(0L, publisher.publishedTotal());
        }

        @Test
        void drainOnShutdown_shouldReportTheDrop_forEnvelopesLeftAfterTheDrain() {
            publisher = newPublisher(
                    Collections.singletonMap("premiumpurchase", TOPIC),
                    noopSender(),
                    5,
                    EventsPublisher.DropPolicy.NEWEST);
            publisher.enqueue(envelope(1L, binding), recorded("first"));

            publisher.drainOnShutdown();

            assertEquals(Collections.singletonList("first:Event dropped: events publisher stopped"), outcomes);
            assertEquals(1L, publisher.droppedTotal());
        }
    }
}
