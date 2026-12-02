package app.l2nx.gs.gd.sync;

import static org.junit.jupiter.api.Assertions.assertEquals;

import app.l2nx.gs.adapter.api.domain.character.CharacterRace;
import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClass;
import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassRef;
import app.l2nx.gs.adapter.api.domain.character.clazz.CharacterClassTier;
import app.l2nx.gs.adapter.api.kafka.sync.gd.classtemplate.ClassTemplate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ClassTemplateDescriptorTest {

    private static ClassTemplate template(CharacterClass clazz, CharacterClassTier tier, CharacterRace race) {
        return ClassTemplate.builder()
                .clazz(new CharacterClassRef(clazz, tier))
                .race(race)
                .build();
    }

    @Nested
    class Pk {

        @Test
        void classTemplatePk_shouldPackTokenTierAndRace() {
            long actual = GameDataSyncModule.classTemplatePk(
                    template(CharacterClass.HUMAN_MAGE, CharacterClassTier.SECOND, CharacterRace.ELF));

            assertEquals(10_202L, actual);
        }

        @Test
        void classTemplatePk_shouldDifferPerNode_whenOneTokenSpansTiersAndRaces() {
            List<Long> actual = Arrays.asList(
                    GameDataSyncModule.classTemplatePk(
                            template(CharacterClass.WARG, CharacterClassTier.SECOND, CharacterRace.ORC)),
                    GameDataSyncModule.classTemplatePk(
                            template(CharacterClass.WARG, CharacterClassTier.THIRD, CharacterRace.ORC)),
                    GameDataSyncModule.classTemplatePk(
                            template(CharacterClass.WARG, CharacterClassTier.SECOND, CharacterRace.KAMAEL)),
                    GameDataSyncModule.classTemplatePk(template(CharacterClass.WARG, CharacterClassTier.SECOND, null)));

            assertEquals(actual.size(), new HashSet<Long>(actual).size(), actual.toString());
        }

        @Test
        void classTemplatePk_shouldBeMinusOne_whenTheClassIsUnknown() {
            assertEquals(
                    -1L,
                    GameDataSyncModule.classTemplatePk(
                            ClassTemplate.builder().race(CharacterRace.HUMAN).build()));
        }
    }
}
