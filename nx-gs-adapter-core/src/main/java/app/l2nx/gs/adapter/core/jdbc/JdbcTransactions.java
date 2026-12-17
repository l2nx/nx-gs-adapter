package app.l2nx.gs.adapter.core.jdbc;

import app.l2nx.gs.adapter.api.spi.provider.JdbcConnectionSource;
import app.l2nx.gs.log.NxLog;
import app.l2nx.gs.log.NxLogFactory;
import java.sql.Connection;
import java.sql.SQLException;
import org.jspecify.annotations.Nullable;

/** A transaction of its own on a borrowed connection, for the adapter-owned stores. */
public final class JdbcTransactions {

    private static final NxLog log = NxLogFactory.getLogger(JdbcTransactions.class);

    private JdbcTransactions() {}

    @FunctionalInterface
    public interface Work<T> {
        T run(Connection con) throws SQLException;
    }

    /**
     * Runs {@code work} in its own transaction, handing the connection back in the modes it was lent in. After the
     * commit, a failure to restore them or close is logged, not reported as a failed write; otherwise it rides as
     * suppressed.
     */
    public static <T> T inOwnTx(JdbcConnectionSource source, Work<T> work) throws SQLException {
        Connection con = source.getConnection();
        boolean lentReadOnly = false;
        boolean lentAutoCommit = false;
        T result;
        try {
            lentReadOnly = con.isReadOnly();
            lentAutoCommit = con.getAutoCommit();
            if (lentReadOnly) {
                con.setReadOnly(false);
            }
            if (lentAutoCommit) {
                con.setAutoCommit(false);
            }
            result = work.run(con);
            con.commit();
        } catch (SQLException | RuntimeException e) {
            rollbackQuietly(con, e);
            Exception secondary = restoreAndClose(con, lentReadOnly, lentAutoCommit);
            if (secondary != null) {
                e.addSuppressed(secondary);
            }
            throw e;
        }
        Exception secondary = restoreAndClose(con, lentReadOnly, lentAutoCommit);
        if (secondary != null) {
            log.warn("write committed, but handing the connection back failed: {}", secondary.getMessage());
        }
        return result;
    }

    private static @Nullable Exception restoreAndClose(Connection con, boolean lentReadOnly, boolean lentAutoCommit) {
        Exception failure = null;
        try {
            if (lentAutoCommit) {
                con.setAutoCommit(true);
            }
            if (lentReadOnly) {
                con.setReadOnly(true);
            }
        } catch (SQLException | RuntimeException e) {
            failure = e;
        }
        try {
            con.close();
        } catch (SQLException | RuntimeException e) {
            if (failure == null) {
                failure = e;
            } else {
                failure.addSuppressed(e);
            }
        }
        return failure;
    }

    private static void rollbackQuietly(Connection con, Exception cause) {
        try {
            con.rollback();
        } catch (SQLException e) {
            cause.addSuppressed(e);
        }
    }
}
