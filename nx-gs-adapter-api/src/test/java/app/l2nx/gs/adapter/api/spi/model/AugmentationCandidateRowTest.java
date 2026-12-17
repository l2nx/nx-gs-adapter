package app.l2nx.gs.adapter.api.spi.model;

import static org.junit.jupiter.api.Assertions.assertThrows;

import app.l2nx.gs.adapter.api.domain.item.ItemAugmentation;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import nl.jqno.equalsverifier.Warning;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class AugmentationCandidateRowTest {

    private static AugmentationCandidateRow.Builder row() {
        return AugmentationCandidateRow.builder()
                .characterId(268_481_234L)
                .itemId(268_512_001L)
                .itemTemplateId(81L)
                .lifeStoneItemTemplateId(8_762L)
                .augmentation(new ItemAugmentation(16_002, null))
                .rollKey("7c2e5a1b-3d4f-4a6b-9c8d-2e3f4a5b6c7d");
    }

    static Stream<Arguments> invalidRows() {
        return Stream.of(
                Arguments.of("characterId 0", IllegalArgumentException.class, row().characterId(0)),
                Arguments.of("itemId 0", IllegalArgumentException.class, row().itemId(0)),
                Arguments.of("itemTemplateId 0", IllegalArgumentException.class, row().itemTemplateId(0)),
                Arguments.of(
                        "lifeStoneItemTemplateId 0", IllegalArgumentException.class, row().lifeStoneItemTemplateId(0)),
                Arguments.of("null augmentation", NullPointerException.class, row().augmentation(null)),
                Arguments.of("null rollKey", NullPointerException.class, row().rollKey(null)),
                Arguments.of("blank rollKey", IllegalArgumentException.class, row().rollKey("  ")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidRows")
    void build_shouldReject_whenTheRowIsInvalid(
            String name, Class<? extends Exception> expected, AugmentationCandidateRow.Builder builder) {
        assertThrows(expected, builder::build);
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(AugmentationCandidateRow.class)
                .suppress(Warning.NULL_FIELDS)
                .verify();
    }
}
