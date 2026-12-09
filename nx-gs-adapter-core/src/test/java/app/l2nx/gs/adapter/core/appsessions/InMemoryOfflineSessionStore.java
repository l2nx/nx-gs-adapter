package app.l2nx.gs.adapter.core.appsessions;

import app.l2nx.gs.adapter.api.domain.character.ActivityType;
import app.l2nx.gs.adapter.api.kafka.events.character.model.LogoutReason;
import app.l2nx.gs.adapter.api.spi.model.session.OfflineSession;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;

final class InMemoryOfflineSessionStore implements OfflineSessionStore {

    final Map<UUID, OfflineSession> rows = new LinkedHashMap<UUID, OfflineSession>();
    final Map<UUID, Instant> endPublishedAt = new HashMap<UUID, Instant>();
    /** The {@code result} column; absent means {@code NULL}. */
    final Map<UUID, String> results = new HashMap<UUID, String>();
    /** The {@code result_sequence} column; absent means {@code NULL}. */
    final Map<UUID, Integer> sequences = new HashMap<UUID, Integer>();

    int failSequenceWrites;

    int resultReads;
    int failResultReads;
    int failResultWrites;
    int resultWriteBatches;
    int flushes;
    int failCloses;
    int failDeletes;
    int failMarks;
    int markWrites;
    /** Rows a newer adapter wrote: they hold their place in a page but are never returned. */
    final Set<UUID> unreadable = new HashSet<UUID>();

    int unpublishedReads;
    boolean failReads;
    int probes;

    synchronized void seed(OfflineSession row) {
        rows.put(row.getId(), row);
    }

    synchronized OfflineSession row(UUID id) {
        return rows.get(id);
    }

    @Override
    public synchronized List<OfflineSession> loadOpen() {
        List<OfflineSession> open = new ArrayList<OfflineSession>();
        for (OfflineSession row : rows.values()) {
            if (row.isOpen()) {
                open.add(row);
            }
        }
        open.sort(Comparator.comparing(OfflineSession::getStartedAt));
        return open;
    }

    @Override
    public synchronized int deleteClosedBefore(Instant cutoff) {
        int deleted = 0;
        for (Iterator<OfflineSession> it = rows.values().iterator(); it.hasNext(); ) {
            OfflineSession row = it.next();
            if (!row.isOpen() && row.getEndedAt().isBefore(cutoff)) {
                it.remove();
                deleted++;
            }
        }
        return deleted;
    }

    @Override
    public synchronized Optional<OfflineSession> findByIdempotencyKey(UUID idempotencyKey) {
        for (OfflineSession row : rows.values()) {
            if (row.getIdempotencyKey().equals(idempotencyKey)) {
                return Optional.of(row);
            }
        }
        return Optional.empty();
    }

    @Override
    public synchronized Optional<OfflineSession> findOpenByCharacterId(long characterId) {
        for (OfflineSession row : rows.values()) {
            if (row.isOpen() && row.getCharacterId() == characterId) {
                return Optional.of(row);
            }
        }
        return Optional.empty();
    }

    /** Run outside the store's lock, so they may drive a start on another thread. */
    volatile @Nullable Runnable beforeFindLatestStarted;

    volatile @Nullable Runnable afterFindLatestStarted;

    @Override
    public List<OfflineSession> findLatestStartedByUser(UUID userId, ActivityType activity, int limit) {
        return latestStarted(row -> userId.equals(row.getUserId()), activity, limit);
    }

    @Override
    public List<OfflineSession> findLatestStartedByCharacter(long characterId, ActivityType activity, int limit) {
        return latestStarted(row -> row.getCharacterId() == characterId, activity, limit);
    }

    private List<OfflineSession> latestStarted(Predicate<OfflineSession> subject, ActivityType activity, int limit) {
        runHook(beforeFindLatestStarted);
        List<OfflineSession> found = latestStartedLocked(subject, activity, limit);
        runHook(afterFindLatestStarted);
        return found;
    }

    private static void runHook(@Nullable Runnable hook) {
        if (hook != null) {
            hook.run();
        }
    }

