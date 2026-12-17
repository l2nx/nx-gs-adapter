package app.l2nx.gs.adapter.core.augmentation;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import app.l2nx.gs.adapter.api.domain.item.ItemAugmentation;
import app.l2nx.gs.adapter.api.spi.capability.NxAugmentationCandidates;
import app.l2nx.gs.adapter.api.spi.model.AugmentationCandidateRow;
import java.sql.Connection;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class JdbcAugmentationCandidatesTest {

    private final Connection con = mock(Connection.class);

    @Nested
    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    class Readiness {

        Stream<Arguments> everyOperation() {
            NxAugmentationCandidates unmigrated = new JdbcAugmentationCandidates(
                    () -> {
                        throw new IllegalStateException("not migrated");
                    },
                    Clock.fixed(Instant.parse("2026-12-17T12:00:00Z"), ZoneOffset.UTC));
            AugmentationCandidateRow row = AugmentationCandidateRow.builder()
                    .characterId(1L)
                    .itemId(2L)
                    .itemTemplateId(81L)
                    .lifeStoneItemTemplateId(8_762L)
                    .augmentation(new ItemAugmentation(16_002, null))
                    .rollKey("k")
                    .rolledAt(Instant.parse("2026-12-17T11:59:00Z"))
                    .build();
            return Stream.of(
                    Arguments.of("put", (Executable) () -> unmigrated.put(con, row)),
                    Arguments.of("find", (Executable) () -> unmigrated.find(1L)),
                    Arguments.of("delete", (Executable) () -> unmigrated.delete(con, 1L)),
                    Arguments.of("deleteIfRollKey", (Executable) () -> unmigrated.deleteIfRollKey(con, 1L, "k")),
                    Arguments.of("pruneOld", (Executable) () -> unmigrated.pruneOld(Duration.ofMinutes(5))));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("everyOperation")
        void everyOperation_shouldThrow_whenTheSchemaIsNotMigrated(String name, Executable call) {
            assertThrows(IllegalStateException.class, call);
            verifyNoInteractions(con);
        }
    }
}
