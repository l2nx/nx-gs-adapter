package app.l2nx.gs.mobius.essence.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import app.l2nx.gs.adapter.api.localization.LocalizedText;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ClientDisplayTest {

    @Test
    void withDatapackEnglish_shouldFillOnlyTheMissingEnglishText() {
        assertEquals(
                Map.of("en", "Wooden Arrow", "ru", "Деревянная стрела"),
                ClientDisplay.withDatapackEnglish(LocalizedText.of(Map.of("ru", "Деревянная стрела")), "Wooden Arrow")
                        .values());
        assertEquals(
                Map.of("en", "Client"),
                ClientDisplay.withDatapackEnglish(LocalizedText.of(Map.of("en", "Client")), "Datapack")
                        .values());
    }

    @Nested
    class ItemText {

        @Test
        void itemName_shouldResolveNameFromGameDataNames() {
            assertEquals("Wooden Arrow", en(EssenceClient.display().itemName(17)));
        }

        @Test
        void itemDescription_shouldReadClientDescription() {
            assertEquals(
                    "An arrow made of wood. For No-grade bows.",
                    en(EssenceClient.display().itemDescription(17)));
        }

        @Test
        void itemDescription_shouldBeNull_whenClientTextIsEmpty() {
            assertNull(EssenceClient.display().itemDescription(57)); // Adena
        }
    }

    @Nested
    class SkillText {

        @Test
        void skillName_shouldReadClientName() {
            assertEquals("Power Strike", en(EssenceClient.display().skillName(3, 1, 0)));
        }

        @ParameterizedTest(name = "skill {0} level {1} sub-level {2}")
        @MethodSource("descriptions")
        void skillDescription_shouldRenderTextTheClientShows(
                int skillId, int level, int subLevel, @Nullable String expected) {
            assertEquals(expected, en(EssenceClient.display().skillDescription(skillId, level, subLevel)));
        }

        static Stream<Arguments> descriptions() {
            return Stream.of(
                    // Own text, $s1 from own params, escaped line breaks decoded.
                    Arguments.of(3, 1, 0, """
                        Accumulates power to make a devastating blow.
                        Power 45.
                        No critical.\
                        """),
                    // Empty text: the previous level's text with this level's params.
                    Arguments.of(3, 2, 0, """
                        Accumulates power to make a devastating blow.
                        Power 50.
                        No critical.\
                        """),
                    // The previous record in the file is an enchanted variant of level 1; a base level inherits
                    // from the base level only.
                    Arguments.of(45092, 2, 0, """
                        <Hold skill>
                        Throws spears to attack the target and nearby enemies. Power 4838.
                        Inflicts Hold on the target for 3 sec.
                        For 10 sec., P./ M. Def. -30%.
                        Ignores Shield Defense.
                        Ignores 10% of the target's defense.\
                        """),
                    // An enchanted variant inherits from the previous enchant level of its route.
                    Arguments.of(45059, 1, 1002, """
                        HP Recovery Rate +5%
                        MP Recovery Rate +5%

                        M. Atk. <font color="C270F6">+410</font>
                        P. Def. <font color="C270F6">+150</font>
                        M. Def. <font color="C270F6">+150
                        M. Skill Critical Rate +14%

                        <Enchant effect>
                        Increases M. Atk.
                        Increases P./ M. Def.
                        Increases M. Skill Critical Rate.</font>\
                        """),
                    // "none" is the client's explicit "no description".
                    Arguments.of(2001, 1, 0, null));
        }
    }

    private static @Nullable String en(@Nullable LocalizedText text) {
        return text == null ? null : text.get("en");
    }
}