    private synchronized List<OfflineSession> latestStartedLocked(
            Predicate<OfflineSession> subject, ActivityType activity, int limit) {
        if (failReads) {
            throw new OfflineSessionStoreException("simulated read failure", new RuntimeException());
        }
        List<OfflineSession> found = new ArrayList<OfflineSession>();
        for (OfflineSession row : rows.values()) {
            if (row.getActivity() == activity && subject.test(row)) {
                found.add(row);
            }
        }
        found.sort(Comparator.comparing(OfflineSession::getStartedAt)
                .thenComparing(OfflineSession::getId)
                .reversed());
        return found.size() > limit ? new ArrayList<OfflineSession>(found.subList(0, limit)) : found;
    }

    @Override
    public synchronized InsertResult insert(OfflineSession session) {
        if (findByIdempotencyKey(session.getIdempotencyKey()).isPresent()) {
            return InsertResult.DUPLICATE_IDEMPOTENCY_KEY;
        }
        if (findOpenByCharacterId(session.getCharacterId()).isPresent()) {
            return InsertResult.CHARACTER_ACTIVE;
        }
        if (spotHeld(session.spotKey(), null)) {
            return InsertResult.SPOT_TAKEN;
        }
        rows.put(session.getId(), session);
        return InsertResult.INSERTED;
    }

    @Override
    public synchronized InsertResult probeInsert(long characterId, String spotPool, int spotId) {
        probes++;
        if (failReads) {
            throw new OfflineSessionStoreException("simulated read failure", new RuntimeException());
        }
        if (findOpenByCharacterId(characterId).isPresent()) {
            return InsertResult.CHARACTER_ACTIVE;
        }
        if (spotHeld(spotPool + ":" + spotId, null)) {
            return InsertResult.SPOT_TAKEN;
        }
        return InsertResult.INSERTED;
    }

    @Override
    public synchronized void delete(UUID id) {
        if (failDeletes > 0) {
            failDeletes--;
            throw new OfflineSessionStoreException("simulated delete failure", new RuntimeException());
        }
        rows.remove(id);
    }

    @Override
    public synchronized PlaceResult place(
            UUID id, String spotPool, int spotId, @Nullable Instant startedAt, @Nullable String typeState) {
        OfflineSession row = rows.get(id);
        if (row == null || !row.isOpen()) {
            return PlaceResult.NOT_OPEN;
        }
        if (spotHeld(spotPool + ":" + spotId, id)) {
            return PlaceResult.SPOT_TAKEN;
        }
        OfflineSession.Builder moved = row.toBuilder().spotId(spotId);
        if (startedAt != null) {
            moved.startedAt(startedAt);
        }
        if (typeState != null) {
            moved.typeState(typeState);
        }
        rows.put(id, moved.build());
        return PlaceResult.PLACED;
    }

    @Override
    public synchronized void flushActiveMs(Map<UUID, Long> activeMsById) {
        flushes++;
        for (Map.Entry<UUID, Long> e : activeMsById.entrySet()) {
            OfflineSession row = rows.get(e.getKey());
            if (row != null && row.isOpen() && row.getActiveMs() <= e.getValue()) {
                rows.put(row.getId(), row.toBuilder().activeMs(e.getValue()).build());
            }
        }
    }

    /** Runs once the close is stored, outside the store's lock: a reader sees the row closed. */
    volatile @Nullable Runnable afterClose;

    /** Runs after a read of unpublished ends returned, outside the store's lock. */
    volatile @Nullable Runnable afterUnpublishedRead;

    @Override
    public void close(
            UUID id,
            long activeMs,
            Instant endedAt,
            LogoutReason reason,
            @Nullable String resultJson,
            @Nullable Integer resultSequence) {
        closeLocked(id, activeMs, endedAt, reason, resultJson, resultSequence);
        runHook(afterClose);
    }

    private synchronized void closeLocked(
            UUID id,
            long activeMs,
            Instant endedAt,
            LogoutReason reason,
            @Nullable String resultJson,
            @Nullable Integer resultSequence) {
        if (failCloses > 0) {
            failCloses--;
            throw new OfflineSessionStoreException("simulated close failure", new RuntimeException());
        }
        OfflineSession row = rows.get(id);
        if (row != null && row.isOpen()) {
            rows.put(
                    id,
                    row.toBuilder()
                            .activeMs(activeMs)
                            .endedAt(endedAt)
                            .endReason(reason)
                            .build());
            setResult(id, resultJson);
            setSequence(id, resultSequence);
        }
    }

    private void setSequence(UUID id, @Nullable Integer sequence) {
        if (sequence == null) {
            sequences.remove(id);
        } else {
            sequences.put(id, sequence);
        }
    }

