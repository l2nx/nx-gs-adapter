package app.l2nx.gs.adapter.core.appsessions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.domain.character.ActivityType;
import app.l2nx.gs.adapter.api.kafka.events.character.model.LogoutReason;
import app.l2nx.gs.adapter.api.spi.model.session.OfflineSession;
import app.l2nx.gs.adapter.api.spi.provider.JdbcConnectionSource;
import app.l2nx.gs.adapter.core.appsessions.OfflineSessionStore.InsertResult;
import app.l2nx.gs.adapter.core.appsessions.OfflineSessionStore.PlaceResult;
import app.l2nx.gs.adapter.core.appsessions.OfflineSessionStore.StoredResult;
import app.l2nx.gs.adapter.core.appsessions.OfflineSessionStore.UnpublishedEnds;
import app.l2nx.gs.db.migrator.liquibase5.Liquibase5SchemaMigrator;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.testcontainers.containers.JdbcDatabaseContainer;

@Tag("integration")
abstract class AbstractJdbcOfflineSessionStoreIT {

    private static final Instant STARTED = Instant.parse("2026-10-15T12:00:00Z");
    private static TimeZone savedZone;

    private LentConnectionSource source;
    private JdbcOfflineSessionStore store;

    protected abstract JdbcDatabaseContainer<?> container();

    /** A zone far from UTC proves the stored instants do not depend on the JVM default. */
    @BeforeAll
    static void farFromUtc() {
        savedZone = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Kiritimati"));
    }

    @AfterAll
    static void restoreZone() {
        TimeZone.setDefault(savedZone);
    }

    @BeforeEach
    void migrateAndClear() throws Exception {
        JdbcDatabaseContainer<?> c = container();
        source = new LentConnectionSource(c.getJdbcUrl(), c.getUsername(), c.getPassword());
        new Liquibase5SchemaMigrator().migrate(source);
        execute("DELETE FROM " + JdbcOfflineSessionStore.TABLE);
        store = new JdbcOfflineSessionStore(source);
    }

    private static OfflineSession.Builder session(int characterId, int spotId) {
        return OfflineSession.builder()
                .id(UUID.randomUUID())
                .idempotencyKey(UUID.randomUUID())
                .characterId(characterId)
                .activity(ActivityType.OFFLINE_FISHING)
                .accountName("acc" + characterId)
                .spotPool("harbor")
                .spotId(spotId)
                .originX(-83_000)
                .originY(150_000)
                .originZ(-3_000)
                .originHeading(32_768)
                .startedAt(STARTED);
    }

    @Nested
    class Insert {

        @Test
        void insert_shouldRoundTripEveryColumn() {
            OfflineSession expected = session(7, 1)
                    .userId(UUID.randomUUID())
                    .hwid("HW-0001")
                    .initiatorIp("2001:db8::1")
                    .plannedMs(3_600_000L)
                    .returnThresholdMs(1_800_000L)
                    .typeState("{\"rod\":101,\"bait\":202}")
                    .build();

            assertEquals(InsertResult.INSERTED, store.insert(expected));

            assertEquals(
                    expected,
                    store.findByIdempotencyKey(expected.getIdempotencyKey()).get());
        }

        @Test
        void insert_shouldRoundTripNulls() {
            OfflineSession expected = session(7, 1).build();

            store.insert(expected);

            OfflineSession actual = store.findOpenByCharacterId(7).get();
            assertEquals(expected, actual);
            assertNull(actual.getUserId());
            assertNull(actual.getPlannedMs());
            assertNull(actual.getReturnThresholdMs());
            assertNull(actual.getTypeState());
        }

        @Test
        void insert_shouldRoundTripACharacterIdBeyondInt() {
            long characterId = Integer.MAX_VALUE + 1L;
            OfflineSession expected = session(1, 1).characterId(characterId).build();

            store.insert(expected);

            assertEquals(expected, store.findOpenByCharacterId(characterId).get());
            assertEquals(InsertResult.CHARACTER_ACTIVE, store.probeInsert(characterId, "harbor", 2));
        }

        @Test
        void read_shouldTurnStoredIdentifierPlaceholdersIntoNull() {
            store.insert(session(7, 1).hwid("N/A").initiatorIp("0.0.0.0").build());

            OfflineSession actual = store.findOpenByCharacterId(7).get();

            assertNull(actual.getHwid());
            assertNull(actual.getInitiatorIp());
        }

