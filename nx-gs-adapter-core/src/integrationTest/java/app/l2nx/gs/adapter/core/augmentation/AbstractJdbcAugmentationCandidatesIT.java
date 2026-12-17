package app.l2nx.gs.adapter.core.augmentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import app.l2nx.gs.adapter.api.domain.item.ItemAugmentation;
import app.l2nx.gs.adapter.api.spi.model.AugmentationCandidateRow;
import app.l2nx.gs.adapter.api.spi.model.receipt.ReceiptClaim;
import app.l2nx.gs.adapter.api.spi.provider.JdbcConnectionSource;
import app.l2nx.gs.adapter.core.receipts.JdbcCommandReceipts;
import app.l2nx.gs.db.migrator.liquibase5.Liquibase5SchemaMigrator;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.JdbcDatabaseContainer;

@Tag("integration")
abstract class AbstractJdbcAugmentationCandidatesIT {

    private static final Instant T0 = Instant.parse("2026-12-17T12:00:00Z");
    private static final long CHARACTER = 268_481_234L;
    private static final Instant ROLLED_AT = T0.minusSeconds(42);

    private static final Duration AGE = Duration.ofMinutes(5);

    private final Clock clock = Clock.fixed(T0, ZoneOffset.UTC);
    private JdbcConnectionSource source;
    private JdbcAugmentationCandidates candidates;
    private JdbcCommandReceipts receipts;

    protected abstract JdbcDatabaseContainer<?> container();

    @BeforeEach
    void migrateAndClear() throws Exception {
        JdbcDatabaseContainer<?> c = container();
        source = new DriverSource(c.getJdbcUrl(), c.getUsername(), c.getPassword());
        new Liquibase5SchemaMigrator().migrate(source);
        try (Connection con = source.getConnection();
                Statement st = con.createStatement()) {
            st.execute("DELETE FROM " + JdbcAugmentationCandidates.TABLE);
        }
        candidates = new JdbcAugmentationCandidates(() -> source, clock);
        receipts = new JdbcCommandReceipts(() -> source, clock);
    }

    private static AugmentationCandidateRow.Builder candidate(String rollKey) {
        return AugmentationCandidateRow.builder()
                .characterId(CHARACTER)
                .itemId(268_512_001L)
                .itemTemplateId(81L)
                .lifeStoneItemTemplateId(8_762L)
                .previousAugmentation(new ItemAugmentation(16_001, 16_500))
                .augmentation(new ItemAugmentation(16_002, null))
                .rollKey(rollKey)
                .rolledAt(ROLLED_AT);
    }

    private void put(AugmentationCandidateRow row) throws SQLException {
        inTx(con -> candidates.put(con, row));
    }

    private void inTx(SqlWork work) throws SQLException {
        try (Connection con = source.getConnection()) {
            con.setAutoCommit(false);
            work.run(con);
            con.commit();
        }
    }

    @FunctionalInterface
    private interface SqlWork {
        void run(Connection con) throws SQLException;
    }

    private static String freshKey() {
        return UUID.randomUUID().toString();
    }

    @Nested
    class Put {

        @Test
        void put_shouldStoreEveryField_whenTheCharacterHasNoRow() throws SQLException {
            AugmentationCandidateRow expected = candidate(freshKey()).build();

            put(expected);

            assertEquals(expected, candidates.find(CHARACTER));
        }

        @Test
        void put_shouldKeepNoPreviousAugmentation_whenTheRollRanOnACleanItem() throws SQLException {
            AugmentationCandidateRow expected =
                    candidate(freshKey()).previousAugmentation(null).build();

            put(expected);

            assertEquals(expected, candidates.find(CHARACTER));
        }

        @Test
        void put_shouldReplaceTheEarlierCandidate_whenTheCharacterRollsAgain() throws SQLException {
            put(candidate(freshKey()).build());
            AugmentationCandidateRow expected = candidate(freshKey())
                    .itemId(268_512_777L)
                    .itemTemplateId(90L)
                    .lifeStoneItemTemplateId(8_763L)
                    .previousAugmentation(new ItemAugmentation(16_003, null))
                    .augmentation(new ItemAugmentation(16_004, 16_600))
                    .rolledAt(ROLLED_AT.plusSeconds(30))
                    .build();

            put(expected);

            assertEquals(expected, candidates.find(CHARACTER));
        }

