package app.l2nx.gs.adapter.core.appsessions;

import app.l2nx.gs.adapter.api.domain.character.ActivityType;
import app.l2nx.gs.adapter.api.kafka.events.character.model.LogoutReason;
import app.l2nx.gs.adapter.api.spi.model.session.OfflineSession;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Blocks on the database; throws {@link OfflineSessionStoreException} on failure. Times are UTC. */
interface OfflineSessionStore {

    enum InsertResult {
        INSERTED,
        DUPLICATE_IDEMPOTENCY_KEY,
        CHARACTER_ACTIVE,
        SPOT_TAKEN
    }

    enum PlaceResult {
        PLACED,
        SPOT_TAKEN,
        NOT_OPEN
    }

    /** Oldest first; rows this adapter version cannot read are skipped. */
    List<OfflineSession> loadOpen();

    int deleteClosedBefore(Instant cutoff);

    Optional<OfflineSession> findByIdempotencyKey(UUID idempotencyKey);

    Optional<OfflineSession> findOpenByCharacterId(long characterId);

    /**
     * At most {@code limit} sessions of the user and activity, open or closed, latest {@code started_at}
     * first, ties by the greater id.
     */
    List<OfflineSession> findLatestStartedByUser(UUID userId, ActivityType activity, int limit);

    /** As {@link #findLatestStartedByUser(UUID, ActivityType, int)}, for the sessions of one character. */
    List<OfflineSession> findLatestStartedByCharacter(long characterId, ActivityType activity, int limit);

    /** A unique-constraint conflict is classified in the result, never thrown. */
    InsertResult insert(OfflineSession session);

    /**
     * The conflict {@link #insert} would hit now, without writing: {@link InsertResult#CHARACTER_ACTIVE} before
     * {@link InsertResult#SPOT_TAKEN}. Rows this adapter version cannot read count.
     */
    InsertResult probeInsert(long characterId, String spotPool, int spotId);

    void delete(UUID id);

    /** {@code typeState} {@code null} keeps the stored one. */
    PlaceResult place(UUID id, String spotPool, int spotId, @Nullable Instant startedAt, @Nullable String typeState);

    /** Never lowers a stored value and never touches a closed row. */
    void flushActiveMs(Map<UUID, Long> activeMsById);

    /**
     * A closed row is left as it is. {@code resultJson} and {@code resultSequence} replace their columns, {@code null}
     * included: an open row may still hold a carried block the end must not pick up.
     */
    void close(
            UUID id,
            long activeMs,
            Instant endedAt,
            LogoutReason reason,
            @Nullable String resultJson,
            @Nullable Integer resultSequence);

    /**
     * {@code result} and {@code result_sequence} of one row, open or closed; no other read loads them, so a page never
     * holds blocks.
     */
    StoredResult readResult(UUID id);

    /**
     * Sets {@code result} of open rows in one batch: the running blocks at a graceful stop, {@code null} once a restore
     * placed the character. A {@code null} sequence keeps the stored one.
     */
    void writeOpenResults(Map<UUID, StoredResult> resultsById);

    /** The number of the open row's next block, written before the checkpoint that takes the number before it. */
    void writeNextSequence(UUID id, int next);

    /**
     * Closed sessions whose end Kafka has not acknowledged, in {@code (ended_at, id)} order after {@code after}.
     * Unreadable rows move the cursor but stay out of the rows, so they never hide the rows behind them.
     */
    UnpublishedEnds findUnpublishedEnds(@Nullable EndCursor after, int limit);

    /**
     * Records Kafka's acknowledgement of these ends in one write; open rows and ones already marked are left as they
     * are.
     */
    void markEndsPublished(Collection<UUID> ids, Instant publishedAt);

    boolean updateTypeState(UUID id, @Nullable String typeState);

    final class EndCursor {
        final Instant endedAt;
        final UUID id;

        EndCursor(Instant endedAt, UUID id) {
            this.endedAt = endedAt;
            this.id = id;
        }
    }

    final class StoredResult {
        final @Nullable String json;
        /** On an open row the number of the next block, on a closed one the end's; {@code null} reads as 1. */
        final @Nullable Integer sequence;

        StoredResult(@Nullable String json, @Nullable Integer sequence) {
            this.json = json;
            this.sequence = sequence;
        }
    }

    final class UnpublishedEnds {
        final List<OfflineSession> rows;
        /** The last row of the page, a skipped one included; {@code null} for an empty page. */
        final @Nullable EndCursor last;
        /** The page was shorter than its limit: nothing follows it. */
        final boolean exhausted;

        UnpublishedEnds(List<OfflineSession> rows, @Nullable EndCursor last, boolean exhausted) {
            this.rows = rows;
            this.last = last;
            this.exhausted = exhausted;
        }
    }
}
