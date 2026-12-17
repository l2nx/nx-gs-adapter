package app.l2nx.gs.adapter.core.augmentation;

import app.l2nx.gs.adapter.api.domain.item.ItemAugmentation;
import app.l2nx.gs.adapter.api.spi.capability.NxAugmentationCandidates;
import app.l2nx.gs.adapter.api.spi.model.AugmentationCandidateRow;
import app.l2nx.gs.adapter.api.spi.model.receipt.ReceiptStatus;
import app.l2nx.gs.adapter.api.spi.provider.JdbcConnectionSource;
import app.l2nx.gs.adapter.core.jdbc.JdbcTransactions;
import app.l2nx.gs.adapter.core.jdbc.JdbcValues;
import app.l2nx.gs.adapter.core.receipts.JdbcCommandReceipts;
import app.l2nx.gs.log.NxLog;
import app.l2nx.gs.log.NxLogFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;

public final class JdbcAugmentationCandidates implements NxAugmentationCandidates {

    private static final NxLog log = NxLogFactory.getLogger(JdbcAugmentationCandidates.class);

    static final String TABLE = "l2nx_augmentation_candidates";

    private static final String INSERT = "INSERT INTO " + TABLE
            + " (character_id, item_id, item_template_id, life_stone_item_template_id, previous_option1_id,"
            + " previous_option2_id, option1_id, option2_id, roll_key, rolled_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?,"
            + " ?)";
    private static final String UPDATE_VALUES = "item_id=?, item_template_id=?, life_stone_item_template_id=?,"
            + " previous_option1_id=?, previous_option2_id=?, option1_id=?, option2_id=?, roll_key=?, rolled_at=?";
    private static final String UPSERT_POSTGRESQL =
            INSERT + " ON CONFLICT (character_id) DO UPDATE SET " + UPDATE_VALUES;
    private static final String UPSERT_MYSQL_FAMILY = INSERT + " ON DUPLICATE KEY UPDATE " + UPDATE_VALUES;

    private final Supplier<JdbcConnectionSource> sources;
    private final Clock clock;

    /**
     * @param sources throws {@link IllegalStateException} while the schema is not current; caller-transaction
     *     operations call it only as their readiness gate
     */
    public JdbcAugmentationCandidates(Supplier<JdbcConnectionSource> sources, Clock clock) {
        this.sources = sources;
        this.clock = clock;
    }

    @Override
    public void put(Connection con, AugmentationCandidateRow candidate) throws SQLException {
        sources.get();
        try (PreparedStatement ps = con.prepareStatement(postgres(con) ? UPSERT_POSTGRESQL : UPSERT_MYSQL_FAMILY)) {
            ps.setLong(1, candidate.getCharacterId());
            bindValues(ps, 2, candidate);
            bindValues(ps, 11, candidate);
            ps.executeUpdate();
        }
    }

    private static void bindValues(PreparedStatement ps, int from, AugmentationCandidateRow candidate)
            throws SQLException {
        ItemAugmentation previous = candidate.getPreviousAugmentation();
        ps.setLong(from, candidate.getItemId());
        ps.setLong(from + 1, candidate.getItemTemplateId());
        ps.setLong(from + 2, candidate.getLifeStoneItemTemplateId());
        JdbcValues.setNullableInt(ps, from + 3, previous == null ? null : previous.getOption1Id());
        JdbcValues.setNullableInt(ps, from + 4, previous == null ? null : previous.getOption2Id());
        ps.setInt(from + 5, candidate.getAugmentation().getOption1Id());
        JdbcValues.setNullableInt(ps, from + 6, candidate.getAugmentation().getOption2Id());
        ps.setString(from + 7, candidate.getRollKey());
        JdbcValues.setInstant(ps, from + 8, candidate.getRolledAt());
    }

    private static boolean postgres(Connection con) throws SQLException {
        String product = con.getMetaData().getDatabaseProductName();
        return product != null && product.toLowerCase(Locale.ROOT).contains("postgres");
    }