        @Test
        void put_shouldWriteNothing_whenTheCallerRollsBack() throws SQLException {
            try (Connection con = source.getConnection()) {
                con.setAutoCommit(false);
                candidates.put(con, candidate(freshKey()).build());
                con.rollback();
            }

            assertNull(candidates.find(CHARACTER));
        }
    }

    @Nested
    class Delete {

        @Test
        void delete_shouldRemoveTheCharactersRow() throws SQLException {
            put(candidate(freshKey()).build());

            inTx(con -> candidates.delete(con, CHARACTER));

            assertNull(candidates.find(CHARACTER));
        }

        @Test
        void deleteIfRollKey_shouldRemoveTheRow_whenItIsTheOneOfThatRoll() throws SQLException {
            String key = freshKey();
            put(candidate(key).build());

            inTx(con -> candidates.deleteIfRollKey(con, CHARACTER, key));

            assertNull(candidates.find(CHARACTER));
        }

        @Test
        void deleteIfRollKey_shouldKeepTheNewerRow_whenAnOlderRollFails() throws SQLException {
            String older = freshKey();
            put(candidate(older).build());
            AugmentationCandidateRow newer = candidate(freshKey()).build();
            put(newer);

            inTx(con -> candidates.deleteIfRollKey(con, CHARACTER, older));

            assertEquals(newer, candidates.find(CHARACTER));
        }
    }

    @Nested
    class Prune {

        private void rolledWithReceipt(long characterId, Instant rolledAt, boolean settled) throws SQLException {
            String key = freshKey();
            receipts.claim(key, "RollItemAugmentationCommand", ReceiptClaim.ofClaimJson("{}"));
            if (settled) {
                receipts.markOkOwnTx(key, 0L, "{}");
            }
            put(candidate(key).characterId(characterId).rolledAt(rolledAt).build());
        }

        @Test
        void pruneOld_shouldDeleteOnlyRowsOlderThanTheAgeWhoseRollReceiptIsNotOpen() throws SQLException {
            Instant older = T0.minus(AGE).minusSeconds(1);
            rolledWithReceipt(1L, older, true);
            rolledWithReceipt(2L, older, false);
            put(candidate(freshKey()).characterId(3L).rolledAt(older).build());
            rolledWithReceipt(4L, T0.minus(AGE).plusSeconds(1), true);

            assertEquals(2, candidates.pruneOld(AGE));

            assertNull(candidates.find(1L));
            assertEquals(2L, candidates.find(2L).getCharacterId());
            assertNull(candidates.find(3L));
            assertEquals(4L, candidates.find(4L).getCharacterId());
        }
    }

    @Nested
    class PruneForeignCollation {

        @Test
        void pruneOld_shouldDeleteOldRows_whenReceiptsKeyHasAnotherCollation() throws SQLException {
            try (Connection con = source.getConnection();
                    Statement st = con.createStatement()) {
                assumeTrue(!con.getMetaData()
                        .getDatabaseProductName()
                        .toLowerCase(Locale.ROOT)
                        .contains("postgres"));
                st.execute("ALTER TABLE " + JdbcCommandReceipts.TABLE
                        + " MODIFY correlation_id VARCHAR(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci"
                        + " NOT NULL");
            }
            try {
                put(candidate(freshKey())
                        .rolledAt(T0.minus(AGE).minusSeconds(1))
                        .build());

                assertEquals(1, candidates.pruneOld(AGE));
            } finally {
                // The container is shared by the other tests: put the table's own collation back.
                try (Connection con = source.getConnection();
                        Statement st = con.createStatement()) {
                    st.execute(
                            "ALTER TABLE " + JdbcCommandReceipts.TABLE + " MODIFY correlation_id VARCHAR(36) NOT NULL");
                }
            }
        }
    }

    static final class DriverSource implements JdbcConnectionSource {
        private final String url;
        private final String user;
        private final String password;

        DriverSource(String url, String user, String password) {
            this.url = url;
            this.user = user;
            this.password = password;
        }

        @Override
        public String name() {
            return "it";
        }

        @Override
        public Connection getConnection() throws SQLException {
            return DriverManager.getConnection(url, user, password);
        }
    }
}
