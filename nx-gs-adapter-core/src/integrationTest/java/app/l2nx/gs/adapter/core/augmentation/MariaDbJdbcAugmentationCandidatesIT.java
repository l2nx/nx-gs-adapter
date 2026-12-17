package app.l2nx.gs.adapter.core.augmentation;

import org.testcontainers.containers.JdbcDatabaseContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mariadb.MariaDBContainer;

@Testcontainers
class MariaDbJdbcAugmentationCandidatesIT extends AbstractJdbcAugmentationCandidatesIT {

    @Container
    private static final MariaDBContainer DB = new MariaDBContainer("mariadb:11.4");

    @Override
    protected JdbcDatabaseContainer<?> container() {
        return DB;
    }
}