        @Test
        void insert_shouldStoreUtcWallTime_whenJvmZoneIsNotUtc() throws SQLException {
            store.insert(session(7, 1).build());

            assertTrue(text("SELECT started_at FROM " + JdbcOfflineSessionStore.TABLE)
                    .startsWith("2026-10-15 12:00:00"));
        }

        @Test
        void insert_shouldReportDuplicateKey_whenIdempotencyKeyWasUsed() {
            OfflineSession first = session(7, 1).build();
            store.insert(first);

            InsertResult actual = store.insert(
                    session(8, 2).idempotencyKey(first.getIdempotencyKey()).build());

            assertEquals(InsertResult.DUPLICATE_IDEMPOTENCY_KEY, actual);
        }

        @Test
        void insert_shouldReportCharacterActive_whenCharacterHasAnOpenSession() {
            store.insert(session(7, 1).build());

            assertEquals(
                    InsertResult.CHARACTER_ACTIVE, store.insert(session(7, 2).build()));
        }

        @Test
        void insert_shouldReportSpotTaken_whenAnotherOpenSessionHoldsTheSpot() {
            store.insert(session(7, 1).build());

            assertEquals(InsertResult.SPOT_TAKEN, store.insert(session(8, 1).build()));
        }

        @Test
        void insert_shouldSucceed_whenCharacterAndSpotWereFreedByAClose() {
            OfflineSession first = session(7, 1).build();
            store.insert(first);
            store.close(first.getId(), 1_000L, STARTED.plusSeconds(60), LogoutReason.STOPPED, null, null);

            assertEquals(InsertResult.INSERTED, store.insert(session(7, 1).build()));
        }
    }

    @Nested
    class ProbeInsert {

        @Test
        void probeInsert_shouldReportInserted_whenCharacterAndSpotAreFree() {
            store.insert(session(8, 2).build());

            assertEquals(InsertResult.INSERTED, store.probeInsert(7, "harbor", 1));
            assertFalse(store.findOpenByCharacterId(7).isPresent());
        }

        @Test
        void probeInsert_shouldReportCharacterBeforeSpot_whenBothAreHeld() {
            store.insert(session(7, 1).build());

            assertEquals(InsertResult.CHARACTER_ACTIVE, store.probeInsert(7, "harbor", 1));
        }

        @Test
        void probeInsert_shouldReportSpotTaken_whenAnotherOpenSessionHoldsTheSpot() {
            store.insert(session(8, 1).build());

            assertEquals(InsertResult.SPOT_TAKEN, store.probeInsert(7, "harbor", 1));
        }

        @Test
        void probeInsert_shouldReportInserted_whenTheHolderClosed() {
            OfflineSession first = session(7, 1).build();
            store.insert(first);
            store.close(first.getId(), 1_000L, STARTED.plusSeconds(60), LogoutReason.STOPPED, null, null);

            assertEquals(InsertResult.INSERTED, store.probeInsert(7, "harbor", 1));
        }
    }

    @Nested
    class Place {

        @Test
        void place_shouldMoveSpotRecordTheStartAndStoreTheTypeState() {
            OfflineSession row = session(7, 1).typeState("{\"a\":1}").build();
            store.insert(row);
            Instant realStart = STARTED.plusSeconds(3);

            assertEquals(PlaceResult.PLACED, store.place(row.getId(), "harbor", 4, realStart, "{\"a\":2}"));

            OfflineSession actual = store.findOpenByCharacterId(7).get();
            assertEquals(4, actual.getSpotId());
            assertEquals(realStart, actual.getStartedAt());
            assertEquals("{\"a\":2}", actual.getTypeState());
            assertEquals(InsertResult.INSERTED, store.insert(session(8, 1).build()));
        }

        @Test
        void place_shouldKeepTheTypeState_whenNoneIsGiven() {
            OfflineSession row = session(7, 1).typeState("{\"a\":1}").build();
            store.insert(row);

            assertEquals(PlaceResult.PLACED, store.place(row.getId(), "harbor", 4, null, null));

            assertEquals("{\"a\":1}", store.findOpenByCharacterId(7).get().getTypeState());
        }

