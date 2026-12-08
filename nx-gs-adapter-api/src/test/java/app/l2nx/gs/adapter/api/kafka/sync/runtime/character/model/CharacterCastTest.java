package app.l2nx.gs.adapter.api.kafka.sync.runtime.character.model;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.stream.Stream;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class CharacterCastTest {

    private static final Instant STARTED_AT = Instant.parse("2026-12-08T12:00:00Z");

    private static CharacterCast.Builder teleport() {
        return CharacterCast.builder()
                .skillId(2588)
                .skillLevel(1)
                .startedAt(STARTED_AT)
                .endsAt(STARTED_AT.plusSeconds(20));
    }

    static Stream<Arguments> invalidCasts() {
        return Stream.of(
                Arguments.of("null startedAt", NullPointerException.class, (Executable)
                        () -> teleport().startedAt(null).build()),
                Arguments.of("null endsAt", NullPointerException.class, (Executable)
                        () -> teleport().endsAt(null).build()),
                Arguments.of("zero skillId", IllegalArgumentException.class, (Executable)
                        () -> teleport().skillId(0).build()),
                Arguments.of("zero skillLevel", IllegalArgumentException.class, (Executable)
                        () -> teleport().skillLevel(0).build()),
                Arguments.of("endsAt before startedAt", IllegalArgumentException.class, (Executable)
                        () -> teleport().endsAt(STARTED_AT.minusMillis(1)).build()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidCasts")
    void build_shouldReject_whenTheCastIsInvalid(String name, Class<? extends Exception> expected, Executable build) {
        assertThrows(expected, build);
    }

    @Test
    void build_shouldAcceptAnInstantCast() {
        assertEquals(STARTED_AT, teleport().endsAt(STARTED_AT).build().getEndsAt());
    }

    @Test
    void toBuilder_shouldRoundtripEveryField() {
        CharacterCast original = teleport().build();

        CharacterCast actual = original.toBuilder().build();

        assertEquals(original, actual);
        assertEquals(2588, actual.getSkillId());
        assertEquals(1, actual.getSkillLevel());
        assertEquals(STARTED_AT, actual.getStartedAt());
        assertEquals(STARTED_AT.plusSeconds(20), actual.getEndsAt());
    }

    @Test
    void equals_shouldFollowTheContract() {
        EqualsVerifier.forClass(CharacterCast.class).verify();
    }
}