    @Override
    public @Nullable AugmentationCandidateRow find(long characterId) throws SQLException {
        return JdbcTransactions.inOwnTx(sources.get(), con -> {
            try (PreparedStatement ps = con.prepareStatement("SELECT item_id, item_template_id,"
                    + " life_stone_item_template_id, previous_option1_id, previous_option2_id, option1_id, option2_id,"
                    + " roll_key, rolled_at FROM " + TABLE + " WHERE character_id=?")) {
                ps.setLong(1, characterId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? row(characterId, rs) : null;
                }
            }
        });
    }

    private static AugmentationCandidateRow row(long characterId, ResultSet rs) throws SQLException {
        Integer previousOption1 = JdbcValues.getNullableInt(rs, "previous_option1_id");
        return AugmentationCandidateRow.builder()
                .characterId(characterId)
                .itemId(rs.getLong("item_id"))
                .itemTemplateId(rs.getLong("item_template_id"))
                .lifeStoneItemTemplateId(rs.getLong("life_stone_item_template_id"))
                .previousAugmentation(
                        previousOption1 == null
                                ? null
                                : new ItemAugmentation(
                                        previousOption1, JdbcValues.getNullableInt(rs, "previous_option2_id")))
                .augmentation(
                        new ItemAugmentation(rs.getInt("option1_id"), JdbcValues.getNullableInt(rs, "option2_id")))
                .rollKey(rs.getString("roll_key"))
                .rolledAt(JdbcValues.getInstant(rs, "rolled_at"))
                .build();
    }

    @Override
    public void delete(Connection con, long characterId) throws SQLException {
        sources.get();
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM " + TABLE + " WHERE character_id=?")) {
            ps.setLong(1, characterId);
            ps.executeUpdate();
        }
    }

    @Override
    public void deleteIfRollKey(Connection con, long characterId, String rollKey) throws SQLException {
        sources.get();
        try (PreparedStatement ps =
                con.prepareStatement("DELETE FROM " + TABLE + " WHERE character_id=? AND roll_key=?")) {
            ps.setLong(1, characterId);
            ps.setString(2, rollKey);
            ps.executeUpdate();
        }
    }

    @Override
    public int pruneOld(Duration age) throws SQLException {
        Instant cutoff = clock.instant().minus(age);
        int pruned = JdbcTransactions.inOwnTx(sources.get(), con -> {
            List<String> openKeys = openReceiptKeys(con);
            StringBuilder sql = new StringBuilder("DELETE FROM " + TABLE + " WHERE rolled_at < ?");
            if (!openKeys.isEmpty()) {
                sql.append(" AND roll_key NOT IN (?");
                for (int i = 1; i < openKeys.size(); i++) {
                    sql.append(", ?");
                }
                sql.append(')');
            }
            try (PreparedStatement ps = con.prepareStatement(sql.toString())) {
                JdbcValues.setInstant(ps, 1, cutoff);
                for (int i = 0; i < openKeys.size(); i++) {
                    ps.setString(i + 2, openKeys.get(i));
                }
                return ps.executeUpdate();
            }
        });
        if (pruned > 0) {
            log.info("pruned {} augmentation candidate(s) older than {} s", pruned, age.getSeconds());
        }
        return pruned;
    }

    /**
     * Read apart from the delete: comparing the two key columns in SQL fails on MySQL family when the host created
     * the receipts table with another collation than this table took.
     */
    private static List<String> openReceiptKeys(Connection con) throws SQLException {
        List<String> keys = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(
                        "SELECT correlation_id FROM " + JdbcCommandReceipts.TABLE + " WHERE status IN ('"
                                + ReceiptStatus.STARTED.name() + "', '" + ReceiptStatus.CHARGED.name() + "')");
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                keys.add(rs.getString(1));
            }
        }
        return keys;
    }
}