        @Test
        void place_shouldReturnSpotTaken_whenTheSpotIsHeld() {
            OfflineSession row = session(7, 1).build();
            store.insert(row);
            store.insert(session(8, 4).build());

            assertEquals(PlaceResult.SPOT_TAKEN, store.place(row.getId(), "harbor", 4, null, null));
            assertEquals(1, store.findOpenByCharacterId(7).get().getSpotId());
        }

        @Test
        void place_shouldReturnNotOpen_whenTheSessionIsClosed() {
            OfflineSession row = session(7, 1).build();
            store.insert(row);
            store.close(row.getId(), 0L, STARTED.plusSeconds(60), LogoutReason.STOPPED, null, null);

            assertEquals(PlaceResult.NOT_OPEN, store.place(row.getId(), "harbor", 4, null, null));
        }
    }

    @Nested
    class ActiveTime {

        @Test
        void flushActiveMs_shouldNeverLowerAStoredValue() {
            OfflineSession row = session(7, 1).build();
            store.insert(row);
            store.flushActiveMs(Collections.singletonMap(row.getId(), 120_000L));

            store.flushActiveMs(Collections.singletonMap(row.getId(), 60_000L));

            assertEquals(120_000L, store.findOpenByCharacterId(7).get().getActiveMs());
        }

        @Test
        void flushActiveMs_shouldLeaveAClosedRow() {
            OfflineSession row = session(7, 1).build();
            store.insert(row);
            store.close(row.getId(), 60_000L, STARTED.plusSeconds(60), LogoutReason.TIME_UP, null, null);

            store.flushActiveMs(Collections.singletonMap(row.getId(), 90_000L));

            assertEquals(
                    60_000L,
                    store.findByIdempotencyKey(row.getIdempotencyKey()).get().getActiveMs());
        }
    }

    @Nested
    class Lifecycle {

        @Test
        void close_shouldStoreEndAndFreeCharacterAndSpot() throws SQLException {
            OfflineSession row = session(7, 1).build();
            store.insert(row);
            Instant ended = STARTED.plusSeconds(1_800);

            store.close(row.getId(), 1_800_000L, ended, LogoutReason.CLIENT_LOGIN, null, null);

            OfflineSession actual =
                    store.findByIdempotencyKey(row.getIdempotencyKey()).get();
            assertEquals(ended, actual.getEndedAt());
            assertEquals(LogoutReason.CLIENT_LOGIN, actual.getEndReason());
            assertEquals(1_800_000L, actual.getActiveMs());
            assertFalse(store.findOpenByCharacterId(7).isPresent());
            assertEquals(
                    "0",
                    text("SELECT COUNT(*) FROM " + JdbcOfflineSessionStore.TABLE
                            + " WHERE active_character_id IS NOT NULL OR active_spot_key IS NOT NULL"));
        }

        @Test
        void loadOpen_shouldReturnOnlyOpenSessions() {
            OfflineSession open = session(7, 1).build();
            OfflineSession closed = session(8, 2).build();
            store.insert(open);
            store.insert(closed);
            store.close(closed.getId(), 0L, STARTED, LogoutReason.STOPPED, null, null);

            List<OfflineSession> actual = store.loadOpen();

            assertEquals(Collections.singletonList(open), actual);
        }

        @Test
        void deleteClosedBefore_shouldDeleteOnlyOldClosedSessions() {
            OfflineSession old = session(7, 1).build();
            OfflineSession recent = session(8, 2).build();
            OfflineSession open = session(9, 3).build();
            store.insert(old);
            store.insert(recent);
            store.insert(open);
            store.close(old.getId(), 0L, STARTED.minusSeconds(40L * 86_400L), LogoutReason.STOPPED, null, null);
            store.close(recent.getId(), 0L, STARTED.minusSeconds(86_400L), LogoutReason.STOPPED, null, null);

            int actual = store.deleteClosedBefore(STARTED.minusSeconds(30L * 86_400L));

            assertEquals(1, actual);
            assertFalse(store.findByIdempotencyKey(old.getIdempotencyKey()).isPresent());
            assertTrue(store.findByIdempotencyKey(recent.getIdempotencyKey()).isPresent());
            assertTrue(store.findByIdempotencyKey(open.getIdempotencyKey()).isPresent());
        }

