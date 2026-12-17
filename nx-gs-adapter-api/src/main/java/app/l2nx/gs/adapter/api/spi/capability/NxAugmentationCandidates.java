package app.l2nx.gs.adapter.api.spi.capability;

import app.l2nx.gs.adapter.api.spi.model.AugmentationCandidateRow;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import org.jspecify.annotations.Nullable;

/**
 * Durable store of the one pending augmentation candidate per character; any roll replaces or clears its row. Holds
 * no game rule: whether a row is still valid is the host's call.
 *
 * <p>Operations taking a {@link Connection} join the host's transaction: the store never commits, rolls back, closes
 * or reconfigures it. Every call throws {@link IllegalStateException} until the schema is migrated; there is no no-op
 * store.</p>
 */
public interface NxAugmentationCandidates {

    /** Age of {@code rolled_at} past which {@link #pruneOld} deletes a row whose roll receipt is no longer open. */
    Duration RETENTION = Duration.ofDays(30);

    /** Upserts the character's row; {@code rolled_at} is the JVM clock. */
    void put(Connection con, AugmentationCandidateRow candidate) throws SQLException;

    @Nullable
    AugmentationCandidateRow find(long characterId) throws SQLException;

    void delete(Connection con, long characterId) throws SQLException;

    /**
     * Deletes the character's row only while it is the one of {@code rollKey}, so an older roll's failure path never
     * removes a newer roll's candidate.
     */
    void deleteIfRollKey(Connection con, long characterId, String rollKey) throws SQLException;

    /**
     * Deletes rows rolled more than {@link #RETENTION} ago whose roll receipt is settled or gone, and answers how many;
     * a row whose receipt is still open stays, so the resolver can settle that roll.
     */
    int pruneOld() throws SQLException;
}
