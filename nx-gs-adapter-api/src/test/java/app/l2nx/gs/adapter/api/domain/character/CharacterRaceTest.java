package app.l2nx.gs.adapter.api.domain.character;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class CharacterRaceTest {

    @Test
    void values_shouldListEveryPlayableRaceOfEveryChronicle() {
        assertArrayEquals(
                new String[] {"HUMAN", "ELF", "DARK_ELF", "ORC", "DWARF", "KAMAEL", "ERTHEIA", "SYLPH", "HIGH_ELF"},
                Arrays.stream(CharacterRace.values()).map(Enum::name).toArray(String[]::new));
    }
}