        @Test
        void updateTypeState_shouldStoreOnlyWhileOpen() {
            OfflineSession row = session(7, 1).build();
            store.insert(row);

            assertTrue(store.updateTypeState(row.getId(), "{\"fee\":3}"));
            assertEquals("{\"fee\":3}", store.findOpenByCharacterId(7).get().getTypeState());
            store.close(row.getId(), 0L, STARTED, LogoutReason.STOPPED, null, null);
            assertFalse(store.updateTypeState(row.getId(), "{}"));
        }

        @Test
        void delete_shouldRemoveARolledBackStart() {
            OfflineSession row = session(7, 1).build();
            store.insert(row);

            store.delete(row.getId());

            assertFalse(store.findByIdempotencyKey(row.getIdempotencyKey()).isPresent());
        }
    }

    @Nested
    class Result {

        private static final String BLOCK = "{\"partial\":true,\"overflow\":0}";

        @Test
        void close_shouldStoreTheResultAndItsSequence() {
            OfflineSession row = session(7, 1).build();
            store.insert(row);

            store.close(row.getId(), 0L, STARTED.plusSeconds(60), LogoutReason.STOPPED, BLOCK, 3);

            StoredResult actual = store.readResult(row.getId());
            assertEquals(BLOCK, actual.json);
            assertEquals(Integer.valueOf(3), actual.sequence);
        }

        @Test
        void close_shouldReplaceACarriedBlock_whenTheEndHasNoResult() {
            OfflineSession row = session(7, 1).build();
            store.insert(row);
            store.writeOpenResults(Collections.singletonMap(row.getId(), new StoredResult(BLOCK, 2)));

            store.close(row.getId(), 0L, STARTED.plusSeconds(60), LogoutReason.STOPPED_BEFORE_RESTORE, null, null);

            StoredResult actual = store.readResult(row.getId());
            assertNull(actual.json);
            assertNull(actual.sequence);
        }

        @Test
        void writeOpenResults_shouldStoreAndClearOnAnOpenRow() {
            OfflineSession row = session(7, 1).build();
            store.insert(row);

            store.writeOpenResults(Collections.singletonMap(row.getId(), new StoredResult(BLOCK, 2)));
            assertEquals(BLOCK, store.readResult(row.getId()).json);

            store.writeOpenResults(Collections.singletonMap(row.getId(), new StoredResult(null, null)));
            assertNull(store.readResult(row.getId()).json);
        }

        @Test
        void writeOpenResults_shouldKeepTheStoredSequence_whenTheBatchHasNone() {
            OfflineSession row = session(7, 1).build();
            store.insert(row);
            store.writeNextSequence(row.getId(), 4);

            store.writeOpenResults(Collections.singletonMap(row.getId(), new StoredResult(BLOCK, null)));

            assertEquals(Integer.valueOf(4), store.readResult(row.getId()).sequence);
        }

        @Test
        void writeOpenResults_shouldStoreEveryBlockOfTheBatch() {
            OfflineSession first = session(7, 1).build();
            OfflineSession second = session(8, 2).build();
            store.insert(first);
            store.insert(second);
            Map<UUID, StoredResult> batch = new LinkedHashMap<UUID, StoredResult>();
            batch.put(first.getId(), new StoredResult(BLOCK, 1));
            batch.put(second.getId(), new StoredResult(BLOCK, 2));

            store.writeOpenResults(batch);

            assertEquals(BLOCK, store.readResult(first.getId()).json);
            assertEquals(Integer.valueOf(2), store.readResult(second.getId()).sequence);
        }

        @Test
        void writeOpenResults_shouldLeaveAClosedRowAsItIs() {
            OfflineSession row = session(7, 1).build();
            store.insert(row);
            store.close(row.getId(), 0L, STARTED.plusSeconds(60), LogoutReason.STOPPED, BLOCK, 1);

            store.writeOpenResults(Collections.singletonMap(row.getId(), new StoredResult(null, 5)));

            StoredResult actual = store.readResult(row.getId());
            assertEquals(BLOCK, actual.json);
            assertEquals(Integer.valueOf(1), actual.sequence);
        }

        @Test
        void writeNextSequence_shouldMoveTheNumberOfAnOpenRowOnly() {
            OfflineSession open = session(7, 1).build();
            OfflineSession closed = session(8, 2).build();
            store.insert(open);
            store.insert(closed);
            store.close(closed.getId(), 0L, STARTED.plusSeconds(60), LogoutReason.STOPPED, BLOCK, 1);

            store.writeNextSequence(open.getId(), 2);
            store.writeNextSequence(closed.getId(), 9);

            assertEquals(Integer.valueOf(2), store.readResult(open.getId()).sequence);
            assertEquals(Integer.valueOf(1), store.readResult(closed.getId()).sequence);
        }

