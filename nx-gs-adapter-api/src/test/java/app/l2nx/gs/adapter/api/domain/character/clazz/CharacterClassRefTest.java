package app.l2nx.gs.adapter.api.domain.character.clazz;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.module.paramnames.ParameterNamesModule;
import com.google.gson.Gson;
import java.util.Arrays;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class CharacterClassRefTest {

    private static final String WARG_JSON = "{\"clazz\":\"WARG\",\"tier\":\"SECOND\"}";

    private static CharacterClassRef warg() {
        return CharacterClassRef.builder()
                .clazz(CharacterClass.WARG)
                .tier(CharacterClassTier.SECOND)
                .build();
    }

    static Stream<Arguments> missingPart() {
        return Stream.of(
                Arguments.of("clazz", (Executable) () -> CharacterClassRef.builder()
                        .tier(CharacterClassTier.SECOND)
                        .build()),
                Arguments.of("tier", (Executable) () ->
                        CharacterClassRef.builder().clazz(CharacterClass.WARG).build()));
    }

    @Nested
    class Build {

        @ParameterizedTest(name = "{0}")
        @MethodSource("app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassRefTest#missingPart")
        void build_shouldThrow_whenAPartIsMissing(String part, Executable build) {
            assertThrows(NullPointerException.class, build);
        }

        @Test
        void equals_shouldFollowTheContract() {
            EqualsVerifier.forClass(CharacterClassRef.class)
                    .withNonnullFields("clazz", "tier")
                    .verify();
        }
    }

    @Nested
    class Json {

        private final ObjectMapper jackson =
                JsonMapper.builder().addModule(new ParameterNamesModule()).build();

        @Test
        void gson_shouldWriteTheTokenAndTheTier() {
            Gson gson = new Gson();

            assertEquals(WARG_JSON, gson.toJson(warg()));
            assertEquals(warg(), gson.fromJson(WARG_JSON, CharacterClassRef.class));
        }

        @Test
        void jackson_shouldReadTheWireFormThroughTheConstructor() throws Exception {
            assertEquals(warg(), jackson.readValue(WARG_JSON, CharacterClassRef.class));
            assertEquals(warg(), jackson.readValue(jackson.writeValueAsString(warg()), CharacterClassRef.class));
        }
    }

    @Test
    void tier_shouldListEveryDepthOfTheProfessionTree() {
        assertArrayEquals(
                new String[] {"BASE", "FIRST", "SECOND", "THIRD", "FOURTH"},
                Arrays.stream(CharacterClassTier.values()).map(Enum::name).toArray(String[]::new));
    }
}