    private void setResult(UUID id, @Nullable String resultJson) {
        if (resultJson == null) {
            results.remove(id);
        } else {
            results.put(id, resultJson);
        }
    }

    @Override
    public synchronized StoredResult readResult(UUID id) {
        resultReads++;
        if (failResultReads > 0) {
            failResultReads--;
            throw new OfflineSessionStoreException("simulated result read failure", new RuntimeException());
        }
        return new StoredResult(results.get(id), sequences.get(id));
    }

    @Override
    public synchronized void writeOpenResults(Map<UUID, StoredResult> resultsById) {
        if (failResultWrites > 0) {
            failResultWrites--;
            throw new OfflineSessionStoreException("simulated result write failure", new RuntimeException());
        }
        resultWriteBatches++;
        for (Map.Entry<UUID, StoredResult> e : resultsById.entrySet()) {
            OfflineSession row = rows.get(e.getKey());
            if (row != null && row.isOpen()) {
                setResult(e.getKey(), e.getValue().json);
                if (e.getValue().sequence != null) {
                    sequences.put(e.getKey(), e.getValue().sequence);
                }
            }
        }
    }

    @Override
    public synchronized void writeNextSequence(UUID id, int next) {
        if (failSequenceWrites > 0) {
            failSequenceWrites--;
            throw new OfflineSessionStoreException("simulated sequence write failure", new RuntimeException());
        }
        OfflineSession row = rows.get(id);
        if (row != null && row.isOpen()) {
            sequences.put(id, next);
        }
    }

    @Override
    public UnpublishedEnds findUnpublishedEnds(@Nullable EndCursor after, int limit) {
        UnpublishedEnds page = unpublishedEndsLocked(after, limit);
        runHook(afterUnpublishedRead);
        return page;
    }

    private synchronized UnpublishedEnds unpublishedEndsLocked(@Nullable EndCursor after, int limit) {
        unpublishedReads++;
        List<OfflineSession> found = new ArrayList<OfflineSession>();
        for (OfflineSession row : rows.values()) {
            if (!row.isOpen() && !endPublishedAt.containsKey(row.getId()) && isAfter(row, after)) {
                found.add(row);
            }
        }
        found.sort(Comparator.comparing(OfflineSession::getEndedAt).thenComparing(OfflineSession::getId));
        List<OfflineSession> page = found.size() > limit ? found.subList(0, limit) : found;
        List<OfflineSession> readable = new ArrayList<OfflineSession>();
        for (OfflineSession row : page) {
            if (!unreadable.contains(row.getId())) {
                readable.add(row);
            }
        }
        OfflineSession last = page.isEmpty() ? null : page.get(page.size() - 1);
        return new UnpublishedEnds(
                readable, last == null ? null : new EndCursor(last.getEndedAt(), last.getId()), page.size() < limit);
    }

    private static boolean isAfter(OfflineSession row, @Nullable EndCursor after) {
        if (after == null) {
            return true;
        }
        int byEnd = row.getEndedAt().compareTo(after.endedAt);
        return byEnd > 0 || (byEnd == 0 && row.getId().compareTo(after.id) > 0);
    }

    synchronized List<OfflineSession> unpublishedEnds() {
        return unpublishedEndsLocked(null, Integer.MAX_VALUE).rows;
    }

    @Override
    public synchronized void markEndsPublished(Collection<UUID> ids, Instant publishedAt) {
        markWrites++;
        if (failMarks > 0) {
            failMarks--;
            throw new OfflineSessionStoreException("simulated mark failure", new RuntimeException());
        }
        for (UUID id : ids) {
            OfflineSession row = rows.get(id);
            if (row != null && !row.isOpen()) {
                endPublishedAt.putIfAbsent(id, publishedAt);
            }
        }
    }

    synchronized @Nullable Instant endPublishedAt(UUID id) {
        return endPublishedAt.get(id);
    }

    @Override
    public synchronized boolean updateTypeState(UUID id, @Nullable String typeState) {
        OfflineSession row = rows.get(id);
        if (row == null || !row.isOpen()) {
            return false;
        }
        rows.put(id, row.toBuilder().typeState(typeState).build());
        return true;
    }

    private boolean spotHeld(String spotKey, @Nullable UUID except) {
        for (OfflineSession row : rows.values()) {
            if (row.isOpen() && row.spotKey().equals(spotKey) && !row.getId().equals(except)) {
                return true;
            }
        }
        return false;
    }
}