        @Test
        void readResult_shouldBeEmpty_whenTheRowIsUnknown() {
            StoredResult actual = store.readResult(UUID.randomUUID());

            assertNull(actual.json);
            assertNull(actual.sequence);
        }
    }

    @Nested
    class EndPublished {

        @Test
        void findUnpublishedEnds_shouldReturnClosedRowsNotAcknowledged_earliestEndFirst() {
            OfflineSession open = session(7, 1).build();
            OfflineSession endedLater = session(8, 2).build();
            OfflineSession endedFirst = session(9, 3).build();
            OfflineSession acknowledged = session(10, 4).build();
            for (OfflineSession row : new OfflineSession[] {open, endedLater, endedFirst, acknowledged}) {
                store.insert(row);
            }
            store.close(endedLater.getId(), 0L, STARTED.plusSeconds(120), LogoutReason.STOPPED, null, null);
            store.close(endedFirst.getId(), 0L, STARTED.plusSeconds(60), LogoutReason.TIME_UP, null, null);
            store.close(acknowledged.getId(), 0L, STARTED.plusSeconds(30), LogoutReason.STOPPED, null, null);
            store.markEndsPublished(Collections.singletonList(acknowledged.getId()), STARTED.plusSeconds(31));

            UnpublishedEnds actual = store.findUnpublishedEnds(null, 10);

            assertEquals(2, actual.rows.size());
            assertEquals(endedFirst.getId(), actual.rows.get(0).getId());
            assertEquals(LogoutReason.TIME_UP, actual.rows.get(0).getEndReason());
            assertEquals(endedLater.getId(), actual.rows.get(1).getId());
            assertTrue(actual.exhausted);
        }

        @Test
        void findUnpublishedEnds_shouldContinueAfterTheCursor() {
            OfflineSession first = session(7, 1).build();
            OfflineSession sameEnd = session(8, 2).build();
            OfflineSession later = session(9, 3).build();
            for (OfflineSession row : new OfflineSession[] {first, sameEnd, later}) {
                store.insert(row);
            }
            store.close(first.getId(), 0L, STARTED.plusSeconds(60), LogoutReason.STOPPED, null, null);
            store.close(sameEnd.getId(), 0L, STARTED.plusSeconds(60), LogoutReason.STOPPED, null, null);
            store.close(later.getId(), 0L, STARTED.plusSeconds(120), LogoutReason.STOPPED, null, null);

            UnpublishedEnds page1 = store.findUnpublishedEnds(null, 1);
            UnpublishedEnds page2 = store.findUnpublishedEnds(page1.last, 1);
            UnpublishedEnds page3 = store.findUnpublishedEnds(page2.last, 1);
            UnpublishedEnds page4 = store.findUnpublishedEnds(page3.last, 1);

            assertEquals(
                    new HashSet<UUID>(Arrays.asList(first.getId(), sameEnd.getId(), later.getId())),
                    new HashSet<UUID>(Arrays.asList(
                            page1.rows.get(0).getId(),
                            page2.rows.get(0).getId(),
                            page3.rows.get(0).getId())));
            assertEquals(later.getId(), page3.rows.get(0).getId());
            assertFalse(page3.exhausted);
            assertTrue(page4.rows.isEmpty());
            assertTrue(page4.exhausted);
        }

        @Test
        void markEndsPublished_shouldMarkEveryClosedRowOfTheBatchInOneWrite() {
            OfflineSession a = session(7, 1).build();
            OfflineSession b = session(8, 2).build();
            store.insert(a);
            store.insert(b);
            store.close(a.getId(), 0L, STARTED, LogoutReason.STOPPED, null, null);
            store.close(b.getId(), 0L, STARTED, LogoutReason.STOPPED, null, null);

            store.markEndsPublished(Arrays.asList(a.getId(), b.getId()), STARTED.plusSeconds(5));

            assertTrue(store.findUnpublishedEnds(null, 10).rows.isEmpty());
        }

