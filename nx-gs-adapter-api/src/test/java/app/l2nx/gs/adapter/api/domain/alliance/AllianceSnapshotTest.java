package app.l2nx.gs.adapter.api.domain.alliance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class AllianceSnapshotTest {

    @ParameterizedTest(name = "allianceId={0}")
    @CsvSource({"0", "-1"})
    void constructor_shouldReject_whenAllianceIdNotPositive(long allianceId) {
        AllianceSnapshot.Builder builder = AllianceSnapshot.builder().allianceId(allianceId);

        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @Test
    void constructor_shouldTrimTheName() {
        assertEquals(
                "Aden",
                AllianceSnapshot.builder().allianceId(1L).name(" Aden ").build().getName());
    }

    @ParameterizedTest(name = "[{0}]")
    @ValueSource(strings = {"", "  "})
    void constructor_shouldReadABlankNameAsUnknown(String blank) {
        assertNull(AllianceSnapshot.builder().allianceId(1L).name(blank).build().getName());
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(AllianceSnapshot.class).verify();
    }
}