        @Test
        void markEndPublished_shouldLeaveAnOpenRow() {
            OfflineSession row = session(7, 1).build();
            store.insert(row);

            store.markEndsPublished(Collections.singletonList(row.getId()), STARTED);
            store.close(row.getId(), 0L, STARTED.plusSeconds(60), LogoutReason.CLIENT_LOGIN, null, null);

            assertEquals(
                    row.getId(), store.findUnpublishedEnds(null, 10).rows.get(0).getId());
        }

        @Test
        void markEndPublished_shouldKeepTheFirstAcknowledgement() throws SQLException {
            OfflineSession row = session(7, 1).build();
            store.insert(row);
            store.close(row.getId(), 0L, STARTED, LogoutReason.STOPPED, null, null);

            store.markEndsPublished(Collections.singletonList(row.getId()), STARTED.plusSeconds(5));
            store.markEndsPublished(Collections.singletonList(row.getId()), STARTED.plusSeconds(600));

            assertEquals(
                    "1",
                    text("SELECT COUNT(*) FROM " + JdbcOfflineSessionStore.TABLE
                            + " WHERE end_published_at = '2026-10-15 12:00:05'"));
        }
    }

    @Nested
    class FindLatestStartedByUser {

        private final UUID user = UUID.fromString("0192f000-0000-7000-8000-000000000001");

        private OfflineSession started(int characterId, UUID id, Instant startedAt) {
            return session(characterId, characterId)
                    .id(id)
                    .userId(user)
                    .startedAt(startedAt)
                    .build();
        }

        @Test
        void findLatestStartedByUser_shouldOrderByStartThenGreaterId_openOrClosed() {
            OfflineSession older = started(1, UUID.fromString("0192f000-0000-7000-8000-0000000000ff"), STARTED);
            OfflineSession tieLow =
                    started(2, UUID.fromString("0192f000-0000-7000-8000-000000000001"), STARTED.plusSeconds(60));
            OfflineSession tieHigh =
                    started(3, UUID.fromString("0192f000-0000-7000-8000-000000000002"), STARTED.plusSeconds(60));
            store.insert(older);
            store.insert(tieLow);
            store.insert(tieHigh);
            store.close(tieHigh.getId(), 0L, STARTED.plusSeconds(120), LogoutReason.STOPPED, null, null);

            List<OfflineSession> actual = store.findLatestStartedByUser(user, ActivityType.OFFLINE_FISHING, 3);

            assertEquals(tieHigh.getId(), actual.get(0).getId());
            assertEquals(tieLow.getId(), actual.get(1).getId());
            assertEquals(older.getId(), actual.get(2).getId());
        }

        @Test
        void findLatestStartedByUser_shouldReturnAtMostTheLimit() {
            store.insert(started(1, UUID.randomUUID(), STARTED));
            store.insert(started(2, UUID.randomUUID(), STARTED.plusSeconds(60)));

            List<OfflineSession> actual = store.findLatestStartedByUser(user, ActivityType.OFFLINE_FISHING, 1);

            assertEquals(1, actual.size());
            assertEquals(STARTED.plusSeconds(60), actual.get(0).getStartedAt());
        }

        @Test
        void findLatestStartedByUser_shouldSkipOtherUsersAndActivities() {
            store.insert(session(1, 1).userId(UUID.randomUUID()).build());
            store.insert(session(2, 2).build());
            store.insert(session(3, 3)
                    .userId(user)
                    .activity(ActivityType.OFFLINE_TRADE)
                    .build());

            assertTrue(store.findLatestStartedByUser(user, ActivityType.OFFLINE_FISHING, 5)
                    .isEmpty());
        }
    }

    @Nested
    class FindLatestStartedByCharacter {

        private static final int CHARACTER = 7;

        private OfflineSession closedStore(int characterId, UUID id, Instant startedAt) {
            OfflineSession row = session(characterId, characterId)
                    .id(id)
                    .activity(ActivityType.OFFLINE_TRADE)
                    .startedAt(startedAt)
                    .build();
            store.insert(row);
            store.close(id, 0L, startedAt.plusSeconds(30), LogoutReason.STOPPED, null, null);
            return row;
        }

        @Test
        void findLatestStartedByCharacter_shouldOrderByStartThenGreaterId() {
            OfflineSession older =
                    closedStore(CHARACTER, UUID.fromString("0192f000-0000-7000-8000-0000000000ff"), STARTED);
            OfflineSession tieLow = closedStore(
                    CHARACTER, UUID.fromString("0192f000-0000-7000-8000-000000000001"), STARTED.plusSeconds(60));
            OfflineSession tieHigh = closedStore(
                    CHARACTER, UUID.fromString("0192f000-0000-7000-8000-000000000002"), STARTED.plusSeconds(60));

            List<OfflineSession> actual = store.findLatestStartedByCharacter(CHARACTER, ActivityType.OFFLINE_TRADE, 3);

            assertEquals(tieHigh.getId(), actual.get(0).getId());
            assertEquals(tieLow.getId(), actual.get(1).getId());
            assertEquals(older.getId(), actual.get(2).getId());
        }

        @Test
        void findLatestStartedByCharacter_shouldReturnAtMostTheLimit_openOrClosed() {
            closedStore(CHARACTER, UUID.randomUUID(), STARTED);
            OfflineSession open = session(CHARACTER, CHARACTER)
                    .activity(ActivityType.OFFLINE_TRADE)
                    .startedAt(STARTED.plusSeconds(60))
                    .build();
            store.insert(open);

            List<OfflineSession> actual = store.findLatestStartedByCharacter(CHARACTER, ActivityType.OFFLINE_TRADE, 1);

            assertEquals(1, actual.size());
            assertEquals(open.getId(), actual.get(0).getId());
        }

        @Test
        void findLatestStartedByCharacter_shouldSkipOtherCharactersAndActivities() {
            closedStore(CHARACTER + 1, UUID.randomUUID(), STARTED);
            store.insert(session(CHARACTER, CHARACTER).build());

            assertTrue(store.findLatestStartedByCharacter(CHARACTER, ActivityType.OFFLINE_TRADE, 5)
                    .isEmpty());
        }
    }

    @Nested
    class ValueChecks {

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"activity", "end_reason"})
        void update_shouldBeRejected_whenTheValueIsUnknown(String column) {
            store.insert(session(7, 1).build());

            assertThrows(
                    SQLException.class,
                    () -> execute("UPDATE " + JdbcOfflineSessionStore.TABLE + " SET " + column + " = 'UNKNOWN'"));
        }
    }

    @Nested
    class Connections {

        @Test
        void store_shouldWriteAndHandBackTheConnectionAsLent_whenPoolLendsReadOnlyWithoutAutoCommit() {
            source.lendReadOnly = true;
            source.lendAutoCommit = false;

            assertEquals(InsertResult.INSERTED, store.insert(session(7, 1).build()));

            assertTrue(source.returnedReadOnly);
            assertFalse(source.returnedAutoCommit);
            source.lendReadOnly = false;
            source.lendAutoCommit = true;
            assertTrue(store.findOpenByCharacterId(7).isPresent());
            assertTrue(source.returnedAutoCommit);
        }
    }

    private void execute(String sql) throws SQLException {
        try (Connection c = source.raw();
                Statement st = c.createStatement()) {
            st.execute(sql);
        }
    }

    private String text(String sql) throws SQLException {
        try (Connection c = source.raw();
                Statement st = c.createStatement();
                ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getString(1);
        }
    }

    static final class LentConnectionSource implements JdbcConnectionSource {
        private final String url;
        private final String user;
        private final String password;
        volatile boolean lendReadOnly;
        volatile boolean lendAutoCommit = true;
        volatile boolean returnedReadOnly;
        volatile boolean returnedAutoCommit;

        LentConnectionSource(String url, String user, String password) {
            this.url = url;
            this.user = user;
            this.password = password;
        }

        Connection raw() throws SQLException {
            return DriverManager.getConnection(url, user, password);
        }

        @Override
        public String name() {
            return "it";
        }

        @Override
        public Connection getConnection() throws SQLException {
            Connection raw = raw();
            raw.setAutoCommit(lendAutoCommit);
            raw.setReadOnly(lendReadOnly);
            return (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(), new Class<?>[] {Connection.class}, (proxy, method, args) -> {
                        if ("close".equals(method.getName()) && !raw.isClosed()) {
                            returnedReadOnly = raw.isReadOnly();
                            returnedAutoCommit = raw.getAutoCommit();
                        }
                        try {
                            return method.invoke(raw, args);
                        } catch (InvocationTargetException e) {
                            throw e.getCause();
                        }
                    });
        }
    }
}
